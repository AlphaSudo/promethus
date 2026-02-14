#Requires -RunAsAdministrator
<#
.SYNOPSIS
    Connects Windows kubectl/Tilt to K3s running inside WSL2.

.DESCRIPTION
    This script automates the entire K3s-to-Windows connection pipeline:
    1. Detects the current WSL2 IP address (which changes on every reboot)
    2. Removes stale port proxy rules
    3. Creates a new port proxy: localhost:6443 → WSL2_IP:6443
    4. Adds a Windows Firewall rule if missing
    5. Copies fresh kubeconfig from K3s and patches the server URL
    6. Verifies connectivity with kubectl

.NOTES
    MUST be run as Administrator (netsh requires elevation).
    Run this after every WSL2/Windows reboot.

.EXAMPLE
    # Right-click PowerShell → Run as Administrator
    .\scripts\k3s-connect.ps1
#>

param(
    [string]$WslDistro = "Ubuntu",
    [int]$K3sPort = 6443,
    [string]$KubeConfigPath = "$env:USERPROFILE\.kube\config"
)

$ErrorActionPreference = "Stop"

Write-Host ""
Write-Host "╔══════════════════════════════════════════════════════════╗" -ForegroundColor Cyan
Write-Host "║       K3s-WSL2 Connection Setup (Prometheus)           ║" -ForegroundColor Cyan
Write-Host "╚══════════════════════════════════════════════════════════╝" -ForegroundColor Cyan
Write-Host ""

# ─────────────────────────────────────────────────────────────────
# Step 1: Verify K3s is running
# ─────────────────────────────────────────────────────────────────
Write-Host "[1/6] Checking if K3s is running in WSL2..." -ForegroundColor Yellow

try {
    $k3sCheck = wsl -d $WslDistro -u root -- k3s kubectl get nodes --no-headers 2>&1
    if ($LASTEXITCODE -ne 0) {
        Write-Host "  ✗ K3s is NOT running. Starting K3s..." -ForegroundColor Red
        wsl -d $WslDistro -u root -- sh -c "nohup k3s server --write-kubeconfig-mode 644 > /var/log/k3s.log 2>&1 &"
        Write-Host "  ⏳ Waiting 15 seconds for K3s to start..." -ForegroundColor Gray
        Start-Sleep -Seconds 15
        $k3sCheck = wsl -d $WslDistro -u root -- k3s kubectl get nodes --no-headers 2>&1
        if ($LASTEXITCODE -ne 0) {
            Write-Host "  ✗ K3s failed to start. Check: wsl -d $WslDistro -u root -- cat /var/log/k3s.log" -ForegroundColor Red
            exit 1
        }
    }
    Write-Host "  ✓ K3s is running: $($k3sCheck.Trim())" -ForegroundColor Green
}
catch {
    Write-Host "  ✗ Could not communicate with WSL2. Is '$WslDistro' installed?" -ForegroundColor Red
    Write-Host "    Error: $_" -ForegroundColor Gray
    exit 1
}

# ─────────────────────────────────────────────────────────────────
# Step 2: Detect WSL2 IP
# ─────────────────────────────────────────────────────────────────
Write-Host "[2/6] Detecting WSL2 IP address..." -ForegroundColor Yellow

$wslIP = (wsl -d $WslDistro -u root -- hostname -I).Trim().Split(" ")[0]

if (-not $wslIP -or $wslIP -eq "") {
    Write-Host "  ✗ Could not detect WSL2 IP address" -ForegroundColor Red
    exit 1
}

Write-Host "  ✓ WSL2 IP: $wslIP" -ForegroundColor Green

# ─────────────────────────────────────────────────────────────────
# Step 3: Configure port proxy
# ─────────────────────────────────────────────────────────────────
Write-Host "[3/6] Configuring port proxy (localhost:$K3sPort → ${wslIP}:$K3sPort)..." -ForegroundColor Yellow

# Remove any existing proxy for this port (ignore errors if none exists)
netsh interface portproxy delete v4tov4 listenport=$K3sPort listenaddress=127.0.0.1 2>$null

# Add fresh proxy
netsh interface portproxy add v4tov4 `
    listenport=$K3sPort `
    listenaddress=127.0.0.1 `
    connectport=$K3sPort `
    connectaddress=$wslIP

if ($LASTEXITCODE -ne 0) {
    Write-Host "  ✗ Failed to set up port proxy. Are you running as Administrator?" -ForegroundColor Red
    exit 1
}

# Also proxy for additional K3s services (kubelet metrics, etc.)
$extraPorts = @(10250, 8472)
foreach ($port in $extraPorts) {
    netsh interface portproxy delete v4tov4 listenport=$port listenaddress=127.0.0.1 2>$null
    netsh interface portproxy add v4tov4 listenport=$port listenaddress=127.0.0.1 connectport=$port connectaddress=$wslIP 2>$null
}

Write-Host "  ✓ Port proxy configured" -ForegroundColor Green

# Show all active proxies
Write-Host "    Active proxies:" -ForegroundColor Gray
netsh interface portproxy show v4tov4

# ─────────────────────────────────────────────────────────────────
# Step 4: Firewall rule
# ─────────────────────────────────────────────────────────────────
Write-Host "[4/6] Checking firewall rules..." -ForegroundColor Yellow

$existingRule = netsh advfirewall firewall show rule name="K3s API Server" 2>$null
if ($LASTEXITCODE -ne 0 -or -not $existingRule) {
    netsh advfirewall firewall add rule `
        name="K3s API Server" `
        dir=in `
        action=allow `
        protocol=tcp `
        localport=$K3sPort

    Write-Host "  ✓ Firewall rule created" -ForegroundColor Green
}
else {
    Write-Host "  ✓ Firewall rule already exists" -ForegroundColor Green
}

# ─────────────────────────────────────────────────────────────────
# Step 5: Copy fresh kubeconfig from K3s
# ─────────────────────────────────────────────────────────────────
Write-Host "[5/6] Syncing kubeconfig from K3s..." -ForegroundColor Yellow

# Backup existing kubeconfig
if (Test-Path $KubeConfigPath) {
    $backupPath = "$KubeConfigPath.backup-$(Get-Date -Format 'yyyyMMdd-HHmmss')"
    Copy-Item $KubeConfigPath $backupPath
    Write-Host "  ↳ Backed up existing kubeconfig to: $backupPath" -ForegroundColor Gray
}

# Create .kube directory if it doesn't exist
$kubeDir = Split-Path $KubeConfigPath -Parent
if (-not (Test-Path $kubeDir)) {
    New-Item -ItemType Directory -Path $kubeDir -Force | Out-Null
}

# Copy kubeconfig from K3s and patch the server URL
$rawConfig = wsl -d $WslDistro -u root -- cat /etc/rancher/k3s/k3s.yaml 2>&1

if ($LASTEXITCODE -ne 0) {
    Write-Host "  ✗ Could not read K3s kubeconfig" -ForegroundColor Red
    Write-Host "    Error: $rawConfig" -ForegroundColor Gray
    exit 1
}

# Replace the internal K3s server URL with localhost (which we're proxying)
$patchedConfig = $rawConfig -replace "https://127\.0\.0\.1:$K3sPort", "https://localhost:$K3sPort"

# Write to file
$patchedConfig | Out-File -FilePath $KubeConfigPath -Encoding utf8 -Force

Write-Host "  ✓ Kubeconfig written to: $KubeConfigPath" -ForegroundColor Green
Write-Host "    Server: https://localhost:$K3sPort" -ForegroundColor Gray

# ─────────────────────────────────────────────────────────────────
# Step 6: Verify connectivity
# ─────────────────────────────────────────────────────────────────
Write-Host "[6/6] Verifying cluster connectivity..." -ForegroundColor Yellow

# Small delay for proxy to stabilize
Start-Sleep -Seconds 2

try {
    $result = kubectl get nodes --request-timeout=10s 2>&1
    if ($LASTEXITCODE -eq 0) {
        Write-Host "  ✓ Connected to K3s cluster!" -ForegroundColor Green
        Write-Host ""
        Write-Host "  $result" -ForegroundColor White
    }
    else {
        Write-Host "  ✗ kubectl returned error:" -ForegroundColor Red
        Write-Host "    $result" -ForegroundColor Gray
        Write-Host ""
        Write-Host "  Troubleshooting:" -ForegroundColor Yellow
        Write-Host "    1. Try:  Test-NetConnection -ComputerName localhost -Port $K3sPort" -ForegroundColor Gray
        Write-Host "    2. Try:  wsl -d $WslDistro -u root -- k3s kubectl get nodes" -ForegroundColor Gray
        Write-Host "    3. Check WSL2 IP hasn't changed: wsl -d $WslDistro -u root -- hostname -I" -ForegroundColor Gray
        exit 1
    }
}
catch {
    Write-Host "  ✗ kubectl not found or failed: $_" -ForegroundColor Red
    exit 1
}

# ─────────────────────────────────────────────────────────────────
# Summary
# ─────────────────────────────────────────────────────────────────
Write-Host ""
Write-Host "╔══════════════════════════════════════════════════════════╗" -ForegroundColor Green
Write-Host "║  ✓ K3s connection established!                         ║" -ForegroundColor Green
Write-Host "║                                                        ║" -ForegroundColor Green
Write-Host "║  Next steps:                                           ║" -ForegroundColor Green
Write-Host "║    tilt up --stream=true                               ║" -ForegroundColor Green
Write-Host "║    cd dashboard && npm run dev                         ║" -ForegroundColor Green
Write-Host "╚══════════════════════════════════════════════════════════╝" -ForegroundColor Green
Write-Host ""
