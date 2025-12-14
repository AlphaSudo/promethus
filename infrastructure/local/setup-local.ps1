# setup-local.ps1
# One-command local k3d cluster setup for Prometheus development
# Run as: .\setup-local.ps1

Write-Host "🚀 Starting Prometheus Local Development Environment Setup..." -ForegroundColor Cyan

# Check prerequisites
Write-Host "`n📋 Checking prerequisites..." -ForegroundColor Yellow

# Check Docker
$dockerVersion = docker version --format '{{.Server.Version}}' 2>$null
if (-not $dockerVersion) {
    Write-Host "❌ Docker is not running. Please start Docker Desktop and try again." -ForegroundColor Red
    exit 1
}
Write-Host "✅ Docker: v$dockerVersion" -ForegroundColor Green

# Check kubectl
$kubectlVersion = kubectl version --client --short 2>$null
if (-not $kubectlVersion) {
    Write-Host "❌ kubectl is not installed. Install with: choco install kubernetes-cli" -ForegroundColor Red
    exit 1
}
Write-Host "✅ kubectl: installed" -ForegroundColor Green

# Check k3d
$k3dVersion = k3d version 2>$null
if (-not $k3dVersion) {
    Write-Host "❌ k3d is not installed. Install with: choco install k3d" -ForegroundColor Red
    exit 1
}
Write-Host "✅ k3d: installed" -ForegroundColor Green

# Check Helm
$helmVersion = helm version --short 2>$null
if (-not $helmVersion) {
    Write-Host "❌ Helm is not installed. Install with: choco install kubernetes-helm" -ForegroundColor Red
    exit 1
}
Write-Host "✅ Helm: $helmVersion" -ForegroundColor Green

# Create k3d cluster
Write-Host "`n🔧 Creating k3d cluster 'prometheus-local'..." -ForegroundColor Yellow

# Check if cluster already exists
$existingCluster = k3d cluster list -o json 2>$null | ConvertFrom-Json | Where-Object { $_.name -eq "prometheus-local" }
if ($existingCluster) {
    Write-Host "⚠️  Cluster 'prometheus-local' already exists." -ForegroundColor Yellow
    $response = Read-Host "Do you want to delete and recreate it? (y/N)"
    if ($response -eq 'y' -or $response -eq 'Y') {
        Write-Host "🗑️  Deleting existing cluster..." -ForegroundColor Yellow
        k3d cluster delete prometheus-local
    } else {
        Write-Host "Keeping existing cluster. Exiting..." -ForegroundColor Yellow
        exit 0
    }
}

# Create the cluster using config file
$scriptPath = Split-Path -Parent $MyInvocation.MyCommand.Path
$configPath = Join-Path $scriptPath "k3d-config.yaml"

k3d cluster create --config $configPath
if ($LASTEXITCODE -ne 0) {
    Write-Host "❌ Failed to create k3d cluster" -ForegroundColor Red
    exit 1
}

Write-Host "✅ k3d cluster created successfully!" -ForegroundColor Green

# Verify cluster
Write-Host "`n🔍 Verifying cluster..." -ForegroundColor Yellow
kubectl cluster-info
kubectl get nodes

# Show next steps
Write-Host "`n" -NoNewline
Write-Host "══════════════════════════════════════════════════════════════════════" -ForegroundColor Cyan
Write-Host "✅ Local Prometheus development environment is ready!" -ForegroundColor Green
Write-Host "══════════════════════════════════════════════════════════════════════" -ForegroundColor Cyan
Write-Host "`n📝 Next Steps:" -ForegroundColor Yellow
Write-Host "   1. Install nginx-ingress: helm install ingress-nginx ingress-nginx/ingress-nginx -n ingress-nginx --create-namespace"
Write-Host "   2. Install Linkerd: linkerd install --crds | kubectl apply -f -"
Write-Host "   3. Start developing with Tilt: tilt up"
Write-Host "`n📊 Cluster Info:" -ForegroundColor Yellow
Write-Host "   - Cluster Name: prometheus-local"
Write-Host "   - HTTP:  localhost:80"
Write-Host "   - HTTPS: localhost:443"
Write-Host "   - PostgreSQL: localhost:5432"
Write-Host "   - Local Registry: localhost:5111"
Write-Host "`n💡 Useful Commands:" -ForegroundColor Yellow
Write-Host "   - View pods: kubectl get pods -A"
Write-Host "   - Stop cluster: k3d cluster stop prometheus-local"
Write-Host "   - Delete cluster: .\teardown-local.ps1"
Write-Host ""
