# Prometheus Setup Script (Windows/PowerShell)
# Automates Keycloak Configuration and Account Creation

$ErrorActionPreference = "Stop"

# Configuration
$KeycloakUrl = "http://localhost:8180"
$AccountServiceUrl = "http://localhost:8082"
$AdminUser = "admin"
$AdminPass = "admin123"
$Realm = "prometheus"
$ClientId = "prometheus-frontend"
$TestUser = "testuser"
$TestPass = "password"

Write-Host ">>> Starting Prometheus Setup..." -ForegroundColor Cyan

# 1. Get Admin Token
Write-Host "1. Getting Admin Token..."
try {
    $adminTokenParams = @{
        Uri = "$KeycloakUrl/realms/master/protocol/openid-connect/token"
        Method = "Post"
        Body = @{
            username = $AdminUser
            password = $AdminPass
            grant_type = "password"
            client_id = "admin-cli"
        }
    }
    $adminTokenResp = Invoke-RestMethod @adminTokenParams
    $adminToken = $adminTokenResp.access_token
    Write-Host "   Success!" -ForegroundColor Green
} catch {
    Write-Error "Failed to connect to Keycloak at $KeycloakUrl. Is port-forward running?"
}

$headers = @{ Authorization = "Bearer $adminToken"; "Content-Type" = "application/json" }

# 2. Create Realm
Write-Host "2. Creating Realm '$Realm'..."
try {
    $realmExists = Invoke-RestMethod -Uri "$KeycloakUrl/admin/realms/$Realm" -Headers $headers -Method Get -ErrorAction SilentlyContinue
    if ($realmExists) {
        Write-Host "   Realm already exists. Skipping." -ForegroundColor Yellow
    } else {
        $realmBody = @{ id = $Realm; realm = $Realm; enabled = $true; registrationAllowed = $true } | ConvertTo-Json
        Invoke-RestMethod -Uri "$KeycloakUrl/admin/realms" -Headers $headers -Method Post -Body $realmBody
        Write-Host "   Realm created." -ForegroundColor Green
    }
} catch {
    Write-Warning "Check if realm creation failed or just exists."
}

# 3. Create Client
Write-Host "3. Creating Client '$ClientId'..."
try {
    $clients = Invoke-RestMethod -Uri "$KeycloakUrl/admin/realms/$Realm/clients?clientId=$ClientId" -Headers $headers -Method Get
    if ($clients.Count -gt 0) {
        Write-Host "   Client already exists. Skipping." -ForegroundColor Yellow
        $clientUuid = $clients[0].id
    } else {
        $clientBody = @{
            clientId = $ClientId
            enabled = $true
            publicClient = $true
            directAccessGrantsEnabled = $true
            standardFlowEnabled = $true
            rootUrl = "http://localhost:5173"
            redirectUris = @("http://localhost:5173/*")
            webOrigins = @("*")
        } | ConvertTo-Json
        Invoke-RestMethod -Uri "$KeycloakUrl/admin/realms/$Realm/clients" -Headers $headers -Method Post -Body $clientBody
        
        # Fetch ID of created client
        $clients = Invoke-RestMethod -Uri "$KeycloakUrl/admin/realms/$Realm/clients?clientId=$ClientId" -Headers $headers -Method Get
        $clientUuid = $clients[0].id
        Write-Host "   Client created." -ForegroundColor Green
    }
} catch {
    Write-Error "Failed to create client: $_"
}

# 4. Create Role 'USER'
Write-Host "4. Creating Role 'USER'..."
try {
    $roleExists = Invoke-RestMethod -Uri "$KeycloakUrl/admin/realms/$Realm/roles/USER" -Headers $headers -Method Get -ErrorAction SilentlyContinue
    if ($roleExists) {
        Write-Host "   Role already exists." -ForegroundColor Yellow
    } else {
        $roleBody = @{ name = "USER" } | ConvertTo-Json
        Invoke-RestMethod -Uri "$KeycloakUrl/admin/realms/$Realm/roles" -Headers $headers -Method Post -Body $roleBody
        Write-Host "   Role created." -ForegroundColor Green
    }
} catch {
     Write-Error "Failed to create role: $_"
}

# 5. Create Test User
Write-Host "5. Creating User '$TestUser'..."
try {
    $users = Invoke-RestMethod -Uri "$KeycloakUrl/admin/realms/$Realm/users?username=$TestUser" -Headers $headers -Method Get
    if ($users.Count -gt 0) {
        Write-Host "   User already exists." -ForegroundColor Yellow
        $userId = $users[0].id
    } else {
        $userBody = @{
            username = $TestUser
            enabled = $true
            firstName = "Test"; lastName = "User"
            email = "test@example.com"
            credentials = @(@{ type="password"; value=$TestPass; temporary=$false })
        } | ConvertTo-Json
        Invoke-RestMethod -Uri "$KeycloakUrl/admin/realms/$Realm/users" -Headers $headers -Method Post -Body $userBody
        
        $users = Invoke-RestMethod -Uri "$KeycloakUrl/admin/realms/$Realm/users?username=$TestUser" -Headers $headers -Method Get
        $userId = $users[0].id
        Write-Host "   User created." -ForegroundColor Green
    }
} catch {
    Write-Error "Failed to create user: $_"
}

# 6. Assign Role to User
Write-Host "6. Assigning Role 'USER'..."
try {
    # Get Role representation
    $role = Invoke-RestMethod -Uri "$KeycloakUrl/admin/realms/$Realm/roles/USER" -Headers $headers -Method Get
    $roleJson = @($role) | ConvertTo-Json -Depth 5
    
    Invoke-RestMethod -Uri "$KeycloakUrl/admin/realms/$Realm/users/$userId/role-mappings/realm" -Headers $headers -Method Post -Body $roleJson
     Write-Host "   Role assigned." -ForegroundColor Green
} catch {
    Write-Error "Failed to assign role: $_"
}

# 7. Get User Token
Write-Host "7. Getting User Token..."
try {
    $userTokenParams = @{
        Uri = "$KeycloakUrl/realms/$Realm/protocol/openid-connect/token"
        Method = "Post"
        Body = @{
            username = $TestUser
            password = $TestPass
            grant_type = "password"
            client_id = $ClientId
        }
    }
    $userTokenResp = Invoke-RestMethod @userTokenParams
    $userToken = $userTokenResp.access_token
    Write-Host "   Success!" -ForegroundColor Green
} catch {
    Write-Error "Failed to login as test user. Check Keycloak logs."
}

# 8. Create Bank Account
Write-Host "8. Creating Bank Account..."
try {
    $accountHeaders = @{ Authorization = "Bearer $userToken"; "Content-Type" = "application/json" }
    $accountBody = '{ "ownerId": "' + $TestUser + '", "currency": "USD", "accountType": "CHECKING" }'
    
    $account = Invoke-RestMethod -Uri "$AccountServiceUrl/api/v1/accounts" -Headers $accountHeaders -Method Post -Body $accountBody
    
    Write-Host ">>> SETUP COMPLETE! <<<" -ForegroundColor Cyan
    Write-Host "Account Created Successfully!" -ForegroundColor Green
    Write-Host "Account ID: $($account.id)" -ForegroundColor Magenta
    Write-Host "Please copy this ID and use it in the Frontend."
} catch {
    $err = $_.Exception.Response
    if ($err.StatusCode -eq 401) {
        Write-Error "401 Unauthorized from Account Service. Issuer mismatch or invalid token."
    } elseif ($err.StatusCode -eq 500) {
        Write-Error "500 Internal Server Error from Account Service."
    } else {
        Write-Error "Failed to create account: $_"
    }
}
