# teardown-local.ps1
# Clean up local k3d cluster for Prometheus development
# Run as: .\teardown-local.ps1

Write-Host "🧹 Tearing down Prometheus Local Development Environment..." -ForegroundColor Yellow

# Check if cluster exists
$existingCluster = k3d cluster list -o json 2>$null | ConvertFrom-Json | Where-Object { $_.name -eq "prometheus-local" }
if (-not $existingCluster) {
    Write-Host "ℹ️  Cluster 'prometheus-local' does not exist." -ForegroundColor Yellow
    exit 0
}

# Confirm deletion
Write-Host "⚠️  This will delete the 'prometheus-local' cluster and all its data." -ForegroundColor Red
$response = Read-Host "Are you sure you want to continue? (y/N)"
if ($response -ne 'y' -and $response -ne 'Y') {
    Write-Host "Aborted." -ForegroundColor Yellow
    exit 0
}

# Delete the cluster
Write-Host "🗑️  Deleting cluster 'prometheus-local'..." -ForegroundColor Yellow
k3d cluster delete prometheus-local

if ($LASTEXITCODE -eq 0) {
    Write-Host "✅ Cluster deleted successfully!" -ForegroundColor Green
} else {
    Write-Host "❌ Failed to delete cluster" -ForegroundColor Red
    exit 1
}

# Clean up any dangling resources
Write-Host "`n🧹 Cleaning up Docker resources..." -ForegroundColor Yellow
docker volume prune -f 2>$null
docker network prune -f 2>$null

Write-Host "`n✅ Cleanup complete!" -ForegroundColor Green
