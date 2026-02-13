# Tiltfile (root of project)
# Prometheus Banking Platform - Local Development with Hot-Reload
# 
# Usage:
#   tilt up       - Start development environment
#   tilt down     - Stop all resources
#   tilt up --stream - Start with console logs

# ═══════════════════════════════════════════════════════════════════════════
# CONFIGURATION
# ═══════════════════════════════════════════════════════════════════════════

# Use local k3d registry
# No registry needed for direct K3s import
# default_registry('localhost:5111')

# Allow k8s context (k3d cluster)
allow_k8s_contexts(['k3d-prometheus-local', 'default'])

# ═══════════════════════════════════════════════════════════════════════════
# INFRASTRUCTURE (Week 2 - already deployed)
# ═══════════════════════════════════════════════════════════════════════════

# Apply all k8s resources from local overlay
k8s_yaml(kustomize('k8s/overlays/local'))

# PostgreSQL - Database
k8s_resource(
    'postgres',
    labels=['infrastructure'],
    port_forwards=['15432:5432'],
    resource_deps=[]
)

# Redis - Cache/Sessions
k8s_resource(
    'redis',
    labels=['infrastructure'],
    port_forwards=['6379:6379'],
    resource_deps=[]
)

# Casdoor - Identity & Access Management (lightweight, ~128MB)
k8s_resource(
    'casdoor',
    labels=['infrastructure'],
    port_forwards=['8000:8000', '7001:8000'],
    resource_deps=['postgres']
)

# ═══════════════════════════════════════════════════════════════════════════
# DEVELOPMENT URLS
# ═══════════════════════════════════════════════════════════════════════════

local_resource(
    'dev-urls',
    cmd='''
echo "╔══════════════════════════════════════════════════════════════╗"
echo "║           PROMETHEUS LOCAL DEVELOPMENT URLS                  ║"
echo "╠══════════════════════════════════════════════════════════════╣"
echo "║  Tilt UI:     http://localhost:10350                         ║"
echo "║  PostgreSQL:  localhost:15432 (user: prometheus)             ║"
echo "║  Redis:       localhost:6379                                 ║"
echo "║  Casdoor:     http://localhost:8000 (admin/123)              ║"
echo "╚══════════════════════════════════════════════════════════════╝"
''',
    labels=['links'],
    auto_init=True
)

# ═══════════════════════════════════════════════════════════════════════════
# WATCH FOR CHANGES
# ═══════════════════════════════════════════════════════════════════════════

# Automatically reload when k8s manifests change
watch_file('k8s/')

# ═══════════════════════════════════════════════════════════════════════════
# APPLICATION SERVICES
# ═══════════════════════════════════════════════════════════════════════════

# Account Service (Java 21 + Spring Boot)
# Bulletproof path: Jib Build Tar -> K3d Image Import
# No Docker Daemon or Registry needed!
custom_build(
    'account-service:latest',
    command=r'''
        cd services/account-service && \
        ./gradlew jibBuildTar "-Djib.to.image=account-service:latest" && \
        wsl -d Ubuntu -u root k3s ctr -n k8s.io images import "/mnt/c/Java Developer/promethus/services/account-service/build/jib-image.tar"
    ''',
    deps=['services/account-service/src', 'services/account-service/build.gradle.kts'],
    skips_local_docker=True,
    live_update=[
        sync('./services/account-service/src', '/app/src'),
        run('cd /app && ./gradlew classes -x test --no-daemon', trigger=['./services/account-service/src']),
    ]
)

k8s_resource(
    'account-service',
    port_forwards=['8082:8080'],
    labels=['app'],
    resource_deps=['postgres', 'redis', 'casdoor']
)
