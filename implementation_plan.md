# 🔥 Project Prometheus - Phase 1: Ultimate Implementation Plan
### Local-First Enhanced Edition v3.0
### Solo Developer | Local k3d → Hostinger VPS KVM4 + K3s + Linkerd

---

## 📋 Executive Summary

This **Local-First** plan lets you develop the entire Prometheus banking platform on your **local machine for $0/month**, then deploy to a VPS only when your code is production-ready. This approach:

- **Saves ~$125-175** in VPS costs during development
- **Provides real Kubernetes experience** locally with k3d
- **Uses identical manifests** for local and production
- **Reduces deployment risk** by testing everything locally first

> [!IMPORTANT]  
> **Cost Strategy**: Months 1-5 = **$0** (local development). Months 6-7 = **~$25/month** (VPS deployment). Total Phase 1 cost: **~$50-70** instead of ~$175+

---

## 🎯 Development Strategy Overview

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                    LOCAL-FIRST DEVELOPMENT STRATEGY                          │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│  PHASE A: LOCAL DEVELOPMENT (Months 1-5)                     COST: $0       │
│  ══════════════════════════════════════════════════════════════════════     │
│                                                                              │
│  Your Local Machine (16GB+ RAM recommended)                                  │
│  ┌───────────────────────────────────────────────────────────────────┐     │
│  │                         k3d CLUSTER                               │     │
│  │              (K3s running inside Docker containers)               │     │
│  │                                                                   │     │
│  │  ┌─────────────┐  ┌──────────────┐  ┌─────────────┐             │     │
│  │  │   Linkerd   │  │nginx-ingress │  │   ArgoCD    │             │     │
│  │  │   (mesh)    │  │+ ExternalDNS │  │   (GitOps)  │             │     │
│  │  └─────────────┘  └──────────────┘  └─────────────┘             │     │
│  │                                                                   │     │
│  │  ┌─────────────────────────────────────────────────────────────┐ │     │
│  │  │                  PROMETHEUS NAMESPACE                        │ │     │
│  │  │  ┌──────────┐  ┌──────────┐  ┌──────────┐  ┌──────────┐   │ │     │
│  │  │  │PostgreSQL│  │  Redis   │  │ Keycloak │  │   App    │   │ │     │
│  │  │  │          │  │          │  │          │  │(Spring)  │   │ │     │
│  │  │  └──────────┘  └──────────┘  └──────────┘  └──────────┘   │ │     │
│  │  └─────────────────────────────────────────────────────────────┘ │     │
│  │                                                                   │     │
│  │  GRAFANA ALLOY: Unified observability (metrics+logs+traces)     │     │
│  │  TILT: Hot-reload development                                    │     │
│  └───────────────────────────────────────────────────────────────────┘     │
│                                                                              │
│  ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ │
│                                                                              │
│  PHASE B: VPS DEPLOYMENT (Months 6-7)                   COST: ~$25/month   │
│  ══════════════════════════════════════════════════════════════════════     │
│                                                                              │
│  Hostinger VPS KVM4 (Subscribe only when ready!)                            │
│  ┌───────────────────────────────────────────────────────────────────┐     │
│  │                       K3s + LINKERD                               │     │
│  │               (Same manifests, real production)                   │     │
│  │                                                                   │     │
│  │  + Cloudflare (SSL, CDN, DDoS)                                   │     │
│  │  + cert-manager (Let's Encrypt)                                  │     │
│  │  + Velero (backups)                                              │     │
│  │  + Production monitoring                                         │     │
│  └───────────────────────────────────────────────────────────────────┘     │
│                                                                              │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## 💻 Local Development Requirements

### Minimum System Requirements

| Resource | Minimum | Recommended |
|----------|---------|-------------|
| **RAM** | 12 GB | 16 GB+ |
| **CPU** | 4 cores | 6+ cores |
| **Storage** | 50 GB free | 100 GB SSD |
| **OS** | Windows 10/11, macOS, Linux | Any |
| **Docker** | Docker Desktop or Rancher Desktop | Latest |

### Local RAM Budget (k3d Cluster)

| Component | RAM Allocation |
|-----------|----------------|
| Docker Desktop | ~1.5 GB |
| k3d (K3s) | ~1 GB |
| Linkerd Control Plane | ~400 MB |
| PostgreSQL | ~1 GB |
| Redis | ~256 MB |
| Keycloak | ~768 MB |
| Spring Boot App | ~1.5 GB |
| Monitoring (minimal) | ~500 MB |
| **TOTAL** | **~7-8 GB** |

> [!TIP]
> **Windows Users**: Configure WSL2 to use 10-12GB RAM in `.wslconfig` for best performance.

---

## 📊 Enhanced Technology Scoring (Local-First)

### Scoring Improvements from Community Review

| Gap Fixed | Original Score | Enhanced Score | Change |
|-----------|----------------|----------------|--------|
| **Security** | 6.5/10 | 8.5/10 | +2.0 |
| **Operability** | 7.0/10 | 8.5/10 | +1.5 |
| **Risk Level** | Medium-High | Low-Medium | ⬇️ |
| **Development Workflow** | 6.0/10 | 9.0/10 | +3.0 |

### Tools Added in Enhanced Plan

| Tool | Purpose | Phase |
|------|---------|-------|
| **k3d** | Local Kubernetes (K3s in Docker) | Local Dev |
| **Tilt** | Hot-reload development | Local Dev |
| **DevContainers** | Consistent dev environment | Local Dev |
| **nginx-ingress** | More predictable ingress for Cloudflare Proxy + ArgoCD Rollouts | Both |
| **ExternalDNS** | Automated DNS record management (Cloudflare) | Production |
| **Grafana Alloy** | Unified agent: metrics + logs + traces (replaces 3 agents) | Both |
| **Tempo** | Distributed tracing backend | Both |
| **Sealed Secrets** | Encrypted GitOps secrets | Both |
| **cert-manager** | Automatic TLS certificates | Production |
| **Velero** | Cluster & PV backups | Production |
| **Trivy** | Container vulnerability scanning | Both |
| **Kubescape** | K8s security compliance | Both |

---

## 📁 Enhanced Project Structure

```
prometheus/
├── .devcontainer/                      # VS Code Dev Container
│   ├── devcontainer.json               # Container configuration
│   ├── Dockerfile                      # Dev environment image
│   └── post-create.sh                  # Setup scripts
│
├── .github/
│   └── workflows/
│       ├── ci.yml                      # Build + Test + Security Scan
│       ├── security-scan.yml           # Trivy + Kubescape
│       └── release.yml                 # Semantic versioning + GHCR push
│
├── infrastructure/
│   ├── local/                          # LOCAL DEVELOPMENT
│   │   ├── k3d-config.yaml             # k3d cluster configuration
│   │   ├── setup-local.sh              # One-command local setup
│   │   ├── teardown-local.sh           # Clean up local cluster
│   │   └── docker-compose.yml          # Alternative: simpler local stack
│   │
│   ├── k3s/                            # VPS K3s installation
│   │   ├── install.sh
│   │   └── config.yaml
│   │
│   ├── linkerd/
│   │   ├── install.sh
│   │   └── values-local.yaml           # Lighter config for local
│   │
│   ├── nginx-ingress/                   # 🆕 Replaces Traefik
│   │   ├── install.sh
│   │   ├── values-local.yaml
│   │   └── values-prod.yaml
│   │
│   ├── external-dns/                    # 🆕 Automated DNS management
│   │   ├── install.sh
│   │   └── values.yaml
│   │
│   ├── grafana-alloy/                   # 🆕 Unified observability agent
│   │   ├── install.sh
│   │   ├── values-local.yaml
│   │   └── values-prod.yaml
│   │
│   ├── tempo/                           # 🆕 Distributed tracing backend
│   │   ├── install.sh
│   │   └── values-local.yaml
│   │
│   ├── cert-manager/                   # Production only
│   │   ├── install.sh
│   │   └── cluster-issuer.yaml
│   │
│   ├── sealed-secrets/
│   │   ├── install.sh
│   │   └── backup-key.sh
│   │
│   ├── velero/                         # Production only
│   │   ├── install.sh
│   │   └── schedule.yaml
│   │
│   └── argocd/
│       ├── install.sh
│       └── projects/
│
├── k8s/
│   ├── base/                           # Shared base configs
│   │   ├── namespace.yaml
│   │   ├── network-policies.yaml
│   │   ├── postgres/
│   │   ├── redis/
│   │   ├── keycloak/
│   │   └── app/
│   │
│   └── overlays/
│       ├── local/                      # LOCAL OVERRIDES
│       │   ├── kustomization.yaml
│       │   └── patches/
│       │       ├── reduced-resources.yaml
│       │       └── local-secrets.yaml  # Plain secrets (local only!)
│       │
│       └── prod/                       # PRODUCTION OVERRIDES
│           ├── kustomization.yaml
│           ├── sealed-secrets/         # Encrypted for GitOps
│           └── patches/
│               └── prod-resources.yaml
│
├── app/                                # Spring Boot Application (Java 21 + Virtual Threads)
│   ├── src/
│   │   └── main/java/com/prometheus/
│   │       ├── domain/
│   │       │   ├── model/
│   │       │   ├── event/
│   │       │   │   ├── DomainEvent.java
│   │       │   │   └── EventMetadata.java  # Versioning support
│   │       │   ├── service/
│   │       │   └── snapshot/             # Snapshot strategy
│   │       ├── infrastructure/
│   │       │   └── config/
│   │       │       └── VirtualThreadConfig.java  # Virtual threads configuration
│   │       └── api/
│   ├── Dockerfile
│   ├── Dockerfile.dev                  # Dev image with hot-reload
│   ├── build.gradle.kts                # Java 21 configuration
│   └── Tiltfile                        # Tilt configuration
│
├── monitoring/
│   ├── local/                          # Lighter monitoring for local
│   │   └── docker-compose.yml
│   └── prod/                           # Full monitoring for prod
│       ├── prometheus/
│       ├── grafana/
│       └── loki/
│
├── security/
│   ├── trivy/
│   │   └── scan-config.yaml
│   ├── kubescape/
│   │   └── config.yaml
│   └── policies/
│       ├── network-policies/
│       └── pod-security/
│
├── scripts/
│   ├── local/                          # Local development scripts
│   │   ├── start.sh                    # Start everything
│   │   ├── stop.sh                     # Stop everything
│   │   ├── logs.sh                     # View logs
│   │   └── reset-db.sh                 # Reset database
│   │
│   └── prod/                           # Production scripts
│       ├── deploy.sh
│       ├── backup.sh
│       └── restore.sh
│
├── docs/
│   ├── local-setup.md                  # Getting started locally
│   ├── architecture.md
│   ├── decisions/                      # ADRs
│   └── runbook.md
│
├── Tiltfile                            # Root Tilt configuration
├── .pre-commit-config.yaml
└── README.md
```

---

## 📅 Phase 1 Timeline: Local-First Edition (7 Months)

### Timeline Overview

| Phase | Months | Cost | Focus |
|-------|--------|------|-------|
| **A: Local Development** | 1-5 | **$0** | Code, test, iterate |
| **B: VPS Deployment** | 6-7 | **~$50** | Production hardening |
| **TOTAL** | 7 months | **~$50-70** | Full Phase 1 |

---

## 📆 PHASE A: Local Development (Months 1-5) - $0

### Month 1: Local Environment & Core Infrastructure 🖥️

#### Week 1: Development Environment Setup

```
Day 1-2: Install Prerequisites
───────────────────────────────────────────────
□ Install Docker Desktop (Windows/Mac) or Docker Engine (Linux)
  - Windows: https://docs.docker.com/desktop/install/windows-install/
  - Mac: https://docs.docker.com/desktop/install/mac-install/
  - Linux: https://docs.docker.com/engine/install/

□ Configure Docker resources:
  - Windows/Mac: Docker Desktop → Settings → Resources
  - Memory: 10-12 GB
  - CPUs: 4+
  - Swap: 2 GB

□ Install kubectl:
  # Windows (PowerShell as Admin)
  choco install kubernetes-cli
  
  # Mac
  brew install kubectl
  
  # Linux
  curl -LO "https://dl.k8s.io/release/$(curl -L -s https://dl.k8s.io/release/stable.txt)/bin/linux/amd64/kubectl"
  chmod +x kubectl && sudo mv kubectl /usr/local/bin/

□ Install k3d:
  # Windows (PowerShell as Admin)
  choco install k3d
  
  # Mac
  brew install k3d
  
  # Linux
  curl -s https://raw.githubusercontent.com/k3d-io/k3d/main/install.sh | bash

□ Install Helm:
  # Windows
  choco install kubernetes-helm
  
  # Mac
  brew install helm
  
  # Linux
  curl https://raw.githubusercontent.com/helm/helm/main/scripts/get-helm-3 | bash

□ Install Tilt:
  # Windows
  choco install tilt
  
  # Mac
  brew install tilt
  
  # Linux
  curl -fsSL https://raw.githubusercontent.com/tilt-dev/tilt/master/scripts/install.sh | bash

Day 3-4: Create k3d Cluster
───────────────────────────────────────────────
□ Create k3d cluster config:
```

```yaml
# infrastructure/local/k3d-config.yaml
apiVersion: k3d.io/v1alpha5
kind: Simple
metadata:
  name: prometheus-local
servers: 1
agents: 0
image: rancher/k3s:v1.29.0-k3s1
ports:
  - port: 80:80
    nodeFilters:
      - loadbalancer
  - port: 443:443
    nodeFilters:
      - loadbalancer
  - port: 5432:5432  # PostgreSQL (for local tools)
    nodeFilters:
      - loadbalancer
registries:
  create:
    name: prometheus-registry
    host: "0.0.0.0"
    hostPort: "5111"
options:
  k3d:
    wait: true
    timeout: "120s"
  k3s:
    extraArgs:
      - arg: --disable=traefik
        nodeFilters:
          - server:*
  kubeconfig:
    updateDefaultKubeconfig: true
    switchCurrentContext: true
```

```
□ Create the cluster:
  k3d cluster create --config infrastructure/local/k3d-config.yaml

□ Verify cluster:
  kubectl cluster-info
  kubectl get nodes
  # Should show: k3d-prometheus-local-server-0   Ready

Day 5: Install nginx-ingress (Local) 🆕
───────────────────────────────────────────────

> [!IMPORTANT]
> **PowerShell Users**: PowerShell does NOT support `\` for line continuation like Bash.
> All commands must be written on a SINGLE LINE. The examples below show both formats.

> [!WARNING]
> **ServiceMonitor Dependency**: If you enable `serviceMonitor.enabled: true` in values,
> you MUST install `kube-prometheus-stack` FIRST to get the ServiceMonitor CRDs.
> Otherwise you'll get: `no matches for kind "ServiceMonitor" in version "monitoring.coreos.com/v1"`

□ Add Helm repos:
  helm repo add ingress-nginx https://kubernetes.github.io/ingress-nginx
  helm repo add prometheus-community https://prometheus-community.github.io/helm-charts
  helm repo update

□ Install Prometheus Stack FIRST (required for ServiceMonitor CRDs):
  helm install prometheus prometheus-community/kube-prometheus-stack -n monitoring --create-namespace

□ Create local nginx-ingress values:
```

```yaml
# infrastructure/nginx-ingress/values-local.yaml
controller:
  replicaCount: 1
  resources:
    requests:
      cpu: 50m
      memory: 90Mi
    limits:
      cpu: 200m
      memory: 128Mi
  service:
    type: LoadBalancer
  metrics:
    enabled: true
    serviceMonitor:
      enabled: true
  config:
    use-forwarded-headers: "true"
    compute-full-forwarded-for: "true"
    use-proxy-protocol: "false"
```

```
□ Install nginx-ingress:
  # Bash/Linux/Mac (multi-line with \):
  helm install ingress-nginx ingress-nginx/ingress-nginx \
    -n ingress-nginx --create-namespace \
    -f infrastructure/nginx-ingress/values-local.yaml

  # PowerShell (SINGLE LINE - copy this entire line):
  helm install ingress-nginx ingress-nginx/ingress-nginx -n ingress-nginx --create-namespace -f infrastructure/nginx-ingress/values-local.yaml

□ Wait for nginx-ingress to be ready:
  # Bash/Linux/Mac:
  kubectl wait --namespace ingress-nginx \
    --for=condition=ready pod \
    --selector=app.kubernetes.io/component=controller \
    --timeout=120s

  # PowerShell (SINGLE LINE):
  kubectl wait --namespace ingress-nginx --for=condition=ready pod --selector=app.kubernetes.io/component=controller --timeout=120s

□ Verify nginx-ingress:
  kubectl get pods -n ingress-nginx
  kubectl get svc -n ingress-nginx

□ Access Grafana (bonus - from prometheus stack):
  # Get password:
  kubectl --namespace monitoring get secrets prometheus-grafana -o jsonpath="{.data.admin-password}" | base64 -d
  # PowerShell alternative for password:
  kubectl --namespace monitoring get secrets prometheus-grafana -o jsonpath="{.data.admin-password}" | ForEach-Object { [System.Text.Encoding]::UTF8.GetString([System.Convert]::FromBase64String($_)) }
  
  # Port forward to access Grafana:
  kubectl --namespace monitoring port-forward svc/prometheus-grafana 3000:80
  # Open http://localhost:3000 (user: admin)

Day 6-7: Install Linkerd (Local)
───────────────────────────────────────────────
□ Install Linkerd CLI:
  # Windows (PowerShell as Admin)
  choco install linkerd2
  
  # Mac
  brew install linkerd
  
  # Linux
  curl --proto '=https' --tlsv1.2 -sSfL https://run.linkerd.io/install | sh
  export PATH=$PATH:$HOME/.linkerd2/bin

□ Pre-check:
  linkerd check --pre

□ Install Linkerd CRDs:
  linkerd install --crds | kubectl apply -f -

□ Install Linkerd (minimal resources for local):
  linkerd install \
    --set proxyInit.resources.cpu.limit=50m \
    --set proxyInit.resources.memory.limit=50Mi \
    --set proxy.resources.cpu.limit=50m \
    --set proxy.resources.memory.limit=50Mi \
    | kubectl apply -f -

□ Wait and verify:
  linkerd check
  # All checks should pass

□ Install Linkerd Viz (optional for local, useful for debugging):
  linkerd viz install \
    --set resources.cpu.limit=50m \
    --set resources.memory.limit=50Mi \
    | kubectl apply -f -

□ Access dashboard:
  linkerd viz dashboard &
  # Opens browser to Linkerd dashboard
```

#### Week 2: Database Setup (Local)

> [!IMPORTANT]
> **Docker Desktop RAM Requirements**: Default Docker Desktop allocates only 3.7GB RAM.
> This is NOT enough to run PostgreSQL + Redis + Keycloak + Linkerd together!
> 
> **Recommended**: Increase Docker Desktop RAM to **8GB minimum**:
> - Docker Desktop → Settings → Resources → Memory → Set to 8GB+
> - Apply & Restart

> [!WARNING]
> **Keycloak OOMKilled Issue**: With limited RAM (<6GB), Keycloak will be killed by OOM.
> Solution: Either increase RAM or scale Keycloak to 0 replicas until you have more RAM.

```
Day 1-3: PostgreSQL on k3d
───────────────────────────────────────────────
□ Create prometheus namespace:
  kubectl create namespace prometheus
  kubectl annotate namespace prometheus linkerd.io/inject=enabled

□ Create local PostgreSQL secret (plain - local only!):
```

```yaml
# k8s/overlays/local/postgres-secret.yaml
apiVersion: v1
kind: Secret
metadata:
  name: postgres-credentials
  namespace: prometheus
type: Opaque
stringData:
  username: prometheus
  password: local-dev-password-123
  postgres-password: postgres-admin-123
  jdbc-url: jdbc:postgresql://postgres:5432/prometheus
```

```
□ Apply local secrets:
  kubectl apply -f k8s/overlays/local/postgres-secret.yaml

□ Create PostgreSQL StatefulSet (reduced resources):
```

```yaml
# k8s/base/postgres/statefulset.yaml
apiVersion: apps/v1
kind: StatefulSet
metadata:
  name: postgres
  namespace: prometheus
spec:
  serviceName: postgres-headless
  replicas: 1
  template:
    spec:
      containers:
      - name: postgres
        image: postgres:16-alpine
        resources:
          requests:
            memory: "256Mi"
            cpu: "100m"
          limits:
            memory: "1Gi"
            cpu: "500m"
```

```
□ Apply PostgreSQL:
  kubectl apply -k k8s/overlays/local/

□ Verify PostgreSQL:
  kubectl get pods -n prometheus
  # Wait for 2/2 (postgres + linkerd-proxy)
  
  kubectl wait --namespace prometheus --for=condition=ready pod --selector=app=postgres --timeout=180s
  kubectl logs -n prometheus postgres-0 -c postgres --tail=10

□ Test connection:
  kubectl port-forward -n prometheus svc/postgres 15432:5432
  # Connect to localhost:15432 with pgAdmin or psql

Day 4-5: Redis on k3d
───────────────────────────────────────────────
□ Apply Redis (reduced resources for local):
  kubectl apply -k k8s/overlays/local/

□ Verify Redis:
  kubectl get pods -n prometheus
  kubectl wait --namespace prometheus --for=condition=ready pod --selector=app=redis --timeout=180s
  kubectl exec -it -n prometheus redis-0 -c redis -- redis-cli ping
  # Should return: PONG

Day 6-7: Keycloak on k3d
───────────────────────────────────────────────

> [!CAUTION]
> Keycloak requires significant memory. If Docker Desktop has <6GB RAM:
> - Keycloak will crash with Exit Code 137 (OOMKilled)
> - Either increase RAM or skip Keycloak for now
> - You can scale Keycloak to 0: kubectl scale deployment keycloak -n prometheus --replicas=0

□ Create Keycloak local config:
```

```yaml
# k8s/base/keycloak/deployment.yaml
# NOTE: Optimized for LIMITED Docker Desktop memory (3-4GB)
apiVersion: apps/v1
kind: Deployment
metadata:
  name: keycloak
  namespace: prometheus
spec:
  replicas: 1  # Set to 0 if low on RAM
  template:
    spec:
      containers:
      - name: keycloak
        image: quay.io/keycloak/keycloak:23.0
        args:
        - start-dev
        - --http-enabled=true
        - --hostname-strict=false
        - --cache=local
        env:
        - name: KC_DB
          value: postgres
        - name: KC_DB_URL
          value: jdbc:postgresql://postgres:5432/prometheus
        - name: JAVA_OPTS_APPEND
          value: "-Xms128m -Xmx384m -XX:MaxMetaspaceSize=128m"
        resources:
          requests:
            memory: "256Mi"
            cpu: "100m"
          limits:
            memory: "512Mi"
            cpu: "500m"
        startupProbe:
          httpGet:
            path: /health/ready
            port: 8080
          initialDelaySeconds: 30
          periodSeconds: 10
          failureThreshold: 30
```

```
□ Apply Keycloak:
  kubectl apply -k k8s/overlays/local/

□ Scale Keycloak based on available RAM:
  # If Docker Desktop RAM < 6GB:
  kubectl scale deployment keycloak -n prometheus --replicas=0
  
  # If Docker Desktop RAM >= 8GB:
  kubectl scale deployment keycloak -n prometheus --replicas=1
  kubectl wait --namespace prometheus --for=condition=ready pod --selector=app=keycloak --timeout=600s

□ Access Keycloak (when running):
  kubectl port-forward -n prometheus svc/keycloak 8081:8080
  # Open http://localhost:8081
  # Login: admin / admin123 (defined in keycloak-secret.yaml)

□ Check Week 2 status:
  kubectl get pods -n prometheus
  # Expected with 8GB+ RAM:
  # NAME                        READY   STATUS    AGE
  # postgres-0                  2/2     Running   Xm
  # redis-0                     2/2     Running   Xm
  # keycloak-xxxxxx-xxxxx       2/2     Running   Xm

RAM Requirements Summary:
───────────────────────────────────────────────
  Component         | RAM Usage
  ------------------|------------------
  k3s server        | ~1.5-2GB
  PostgreSQL        | ~256MB-1GB
  Redis             | ~128-256MB
  Linkerd           | ~400MB
  nginx-ingress     | ~128MB
  Keycloak          | ~512MB-1GB
  ------------------|------------------
  TOTAL (all)       | ~4-5GB minimum
  RECOMMENDED       | 8GB Docker RAM
```

#### Week 3: Tilt Setup for Hot-Reload Development

> [!IMPORTANT]
> **Tilt Port Already In Use**: If you see `bind: Only one usage of each socket address`:
> ```powershell
> taskkill /F /IM tilt.exe
> ```
> Then try `tilt up` again.

> [!TIP]
> **Created Files**:
> - `Tiltfile` - Main Tilt configuration
> - `services/Dockerfile.dev.template` - Template for Spring Boot development

```
Day 1-3: Configure Tilt
───────────────────────────────────────────────
☑ Create root Tiltfile:
```

```python
# Tiltfile (root of project)
# Actual configuration created

# Use local k3d registry
default_registry('localhost:5111')
allow_k8s_contexts('k3d-prometheus-local')

# ═══════════════════════════════════════════════════════════════════════════
# INFRASTRUCTURE (deploy once, don't watch)
# ═══════════════════════════════════════════════════════════════════════════

k8s_yaml(kustomize('k8s/overlays/local'))

# Configure resources with port forwards
k8s_resource('postgres', labels=['infrastructure'], port_forwards=['15432:5432'])
k8s_resource('redis', labels=['infrastructure'], port_forwards=['6379:6379'])
k8s_resource('keycloak', labels=['infrastructure'], port_forwards=['8081:8080'])

# Development URLs helper
local_resource(
    'dev-urls',
    cmd='echo "PostgreSQL: localhost:15432 | Redis: localhost:6379 | Keycloak: localhost:8081"',
    labels=['links'],
    auto_init=True
)

# Watch for k8s manifest changes
watch_file('k8s/')

# ═══════════════════════════════════════════════════════════════════════════
# APPLICATION SERVICES (uncomment when services are created)
# ═══════════════════════════════════════════════════════════════════════════

# docker_build(
#     'prometheus/account-service',
#     context='./services/account-service',
#     dockerfile='./services/account-service/Dockerfile.dev',
#     live_update=[
#         sync('./services/account-service/src', '/app/src'),
#         run('cd /app && ./gradlew classes -x test --no-daemon', trigger=['./services/account-service/src']),
#     ],
#     ignore=['build/', '.gradle/', '*.class']
# )
```

```
☑ Create dev Dockerfile template:
```

```dockerfile
# services/Dockerfile.dev.template
FROM eclipse-temurin:21-jdk-alpine

WORKDIR /app

# Install required tools
RUN apk add --no-cache bash curl

# Copy Gradle wrapper and build files first (for caching)
COPY gradle gradle
COPY gradlew .
COPY build.gradle.kts .
COPY settings.gradle.kts .

# Make gradlew executable
RUN chmod +x gradlew

# Download dependencies (cached layer)
RUN ./gradlew dependencies --no-daemon || true

# Copy source code
COPY src src

# Enable Spring Boot DevTools for hot-reload
ENV SPRING_DEVTOOLS_RESTART_ENABLED=true
ENV SPRING_DEVTOOLS_LIVERELOAD_ENABLED=true

# Java 21 Virtual Threads + ZGC
ENV JAVA_OPTS="-XX:+UseZGC -XX:+ZGenerational -Xms256m -Xmx512m"
ENV SPRING_PROFILES_ACTIVE=local

EXPOSE 8080

# Run with Gradle bootRun for hot-reload
CMD ["./gradlew", "bootRun", "--no-daemon", "-Dspring.devtools.restart.enabled=true"]
```

```
Day 4-5: Run Tilt
───────────────────────────────────────────────
☑ Start Tilt:
  cd "c:\Java Developer\promethus"
  tilt up

☑ Open Tilt UI:
  # Automatically available at http://localhost:10350

☑ Port Forwards (auto-configured):
  PostgreSQL:  localhost:15432
  Redis:       localhost:6379
  Keycloak:    localhost:8081

□ Verify hot-reload (requires app services):
  - Create Spring Boot service
  - Edit a Java file
  - Watch Tilt detect change and rebuild


Day 6-7: DevContainers Setup (Optional but recommended)
───────────────────────────────────────────────
□ Create DevContainer config:
```

```json
// .devcontainer/devcontainer.json
{
  "name": "Prometheus Dev",
  "image": "mcr.microsoft.com/devcontainers/base:ubuntu",
  "features": {
    "ghcr.io/devcontainers/features/docker-in-docker:2": {},
    "ghcr.io/devcontainers/features/kubectl-helm-minikube:1": {
      "kubectl": "latest",
      "helm": "latest",
      "minikube": "none"
    },
    "ghcr.io/devcontainers/features/java:1": {
      "version": "21",
      "installGradle": true
    }
  },
  "postCreateCommand": ".devcontainer/post-create.sh",
  "customizations": {
    "vscode": {
      "extensions": [
        "vscjava.vscode-java-pack",
        "ms-kubernetes-tools.vscode-kubernetes-tools",
        "redhat.vscode-yaml",
        "ms-azuretools.vscode-docker"
      ]
    }
  },
  "forwardPorts": [8080, 8081, 5432, 6379],
  "mounts": [
    "source=${localWorkspaceFolder},target=/workspace,type=bind,consistency=cached"
  ]
}
```

```
□ Create post-create script:
```

```bash
#!/bin/bash
# .devcontainer/post-create.sh

# Install k3d
curl -s https://raw.githubusercontent.com/k3d-io/k3d/main/install.sh | bash

# Install Tilt
curl -fsSL https://raw.githubusercontent.com/tilt-dev/tilt/master/scripts/install.sh | bash

# Install Linkerd CLI
curl --proto '=https' --tlsv1.2 -sSfL https://run.linkerd.io/install | sh
echo 'export PATH=$PATH:$HOME/.linkerd2/bin' >> ~/.bashrc

# Install kubeseal
KUBESEAL_VERSION=0.24.5
curl -OL "https://github.com/bitnami-labs/sealed-secrets/releases/download/v${KUBESEAL_VERSION}/kubeseal-${KUBESEAL_VERSION}-linux-amd64.tar.gz"
tar -xvzf kubeseal-${KUBESEAL_VERSION}-linux-amd64.tar.gz
sudo install -m 755 kubeseal /usr/local/bin/kubeseal

echo "✅ Development environment ready!"
echo "Run: k3d cluster create --config infrastructure/local/k3d-config.yaml"
echo "Then: tilt up"
```

#### Week 4: CI/CD Pipeline (GitHub Actions)

> [!TIP]
> **Created Files**:
> - `.github/workflows/ci.yml` - Build, test, Trivy, Kubescape, GHCR push
> - `.github/workflows/cd.yml` - Deploy to VPS after CI success
> - `.github/workflows/pr-check.yml` - Lint, conventional commits, PR size
> - `.github/dependabot.yml` - Automated dependency updates
> - `.yamllint.yml` - YAML linting configuration

```
Day 1-3: Create CI Pipeline
───────────────────────────────────────────────
☑ Created ci.yml with:
  - Build & test job (Java 21, Gradle)
  - Trivy vulnerability scanner
  - Kubescape Kubernetes security scan
  - Docker build & push to GHCR (main only)
```

```yaml
# .github/workflows/ci.yml
name: CI

on:
  push:
    branches: [main, develop]
  pull_request:
    branches: [main]

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
    - uses: actions/checkout@v4
    
    - name: Set up JDK 21
      uses: actions/setup-java@v4
      with:
        java-version: '21'
        distribution: 'temurin'
        cache: gradle
    
    - name: Build
      run: cd app && ./gradlew build -x test
    
    - name: Unit Tests
      run: cd app && ./gradlew test
    
    - name: Integration Tests
      run: cd app && ./gradlew integrationTest
    
    - name: Build Docker Image
      run: docker build -t prometheus-app:${{ github.sha }} ./app

  security-scan:
    runs-on: ubuntu-latest
    needs: build
    steps:
    - uses: actions/checkout@v4
    
    - name: Build image for scanning
      run: docker build -t prometheus-app:scan ./app
    
    - name: Run Trivy vulnerability scanner
      uses: aquasecurity/trivy-action@master
      with:
        image-ref: 'prometheus-app:scan'
        format: 'table'
        exit-code: '1'
        severity: 'CRITICAL,HIGH'

  kubescape-scan:
    runs-on: ubuntu-latest
    steps:
    - uses: actions/checkout@v4
    
    - name: Kubescape scan
      uses: kubescape/github-action@main
      with:
        files: "k8s/"
        framework: nsa
        
  push-image:
    runs-on: ubuntu-latest
    needs: [build, security-scan]
    if: github.ref == 'refs/heads/main'
    steps:
    - uses: actions/checkout@v4
    
    - name: Login to GHCR
      uses: docker/login-action@v3
      with:
        registry: ghcr.io
        username: ${{ github.actor }}
        password: ${{ secrets.GITHUB_TOKEN }}
    
    - name: Build and Push
      uses: docker/build-push-action@v5
      with:
        context: ./app
        push: true
        tags: |
          ghcr.io/${{ github.repository }}/prometheus-app:${{ github.sha }}
          ghcr.io/${{ github.repository }}/prometheus-app:latest
```

---

### Month 2-3: Core Domain Implementation 💰

#### Focus Areas (Local Development)

```
Month 2: Domain Model & Event Sourcing
───────────────────────────────────────────────

Week 1-2: Value Objects & Domain Events
□ Implement AccountId, TransactionId (value objects)
□ Implement Money, Currency (value objects with validation)
□ Implement domain events with versioning:
  - AccountCreatedEvent (v1)
  - MoneyDepositedEvent (v1)
  - MoneyWithdrawnEvent (v1)
  - TransferExecutedEvent (v1)
□ Write comprehensive unit tests

Week 3-4: Account Aggregate & Event Sourcing
□ Implement Account aggregate
  - Command handlers (deposit, withdraw, transfer)
  - Event application
  - Invariant enforcement
□ Implement EventStoreRepository
  - PostgreSQL-backed
  - Optimistic concurrency
  - Event versioning support
□ Implement snapshot mechanism
  - Threshold-based snapshots
  - Snapshot storage
  - Reconstitution from snapshot + events
□ Integration tests with Testcontainers

───────────────────────────────────────────────

Month 3: Service Layer & Caching
───────────────────────────────────────────────

Week 1-2: Service Layer
□ Implement AccountService
  - createAccount()
  - deposit()
  - withdraw()
  - transfer()
  - getBalance()
  - getBalanceAtTime()
□ Implement idempotency handling
□ Implement transaction management

Week 3-4: Redis Caching & Projections
□ Implement BalanceCacheRepository (Redis)
□ Implement transaction history projection
□ Configure cache invalidation
□ Performance testing locally
```

### Month 4: API & Security 🔐

```
Week 1-2: REST API
□ Create REST controllers
  POST   /api/v1/accounts
  GET    /api/v1/accounts/{id}
  GET    /api/v1/accounts/{id}/balance
  POST   /api/v1/accounts/{id}/deposit
  POST   /api/v1/accounts/{id}/withdraw
  GET    /api/v1/accounts/{id}/transactions
□ Add OpenAPI documentation (springdoc)
□ Request validation
□ Error handling

Week 3-4: Authentication Integration
□ Configure Spring Security OAuth2 Resource Server
□ Integrate with Keycloak (local)
□ Implement rate limiting (Bucket4j + Redis)
□ Test authentication flows
□ API integration tests

Week 4: OpenTelemetry Integration 🆕
□ Add OpenTelemetry dependencies to build.gradle.kts:
```

```kotlin
// app/build.gradle.kts - Java 21 + Virtual Threads + OpenTelemetry
plugins {
    java
    id("org.springframework.boot") version "3.2.1"
    id("io.spring.dependency-management") version "1.1.4"
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

dependencies {
    // Spring Boot Starters
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-oauth2-resource-server")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    
    // Redis
    implementation("org.springframework.boot:spring-boot-starter-data-redis")
    
    // OpenTelemetry Auto-Instrumentation
    implementation("io.opentelemetry:opentelemetry-api:1.34.0")
    implementation("io.opentelemetry.instrumentation:opentelemetry-spring-boot-starter:2.0.0")
    
    // Micrometer → OpenTelemetry bridge
    implementation("io.micrometer:micrometer-tracing-bridge-otel")
    
    // Database
    runtimeOnly("org.postgresql:postgresql")
    
    // Testing
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.testcontainers:postgresql")
}
```

```
□ Configure OpenTelemetry in application.yaml:
```

```yaml
# app/src/main/resources/application.yaml

# ═══════════════════════════════════════════════════════════════════════════
# JAVA 21 VIRTUAL THREADS CONFIGURATION (Project Loom)
# ═══════════════════════════════════════════════════════════════════════════
# Virtual threads provide lightweight concurrency for I/O-bound operations.
# Each HTTP request runs on its own virtual thread - no need for reactive code!
spring:
  threads:
    virtual:
      enabled: true  # 🚀 Enable Virtual Threads for all Spring components

# Tomcat will automatically use virtual threads for request handling
server:
  tomcat:
    threads:
      max: 200  # With virtual threads, this is just a soft limit
  
# ═══════════════════════════════════════════════════════════════════════════
# OBSERVABILITY CONFIGURATION
# ═══════════════════════════════════════════════════════════════════════════
management:
  tracing:
    sampling:
      probability: 1.0  # 100% sampling for dev, reduce in prod

otel:
  exporter:
    otlp:
      endpoint: http://grafana-alloy.monitoring:4317
  resource:
    attributes:
      service.name: prometheus-banking
      deployment.environment: ${ENVIRONMENT:local}
```

```
□ Verify traces appear in Grafana Tempo:
  - Make API requests
  - Open Grafana → Explore → Tempo
  - Search for service: prometheus-banking
  - Click traces to see request flow + latency breakdown
```

#### Java 21 Virtual Threads Configuration 🧵

```
□ Create Virtual Threads Configuration class:
```

```java
// app/src/main/java/com/prometheus/infrastructure/config/VirtualThreadConfig.java
package com.prometheus.infrastructure.config;

import org.springframework.boot.web.embedded.tomcat.TomcatProtocolHandlerCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.core.task.support.TaskExecutorAdapter;
import org.springframework.scheduling.annotation.EnableAsync;

import java.util.concurrent.Executors;

/**
 * Java 21 Virtual Threads Configuration
 * 
 * Virtual threads (Project Loom) provide:
 * - Lightweight threads (millions can run concurrently)
 * - No need for reactive programming complexity
 * - Simple blocking code with async performance
 * - Perfect for I/O-bound operations (database, HTTP calls, etc.)
 */
@Configuration
@EnableAsync
public class VirtualThreadConfig {

    /**
     * Virtual thread executor for @Async methods
     * Each async call runs on its own virtual thread
     */
    @Bean
    public AsyncTaskExecutor applicationTaskExecutor() {
        return new TaskExecutorAdapter(
            Executors.newVirtualThreadPerTaskExecutor()
        );
    }

    /**
     * Configure Tomcat to use virtual threads for HTTP request handling
     * Spring Boot 3.2+ handles this automatically when spring.threads.virtual.enabled=true
     */
    @Bean
    public TomcatProtocolHandlerCustomizer<?> protocolHandlerVirtualThreadExecutorCustomizer() {
        return protocolHandler -> {
            protocolHandler.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        };
    }
}
```

```
□ Example Domain Service using Virtual Threads:
```

```java
// app/src/main/java/com/prometheus/domain/service/AccountService.java
package com.prometheus.domain.service;

import com.prometheus.domain.model.Account;
import com.prometheus.domain.model.Money;
import com.prometheus.domain.model.AccountId;
import com.prometheus.infrastructure.repository.EventStoreRepository;
import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Async;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.StructuredTaskScope;

/**
 * Account Service - leverages Java 21 Virtual Threads
 * 
 * With virtual threads, blocking I/O operations don't waste platform threads.
 * Write simple, synchronous code and get async performance!
 */
@Service
public class AccountService {

    private final EventStoreRepository eventStore;
    private final BalanceCacheRepository balanceCache;

    public AccountService(EventStoreRepository eventStore, 
                         BalanceCacheRepository balanceCache) {
        this.eventStore = eventStore;
        this.balanceCache = balanceCache;
    }

    /**
     * Simple synchronous code - virtual threads handle concurrency
     * No reactive types (Mono/Flux) needed!
     */
    public Account createAccount(String ownerId) {
        var account = Account.create(ownerId);
        eventStore.save(account);          // Blocking I/O - runs on virtual thread
        balanceCache.cache(account);       // Blocking I/O - runs on virtual thread
        return account;
    }

    /**
     * Parallel operations using Structured Concurrency (Java 21 Preview)
     * Both operations run concurrently on separate virtual threads
     */
    public AccountDetails getAccountDetails(AccountId accountId) {
        try (var scope = new StructuredTaskScope.ShutdownOnFailure()) {
            // Fork parallel tasks - each runs on its own virtual thread
            var accountFuture = scope.fork(() -> eventStore.load(accountId));
            var balanceFuture = scope.fork(() -> balanceCache.getBalance(accountId));
            
            // Wait for all tasks to complete
            scope.join().throwIfFailed();
            
            return new AccountDetails(
                accountFuture.get(),
                balanceFuture.get()
            );
        }
    }

    /**
     * @Async methods automatically use virtual thread executor
     * Fire-and-forget pattern for background processing
     */
    @Async
    public CompletableFuture<Void> processTransactionAsync(TransactionId id) {
        // This runs on a virtual thread
        var transaction = transactionRepository.load(id);
        auditService.log(transaction);
        notificationService.send(transaction);
        return CompletableFuture.completedFuture(null);
    }
}
```

```
□ Virtual Threads Benefits for Banking Platform:
  - Database queries: Each query blocks its virtual thread, not platform thread
  - Redis cache: High-throughput with simple blocking code
  - Keycloak integration: Token validation doesn't block other requests
  - Event sourcing: Event loading/saving is naturally I/O-bound
  
□ Performance expectations with Virtual Threads:
  - Handle 10,000+ concurrent requests with minimal platform threads
  - No thread pool exhaustion during database latency spikes
  - Simpler code than reactive alternatives (WebFlux)
  - Compatible with existing blocking libraries (JDBC, Redis clients)
```

### Month 5: Testing & Polish (Still Local!) 🧪

```
Week 1-2: Comprehensive Testing
□ Unit tests: >80% coverage on domain
□ Integration tests: All API endpoints
□ Contract tests: OpenAPI compliance
□ Security tests: OWASP ZAP scan (local)

Week 3-4: Local Load Testing & Optimization
□ Set up k6 for load testing:
  k6 run --vus 10 --duration 30s load-test.js
□ Target: 100 TPS on local k3d cluster
□ Identify bottlenecks
□ Optimize JVM settings
□ Optimize database queries

Week 5: Pre-Production Checklist
□ Code freeze
□ All tests passing
□ Documentation updated
□ Security scan clean
□ Ready for VPS deployment!
```

---

## 📆 PHASE B: VPS Deployment (Months 6-7) - ~$50

> [!IMPORTANT]
> **NOW is when you subscribe to Hostinger KVM4!** Your code is tested, working, and ready for production.

### Month 6: VPS Setup & Migration 🚀

#### Week 1: VPS Provisioning

```
Day 1: Subscribe to Hostinger KVM4
───────────────────────────────────────────────
□ Order Hostinger VPS KVM4
  - 4 vCPU, 16GB RAM, 200GB NVMe
  - ~$10/month (promo) or ~$25/month (regular)
  - Select Ubuntu 22.04 LTS
  - Choose datacenter near your users

□ Note credentials:
  - IP address
  - Root password
  - Store in password manager

Day 2-3: Server Hardening
───────────────────────────────────────────────
□ Create SSH key pair:
  ssh-keygen -t ed25519 -C "prometheus-prod"

□ Copy public key to server:
  ssh-copy-id -i ~/.ssh/id_ed25519.pub root@YOUR_VPS_IP

□ SSH to server and harden:
  ssh root@YOUR_VPS_IP
  
  # Create non-root user
  adduser prometheus
  usermod -aG sudo prometheus
  
  # Disable password auth
  sed -i 's/PasswordAuthentication yes/PasswordAuthentication no/' /etc/ssh/sshd_config
  sed -i 's/PermitRootLogin yes/PermitRootLogin prohibit-password/' /etc/ssh/sshd_config
  systemctl restart sshd

□ Configure firewall:
  ufw default deny incoming
  ufw default allow outgoing
  ufw allow 22/tcp
  ufw allow 80/tcp
  ufw allow 443/tcp
  ufw allow 6443/tcp
  ufw enable

□ Install fail2ban:
  apt update && apt install -y fail2ban
  systemctl enable fail2ban

□ Enable auto-updates:
  apt install -y unattended-upgrades
  dpkg-reconfigure -plow unattended-upgrades

Day 4-5: Install K3s (Production)
───────────────────────────────────────────────
□ Create K3s config:
  mkdir -p /etc/rancher/k3s
  cat > /etc/rancher/k3s/config.yaml << 'EOF'
  write-kubeconfig-mode: "0644"
  tls-san:
    - "your-domain.com"
    - "api.your-domain.com"
  disable:
    - traefik
  kubelet-arg:
    - "max-pods=110"
  EOF

□ Install K3s:
  curl -sfL https://get.k3s.io | sh -

□ Copy kubeconfig to local machine:
  scp prometheus@YOUR_VPS_IP:/etc/rancher/k3s/k3s.yaml ~/.kube/prometheus-prod.yaml
  # Edit: Replace 127.0.0.1 with YOUR_VPS_IP

□ Set up kubectl context:
  export KUBECONFIG=~/.kube/prometheus-prod.yaml
  kubectl get nodes

Day 6-7: Install Production Infrastructure
───────────────────────────────────────────────
□ Install nginx-ingress (production config):
  helm install ingress-nginx ingress-nginx/ingress-nginx \
    -n ingress-nginx --create-namespace \
    -f infrastructure/nginx-ingress/values-prod.yaml
□ Install Linkerd (production config)
□ Install cert-manager
□ Install Sealed Secrets (BACKUP THE KEY!)
□ Install ArgoCD
□ DNS is auto-managed by ExternalDNS (installed in Week 3)
```

#### Week 2: Deploy Application

```
Day 1-2: Sealed Secrets Migration
───────────────────────────────────────────────
□ Fetch Sealed Secrets public key from production:
  kubeseal --fetch-cert --controller-namespace kube-system > prod-pub-cert.pem

□ Seal all secrets for production:
  kubeseal --cert prod-pub-cert.pem < postgres-secret.yaml > k8s/overlays/prod/sealed-secrets/postgres.yaml
  kubeseal --cert prod-pub-cert.pem < redis-secret.yaml > k8s/overlays/prod/sealed-secrets/redis.yaml
  kubeseal --cert prod-pub-cert.pem < keycloak-secret.yaml > k8s/overlays/prod/sealed-secrets/keycloak.yaml

□ Commit sealed secrets to Git

Day 3-4: ArgoCD Deployment
───────────────────────────────────────────────
□ Connect ArgoCD to Git repository

□ Create ArgoCD Application:
```

```yaml
apiVersion: argoproj.io/v1alpha1
kind: Application
metadata:
  name: prometheus-banking
  namespace: argocd
spec:
  project: default
  source:
    repoURL: https://github.com/yourusername/prometheus
    targetRevision: main
    path: k8s/overlays/prod
  destination:
    server: https://kubernetes.default.svc
    namespace: prometheus
  syncPolicy:
    automated:
      prune: true
      selfHeal: true
```

```
□ Sync application:
  argocd app sync prometheus-banking

□ Watch deployment:
  kubectl get pods -n prometheus -w

Day 5-7: Production Configuration
───────────────────────────────────────────────
□ Create TLS Certificate (cert-manager):
  kubectl apply -f - <<EOF
  apiVersion: cert-manager.io/v1
  kind: Certificate
  metadata:
    name: prometheus-tls
    namespace: prometheus
  spec:
    secretName: prometheus-tls
    issuerRef:
      name: letsencrypt-prod
      kind: ClusterIssuer
    dnsNames:
    - api.yourdomain.com
    - auth.yourdomain.com
  EOF

□ Configure Keycloak for production:
  - Add realm export from local
  - Configure production URLs
  - Set up user federation if needed

□ Verify all services:
  kubectl get all -n prometheus
  linkerd viz stat deploy -n prometheus
```

#### Week 3: Observability & Backups 🆕

```
Day 1-2: Install Grafana Alloy (Unified Observability Agent)
───────────────────────────────────────────────
□ Add Grafana Helm repo:
  helm repo add grafana https://grafana.github.io/helm-charts
  helm repo update

□ Create Grafana Alloy production values:
```

```yaml
# infrastructure/grafana-alloy/values-prod.yaml
alloy:
  configMap:
    create: true
    content: |
      // Prometheus metrics collection
      prometheus.scrape "kubernetes_pods" {
        targets = discovery.kubernetes.pods.targets
        forward_to = [prometheus.remote_write.prod.receiver]
      }
      
      discovery.kubernetes "pods" {
        role = "pod"
        namespaces {
          names = ["prometheus"]
        }
      }
      
      prometheus.remote_write "prod" {
        endpoint {
          url = "http://prometheus-server.monitoring:9090/api/v1/write"
        }
      }
      
      // Loki log collection  
      loki.source.kubernetes "pods" {
        targets    = discovery.kubernetes.pods.targets
        forward_to = [loki.write.prod.receiver]
      }
      
      loki.write "prod" {
        endpoint {
          url = "http://loki.monitoring:3100/loki/api/v1/push"
        }
      }
      
      // OpenTelemetry traces
      otelcol.receiver.otlp "default" {
        grpc {
          endpoint = "0.0.0.0:4317"
        }
        http {
          endpoint = "0.0.0.0:4318"
        }
        output {
          traces = [otelcol.exporter.otlp.tempo.input]
        }
      }
      
      otelcol.exporter.otlp "tempo" {
        client {
          endpoint = "tempo.monitoring:4317"
          tls {
            insecure = true
          }
        }
      }

controller:
  type: daemonset

resources:
  requests:
    cpu: 100m
    memory: 256Mi
  limits:
    cpu: 500m
    memory: 512Mi
```

```
□ Install Grafana Alloy:
  helm install grafana-alloy grafana/alloy \
    -n monitoring --create-namespace \
    -f infrastructure/grafana-alloy/values-prod.yaml

Day 2-3: Install Tempo (Distributed Tracing)
───────────────────────────────────────────────
□ Install Tempo:
  helm install tempo grafana/tempo \
    -n monitoring \
    -f infrastructure/tempo/values-prod.yaml

□ Install kube-prometheus-stack (for Prometheus & Grafana UI):
  helm repo add prometheus-community https://prometheus-community.github.io/helm-charts
  helm install prometheus prometheus-community/kube-prometheus-stack \
    -n monitoring --create-namespace \
    -f monitoring/prod/prometheus/values.yaml

□ Install Loki for logging:
  helm install loki grafana/loki-stack \
    -n monitoring \
    -f monitoring/prod/loki/values.yaml

□ Configure Grafana data sources:
  - Prometheus: http://prometheus-server:9090
  - Loki: http://loki:3100
  - Tempo: http://tempo:3200

□ Configure Grafana dashboards:
  - JVM metrics (with trace exemplars)
  - PostgreSQL metrics
  - Linkerd golden metrics
  - Banking transactions dashboard (with trace links)

□ Set up alerting:
  - Create PrometheusRules
  - Configure Alertmanager (Telegram/Email)
  - Test alert firing

Day 3: Install ExternalDNS (Production) 🆕
───────────────────────────────────────────────
□ Create Cloudflare API token:
  - Go to Cloudflare Dashboard → My Profile → API Tokens
  - Create token with permissions: Zone:DNS:Edit
  - Copy the token securely

□ Create ExternalDNS secret:
  kubectl create namespace external-dns
  kubectl create secret generic cloudflare-api-token \
    -n external-dns \
    --from-literal=token=YOUR_CLOUDFLARE_API_TOKEN

□ Install ExternalDNS:
  helm repo add external-dns https://kubernetes-sigs.github.io/external-dns/
  helm install external-dns external-dns/external-dns \
    -n external-dns \
    -f infrastructure/external-dns/values.yaml

□ Verify ExternalDNS:
  kubectl logs -n external-dns -l app.kubernetes.io/name=external-dns
  # Should show: "All records are already up to date" or record updates

Day 4-5: Backup Setup (Velero)
───────────────────────────────────────────────
□ Create Backblaze B2 bucket:
  - Login to Backblaze
  - Create bucket: prometheus-backups
  - Create application key

□ Install Velero:
  velero install \
    --provider aws \
    --plugins velero/velero-plugin-for-aws:v1.8.0 \
    --bucket prometheus-backups \
    --secret-file ./credentials-velero \
    --backup-location-config s3Url=https://s3.us-west-002.backblazeb2.com,region=us-west-002

□ Create backup schedule:
  velero schedule create daily-backup \
    --schedule="0 3 * * *" \
    --ttl 168h

□ Create PostgreSQL PITR backup script:
  # Configure WAL-G for continuous archiving

□ Test restore procedure:
  velero backup create test-backup --include-namespaces prometheus
  # ... wait ...
  velero restore create test-restore --from-backup test-backup

Day 6-7: Security Hardening
───────────────────────────────────────────────
□ Apply Network Policies:
```

```yaml
apiVersion: networking.k8s.io/v1
kind: NetworkPolicy
metadata:
  name: default-deny-all
  namespace: prometheus
spec:
  podSelector: {}
  policyTypes:
  - Ingress
  - Egress
---
apiVersion: networking.k8s.io/v1
kind: NetworkPolicy
metadata:
  name: allow-app-to-postgres
  namespace: prometheus
spec:
  podSelector:
    matchLabels:
      app: prometheus-app
  policyTypes:
  - Egress
  egress:
  - to:
    - podSelector:
        matchLabels:
          app: postgres
    ports:
    - port: 5432
```

```
□ Run Kubescape security scan:
  kubescape scan framework nsa -n prometheus

□ Run Trivy scan on all images:
  trivy image ghcr.io/yourusername/prometheus-app:latest

□ Fix any critical/high vulnerabilities
```

### Month 7: Production Hardening & Launch 🎯

#### Week 1-2: Load Testing & Optimization

```
□ Run production load tests:
  k6 run -e BASE_URL=https://api.yourdomain.com load-test.js
  
  # Target: 100 TPS sustained for 1 hour
  # Monitor: Grafana dashboards during test

□ Analyze results:
  - P95 latency < 200ms
  - P99 latency < 500ms
  - Error rate < 0.1%

□ Optimize if needed:
  - JVM tuning
  - Connection pool sizing
  - Query optimization
  - Add caching

□ Document performance baseline
```

#### Week 3-4: Final Hardening & Documentation

```
□ Complete security audit:
  - OWASP Top 10 review
  - Penetration testing (basic)
  - Secrets rotation test

□ Complete disaster recovery test:
  - Full backup restore
  - PITR test
  - Failover procedure

□ Complete documentation:
  - Architecture diagrams
  - API documentation
  - Runbook
  - Incident response plan

□ Go-live checklist:
  - All tests passing
  - Monitoring active
  - Alerts configured
  - Backups verified
  - Team briefed
```

---

## 🎯 Phase 1 Exit Criteria

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                    PHASE 1 EXIT CRITERIA (Local-First)                       │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│  ✅ LOCAL DEVELOPMENT (Verified during Months 1-5)                          │
│  □ k3d cluster running with Linkerd                                        │
│  □ Tilt hot-reload working                                                  │
│  □ All services deployable via Kustomize                                   │
│  □ CI/CD pipeline (GitHub Actions) passing                                 │
│  □ Security scans (Trivy, Kubescape) clean                                │
│  □ >80% test coverage on domain                                            │
│  □ Load tested to 100 TPS locally                                          │
│                                                                              │
│  ✅ VPS PRODUCTION (Verified during Months 6-7)                             │
│  □ K3s cluster healthy on KVM4                                             │
│  □ Linkerd mTLS verified                                                   │
│  □ ArgoCD GitOps syncing                                                   │
│  □ cert-manager issuing certificates                                       │
│  □ Cloudflare protecting domain                                            │
│  □ Velero backups running daily                                            │
│  □ PostgreSQL PITR configured                                              │
│  □ Sealed Secrets key backed up                                            │
│  □ Monitoring + alerting active                                            │
│  □ Network policies enforced                                               │
│  □ Load tested to 100 TPS in production                                    │
│  □ Documentation complete                                                   │
│                                                                              │
│  ✅ BANKING FUNCTIONALITY                                                    │
│  □ Account creation working                                                  │
│  □ Deposit/Withdraw operations working                                      │
│  □ Event sourcing with snapshots working                                   │
│  □ Balance queries < 100ms P95                                             │
│  □ Idempotency handling verified                                           │
│  □ JWT authentication via Keycloak                                         │
│  □ Rate limiting enforced                                                  │
│                                                                              │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## 💰 Total Cost Summary

| Phase | Duration | Monthly Cost | Total Cost |
|-------|----------|--------------|------------|
| **Phase A: Local Dev** | 5 months | $0 | **$0** |
| **Phase B: VPS** | 2 months | ~$25 | **~$50** |
| **Backups (B2)** | 2 months | ~$2 | **~$4** |
| **Domain** | 7 months | ~$1 | **~$7** |
| **TOTAL** | 7 months | - | **~$60-70** |

**Savings vs. Original Plan**: ~$125-175 saved by developing locally first!

---

## 📊 Final Assessment

| Dimension | Score | Notes |
|-----------|-------|-------|
| **Overall Viability** | **9.0/10** | Local-first reduces risk significantly |
| **Cost Efficiency** | **10/10** | $60 total vs $175+ traditional approach |
| **Technical Complexity** | **7.0/10** | Same as before, but phased better |
| **Skill Value** | **10/10** | Full K8s + GitOps + Service Mesh |
| **Risk Level** | **Low** | Everything tested locally first |
| **Time Investment** | **7 months** | ~750-850 hours |

---

*Plan created: 2025-12-12*  
*Version: 3.0 (Local-First Enhanced)*  
*Infrastructure: Local k3d → Hostinger VPS KVM4*  
*Author: Solo Developer*
