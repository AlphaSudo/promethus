# My own readme
# تعريف ملف إعدادات K3d للـ cluster المحلي
apiVersion: k3d.io/v1alpha5  # نسخة الـ API الخاصة بإعدادات k3d
kind: Simple               # نوع الكلستر: بسيط (Simple) يعني كلستر واحد بدون تعقيدات
metadata:
  name: prometheus-local    # اسم الكلستر المحلي، هنا استخدمنا "prometheus-local"
servers: 1                  # عدد سيرفرات الـ control plane (Master node)
agents: 0                   # عدد الـ worker nodes، هنا صفر لأنه كلستر بسيط للتطوير
image: rancher/k3s:v1.29.0-k3s1  # صورة الـ k3s المستخدمة في الكلستر

ports:
  - port: 80:80             # تحويل البورت 80 في الكلستر للبورت 80 على الجهاز المحلي
    nodeFilters:
      - loadbalancer        # التطبيق ينطبق على نود الـ loadbalancer فقط
  - port: 443:443           # تحويل البورت 443 (HTTPS) للكلستر للبورت 443 على الجهاز المحلي
    nodeFilters:
      - loadbalancer
  - port: 15432:5432        # تحويل بورت PostgreSQL من 5432 في الكلستر للبورت 15432 على الجهاز المحلي
    nodeFilters:
      - loadbalancer

registries:
  create:
    name: prometheus-registry # اسم الريجستري المحلي اللي هيتم إنشاؤه
    host: "0.0.0.0"          # السماح بالاتصال من أي عنوان IP
    hostPort: "5111"          # البورت المحلي للـ registry

options:
  k3d:
    wait: true                # الانتظار لحد ما الكلستر يكون جاهز قبل الرجوع للـ CLI
    timeout: "120s"           # مهلة الانتظار 120 ثانية قبل فشل العملية
  k3s:
    extraArgs:
      - arg: --disable=traefik # تعطيل Traefik لأنه مش محتاج للتطوير المحلي
        nodeFilters:
          - server:*          # التطبيق على جميع السيرفر نود
  kubeconfig:
    updateDefaultKubeconfig: true   # تحديث kubeconfig الافتراضي مع معلومات الكلستر الجديد
    switchCurrentContext: true      # جعل الكلستر الجديد هو السياق الحالي في kubectl

########


### **أول أمر: إنشاء الكلستر**

```powershell
PS C:\Java Developer\promethus> k3d cluster create --config infrastructure/local/k3d-config.yaml
```

* ده الأمر اللي طلب إنشاء cluster باستخدام ملف الـ config اللي عملناه.

---

### **Logs أثناء الإنشاء**

```
INFO[0000] Using config file infrastructure/local/k3d-config.yaml (k3d.io/v1alpha5#simple)
```

* K3d بيأكد إنه استخدم الملف الصحيح للإعدادات (نسخة API v1alpha5، نوع Simple).

```
INFO[0000] portmapping '80:80' targets the loadbalancer: defaulting to [servers:*:proxy agents:*:proxy]
INFO[0000] portmapping '443:443' targets the loadbalancer: defaulting to [servers:*:proxy agents:*:proxy]
INFO[0000] portmapping '15432:5432' targets the loadbalancer: defaulting to [servers:*:proxy agents:*:proxy]
```

* K3d بيشرح إزاي البورتات اللي عرفتها في الـ YAML هتتحول للـ loadbalancer.
* كل البورتات (80, 443, 5432) تم توجيهها لكل السيرفرات والـ agents.

```
INFO[0000] Prep: Network
INFO[0000] Created network 'k3d-prometheus-local'
INFO[0000] Created image volume k3d-prometheus-local-images
```

* بيجهز شبكة Docker منفصلة للكلستر باسم `k3d-prometheus-local`.
* أنشأ volume لتخزين الـ Docker images المحلية باسم `k3d-prometheus-local-images`.

```
INFO[0000] Creating node 'prometheus-registry'
INFO[0001] Successfully created registry 'prometheus-registry'
```

* تم إنشاء registry محلي باسم `prometheus-registry`.
* جاهز لتخزين أي Docker images محليًا بدون الحاجة للإنترنت.

```
INFO[0001] Starting new tools node...
INFO[0002] Starting node 'k3d-prometheus-local-tools'
```

* K3d بيبدأ node أدوات مساعدة (tools node) لمهام الإدارة والفحص.

```
INFO[0003] Creating node 'k3d-prometheus-local-server-0'
INFO[0003] Creating LoadBalancer 'k3d-prometheus-local-serverlb'
```

* إنشاء السيرفر الرئيسي للـ control plane node.
* إنشاء loadbalancer node لتوجيه الترافيك بين nodes.

```
INFO[0004] Using the k3d-tools node to gather environment information
INFO[0006] Starting new tools node...
INFO[0006] Starting node 'k3d-prometheus-local-tools'
```

* يستخدم node الأدوات لجمع معلومات البيئة.
* يبدأ مرة ثانية node أدوات (أحيانًا K3d بيكرر العملية للتحقق من الشبكة).

```
INFO[0008] Starting cluster 'prometheus-local'
INFO[0008] Starting servers...
INFO[0009] Starting node 'k3d-prometheus-local-server-0'
INFO[0020] All agents already running.
```

* بدء تشغيل cluster والسيرفر الأساسي.
* لا يوجد agents إضافية، لذلك كل الـ agents جاهزة بالفعل.

```
INFO[0020] Starting helpers...
INFO[0020] Starting node 'prometheus-registry'
INFO[0020] Starting node 'k3d-prometheus-local-serverlb'
```

* بدأ nodes المساعدة (registry و loadbalancer).

```
INFO[0028] Injecting records for hostAliases (incl. host.k3d.internal) and for 4 network members into CoreDNS configmap...
```

* K3d بيضيف aliases داخل DNS الخاص بالـ cluster (CoreDNS) لتسهيل التواصل بين nodes.

```
INFO[0033] Cluster 'prometheus-local' created successfully!
INFO[0033] You can now use it like this:
kubectl cluster-info
```

* تم إنشاء الكلستر بنجاح.
* يقترح استخدام الأمر `kubectl cluster-info` للتحقق من حالة الكلستر.

---

### **التحقق من الكلستر**

```powershell
PS C:\Java Developer\promethus> kubectl cluster-info
```

* يعرض معلومات عن السيرفر الرئيسي والخدمات الأساسية:

```
Kubernetes control plane is running at https://host.docker.internal:6148
CoreDNS is running at https://host.docker.internal:6148/api/v1/namespaces/kube-system/services/kube-dns:dns/proxy
Metrics-server is running at https://host.docker.internal:6148/api/v1/namespaces/kube-system/services/https:metrics-server:https/proxy
```

* `control plane`: الـ Master node URL
* `CoreDNS`: خدمة الـ DNS داخل الكلستر
* `Metrics-server`: لجمع metrics عن الـ nodes و pods

---

### **عرض الـ nodes**

```powershell
PS C:\Java Developer\promethus> kubectl get nodes
```

* يعرض كل nodes الموجودة في الكلستر:

```
NAME                            STATUS   ROLES                  AGE   VERSION
k3d-prometheus-local-server-0   Ready    control-plane,master   87s   v1.29.0+k3s1
```

* `NAME`: اسم node
* `STATUS`: Ready → جاهز للعمل
* `ROLES`: control-plane, master → node أساسي يتحكم بالكلستر
* `AGE`: عمر node منذ الإنشاء
* `VERSION`: نسخة Kubernetes / k3s

---

## Day 5: Install nginx-ingress (Local) 🆕

### ⚠️ ملاحظات هامة قبل البدء

#### 1. PowerShell لا يدعم `\` لاستكمال الأسطر
في Bash/Linux، يمكنك كتابة الأوامر الطويلة على عدة أسطر باستخدام `\`:
```bash
# ❌ هذا يعمل في Bash فقط، لن يعمل في PowerShell!
helm install ingress-nginx ingress-nginx/ingress-nginx \
  -n ingress-nginx --create-namespace \
  -f infrastructure/nginx-ingress/values-local.yaml
```

**في PowerShell، يجب كتابة الأمر كله على سطر واحد:**
```powershell
# ✅ الطريقة الصحيحة في PowerShell
helm install ingress-nginx ingress-nginx/ingress-nginx -n ingress-nginx --create-namespace -f infrastructure/nginx-ingress/values-local.yaml
```

#### 2. ServiceMonitor يحتاج Prometheus CRDs أولاً
إذا كان ملف `values-local.yaml` يحتوي على:
```yaml
metrics:
  serviceMonitor:
    enabled: true
```
ستحصل على خطأ:
```
Error: no matches for kind "ServiceMonitor" in version "monitoring.coreos.com/v1"
ensure CRDs are installed first
```

**الحل:** يجب تثبيت `kube-prometheus-stack` أولاً قبل nginx-ingress.

---

### الخطوة 1: إضافة Helm repos

```powershell
# إضافة nginx-ingress repo
helm repo add ingress-nginx https://kubernetes.github.io/ingress-nginx

# إضافة prometheus-community repo (مطلوب لـ ServiceMonitor CRDs)
helm repo add prometheus-community https://prometheus-community.github.io/helm-charts

# تحديث الـ repos
helm repo update
```

---

### الخطوة 2: تثبيت Prometheus Stack أولاً (مطلوب لـ ServiceMonitor)

```powershell
helm install prometheus prometheus-community/kube-prometheus-stack -n monitoring --create-namespace
```

**ما يتم تثبيته:**
- Prometheus (لجمع الـ metrics)
- Grafana (لعرض الـ dashboards)
- Alertmanager (للتنبيهات)
- ServiceMonitor CRDs (مطلوب لـ nginx-ingress)

**للحصول على كلمة مرور Grafana:**
```powershell
kubectl --namespace monitoring get secrets prometheus-grafana -o jsonpath="{.data.admin-password}" | ForEach-Object { [System.Text.Encoding]::UTF8.GetString([System.Convert]::FromBase64String($_)) }
```

**للوصول لـ Grafana:**
```powershell
kubectl --namespace monitoring port-forward svc/prometheus-grafana 3000:80
# ثم افتح http://localhost:3000 (المستخدم: admin)
```

---

### الخطوة 3: إنشاء ملف إعدادات nginx-ingress

```yaml
# infrastructure/nginx-ingress/values-local.yaml
controller:
  replicaCount: 1                    # نسخة واحدة فقط للتطوير المحلي
  resources:
    requests:
      cpu: 50m                       # طلب CPU منخفض
      memory: 90Mi                   # طلب ذاكرة منخفضة
    limits:
      cpu: 200m                      # حد أقصى للـ CPU
      memory: 128Mi                  # حد أقصى للذاكرة
  service:
    type: LoadBalancer               # نوع الخدمة: LoadBalancer
  metrics:
    enabled: true                    # تفعيل الـ metrics
    serviceMonitor:
      enabled: true                  # تفعيل ServiceMonitor (يحتاج Prometheus CRDs)
  config:
    use-forwarded-headers: "true"    # استخدام headers المحولة
    compute-full-forwarded-for: "true"
    use-proxy-protocol: "false"
```

---

### الخطوة 4: تثبيت nginx-ingress

```powershell
helm install ingress-nginx ingress-nginx/ingress-nginx -n ingress-nginx --create-namespace -f infrastructure/nginx-ingress/values-local.yaml
```

---

### الخطوة 5: انتظار جاهزية nginx-ingress

```powershell
kubectl wait --namespace ingress-nginx --for=condition=ready pod --selector=app.kubernetes.io/component=controller --timeout=120s
```

---

### الخطوة 6: التحقق من التثبيت

```powershell
# عرض pods في namespace ingress-nginx
kubectl get pods -n ingress-nginx

# عرض services
kubectl get svc -n ingress-nginx
```

**النتيجة المتوقعة:**
```
NAME                                        READY   STATUS    RESTARTS   AGE
ingress-nginx-controller-xxxxxxxxxx-xxxxx   1/1     Running   0          2m
```

---

### ملخص الأوامر بالترتيب الصحيح

```powershell
# 1. إضافة Helm repos
helm repo add ingress-nginx https://kubernetes.github.io/ingress-nginx
helm repo add prometheus-community https://prometheus-community.github.io/helm-charts
helm repo update

# 2. تثبيت Prometheus Stack أولاً (للـ CRDs)
helm install prometheus prometheus-community/kube-prometheus-stack -n monitoring --create-namespace

# 3. تثبيت nginx-ingress
helm install ingress-nginx ingress-nginx/ingress-nginx -n ingress-nginx --create-namespace -f infrastructure/nginx-ingress/values-local.yaml

# 4. التحقق
kubectl get pods -n ingress-nginx
kubectl get pods -n monitoring
```

---

## Day 6-7: Install Linkerd (Service Mesh) 🔗

### ⚠️ ملاحظات هامة

#### 1. Lightweight Local Setup
لتوفير الموارد، تم تعطيل Prometheus Stack لأنه كان يستهلك 500% CPU.
الإعداد الحالي خفيف ويعمل على Docker Desktop بـ 3.7GB RAM.

#### 2. Linkerd CLI Download
بدلاً من chocolatey (يحتاج admin)، تم تنزيل CLI مباشرة:
```powershell
Invoke-WebRequest -Uri "https://github.com/linkerd/linkerd2/releases/download/stable-2.14.10/linkerd2-cli-stable-2.14.10-windows.exe" -OutFile "$env:USERPROFILE\linkerd.exe"
```

---

### الخطوة 1: التحقق من المتطلبات

```powershell
# التحقق من إصدار CLI
& "$env:USERPROFILE\linkerd.exe" version --client

# فحص ما قبل التثبيت
& "$env:USERPROFILE\linkerd.exe" check --pre
```

**النتيجة المتوقعة:**
```
kubernetes-api
--------------
√ can initialize the client
√ can query the Kubernetes API

Status check results are √
```

---

### الخطوة 2: تثبيت Linkerd CRDs

```powershell
& "$env:USERPROFILE\linkerd.exe" install --crds | kubectl apply -f -
```

**ما يتم تثبيته:**
- CustomResourceDefinitions للـ AuthorizationPolicies
- ServerAuthorizations
- Servers و HTTPRoutes

---

### الخطوة 3: تثبيت Control Plane

```powershell
# تثبيت بالإعدادات الافتراضية (الأفضل للاستقرار)
& "$env:USERPROFILE\linkerd.exe" install | kubectl apply -f -
```

> ⚠️ **لا تستخدم resource limits منخفضة جداً!**
> الأمر التالي سيفشل:
> ```powershell
> # ❌ هذا لن يعمل - limits منخفضة جداً
> --set proxy.resources.cpu.limit=50m
> ```

---

### الخطوة 4: التحقق من التثبيت

```powershell
# فحص شامل لكل مكونات Linkerd
& "$env:USERPROFILE\linkerd.exe" check
```

**النتيجة المتوقعة:**
```
linkerd-existence
-----------------
√ 'linkerd-config' config map exists
√ control plane replica sets are ready

linkerd-identity
----------------
√ certificate config is valid
√ trust anchors are using supported crypto algorithm

Status check results are √
```

---

### الخطوة 5: عرض Pods

```powershell
kubectl get pods -n linkerd
```

**النتيجة المتوقعة:**
```
NAME                                     READY   STATUS    RESTARTS   AGE
linkerd-identity-xxxxxxxxx-xxxxx         2/2     Running   0          2m
linkerd-proxy-injector-xxxxxxxxx-xxxxx   2/2     Running   0          2m
linkerd-destination-xxxxxxxxx-xxxxx      4/4     Running   0          2m
```

---

### المكونات الأساسية لـ Linkerd:

| Component | الوظيفة |
|-----------|---------|
| **linkerd-identity** | إدارة الـ TLS certificates للـ mTLS |
| **linkerd-destination** | الـ service discovery و traffic policies |
| **linkerd-proxy-injector** | حقن الـ sidecar proxy تلقائياً |

---

### ملخص الأوامر بالترتيب الصحيح

```powershell
# 1. تنزيل Linkerd CLI
Invoke-WebRequest -Uri "https://github.com/linkerd/linkerd2/releases/download/stable-2.14.10/linkerd2-cli-stable-2.14.10-windows.exe" -OutFile "$env:USERPROFILE\linkerd.exe"

# 2. التحقق من المتطلبات
& "$env:USERPROFILE\linkerd.exe" check --pre

# 3. تثبيت CRDs
& "$env:USERPROFILE\linkerd.exe" install --crds | kubectl apply -f -

# 4. تثبيت Control Plane
& "$env:USERPROFILE\linkerd.exe" install | kubectl apply -f -

# 5. التحقق من التثبيت
& "$env:USERPROFILE\linkerd.exe" check

# 6. عرض Pods
kubectl get pods -n linkerd
```

---

## ✅ ملخص Week 1 Complete!

| Day | Task | Status |
|-----|------|--------|
| Day 1-2 | Prerequisites (Docker, kubectl, k3d, Helm, Tilt) | ✅ |
| Day 3-4 | Create k3d Cluster | ✅ |
| Day 5 | Install nginx-ingress | ✅ |
| Day 6-7 | Install Linkerd | ✅ |

### المكونات الحالية:
```
k3d-prometheus-local (cluster)
├── ingress-nginx (namespace)
│   └── ingress-nginx-controller (LoadBalancer: 80, 443)
└── linkerd (namespace)
    ├── linkerd-identity
    ├── linkerd-destination
    └── linkerd-proxy-injector
```

---

# Week 2: Database Setup (Local) 🗄️

## ملخص Week 2

| Day | Task | Status |
|-----|------|--------|
| Day 1-3 | PostgreSQL on k3d | ✅ |
| Day 4-5 | Redis on k3d | ✅ |
| Day 6-7 | Keycloak on k3d | ⚠️ (يحتاج RAM أكثر) |

---

## ⚠️ تحذير هام: Docker Desktop RAM

**المشكلة:** Docker Desktop الافتراضي يستخدم 3.7GB RAM فقط.

**النتيجة:**
- PostgreSQL + Redis = ✅ يعملان بدون مشاكل
- Keycloak = ❌ يتوقف (OOMKilled) لعدم كفاية الذاكرة

**الحل:** زيادة RAM في Docker Desktop:
1. افتح Docker Desktop → Settings → Resources
2. ارفع Memory إلى 8GB أو أكثر
3. Apply & Restart
4. شغل Keycloak: `kubectl scale deployment keycloak -n prometheus --replicas=1`

---

## Day 1-3: PostgreSQL on k3d

### الخطوة 1: إنشاء prometheus namespace مع Linkerd

```powershell
kubectl create namespace prometheus
kubectl annotate namespace prometheus linkerd.io/inject=enabled
```

**ما يحدث:**
- إنشاء namespace خاص بالتطبيق
- تفعيل حقن Linkerd sidecar لكل pod في هذا الـ namespace

---

### الخطوة 2: إنشاء Secret للـ PostgreSQL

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

> ⚠️ **Local Only!** لا تستخدم هذه الكلمات السرية في Production!

---

### الخطوة 3: إنشاء PostgreSQL StatefulSet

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
  selector:
    matchLabels:
      app: postgres
  template:
    spec:
      containers:
      - name: postgres
        image: postgres:16-alpine
        ports:
        - containerPort: 5432
        resources:
          requests:
            memory: "256Mi"
            cpu: "100m"
          limits:
            memory: "1Gi"
            cpu: "500m"
        volumeMounts:
        - name: postgres-data
          mountPath: /var/lib/postgresql/data
  volumeClaimTemplates:
  - metadata:
      name: postgres-data
    spec:
      accessModes: ["ReadWriteOnce"]
      resources:
        requests:
          storage: 5Gi
```

---

### الخطوة 4: تطبيق PostgreSQL

```powershell
kubectl apply -k k8s/overlays/local/
```

### الخطوة 5: التحقق

```powershell
# انتظر حتى يكون جاهزاً
kubectl wait --namespace prometheus --for=condition=ready pod --selector=app=postgres --timeout=180s

# عرض pods
kubectl get pods -n prometheus

# عرض logs
kubectl logs -n prometheus postgres-0 -c postgres --tail=10
```

**النتيجة المتوقعة:**
```
NAME         READY   STATUS    RESTARTS   AGE
postgres-0   2/2     Running   0          2m
```

> 📝 **2/2** يعني: postgres container + linkerd-proxy sidecar

---

## Day 4-5: Redis on k3d

### Redis StatefulSet

```yaml
# k8s/base/redis/statefulset.yaml
apiVersion: apps/v1
kind: StatefulSet
metadata:
  name: redis
  namespace: prometheus
spec:
  serviceName: redis-headless
  replicas: 1
  template:
    spec:
      containers:
      - name: redis
        image: redis:7-alpine
        command:
        - redis-server
        - --appendonly
        - "yes"
        - --maxmemory
        - "256mb"
        - --maxmemory-policy
        - "allkeys-lru"
        resources:
          requests:
            memory: "128Mi"
            cpu: "50m"
          limits:
            memory: "256Mi"
            cpu: "200m"
```

**ملاحظات:**
- `--appendonly yes`: تفعيل AOF persistence
- `--maxmemory 256mb`: حد أقصى للذاكرة
- `--maxmemory-policy allkeys-lru`: حذف المفاتيح الأقل استخداماً

---

### التحقق من Redis

```powershell
# انتظر حتى يكون جاهزاً
kubectl wait --namespace prometheus --for=condition=ready pod --selector=app=redis --timeout=180s

# اختبار Redis
kubectl exec -it -n prometheus redis-0 -c redis -- redis-cli ping
# المتوقع: PONG
```

---

## Day 6-7: Keycloak on k3d

### Keycloak Deployment (يحتاج RAM أكثر)

```yaml
# k8s/base/keycloak/deployment.yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: keycloak
  namespace: prometheus
spec:
  replicas: 1  # مُعد على 0 حالياً بسبب نقص RAM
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
          limits:
            memory: "512Mi"
```

---

### تشغيل Keycloak (بعد زيادة RAM)

```powershell
# بعد رفع Docker Desktop RAM إلى 8GB:
kubectl scale deployment keycloak -n prometheus --replicas=1

# انتظر حتى يكون جاهزاً (قد يستغرق 3-5 دقائق)
kubectl wait --namespace prometheus --for=condition=ready pod --selector=app=keycloak --timeout=600s

# الوصول إلى Keycloak
kubectl port-forward -n prometheus svc/keycloak 8081:8080
# افتح http://localhost:8081 (user: admin, password: admin123)
```

---

## هيكل الملفات المُنشأة

```
k8s/
├── base/
│   ├── postgres/
│   │   ├── kustomization.yaml   # تجميع موارد PostgreSQL
│   │   ├── service.yaml         # Services (headless + ClusterIP)
│   │   └── statefulset.yaml     # StatefulSet مع PVC
│   ├── redis/
│   │   ├── kustomization.yaml
│   │   ├── service.yaml
│   │   └── statefulset.yaml
│   └── keycloak/
│       ├── kustomization.yaml
│       ├── service.yaml
│       └── deployment.yaml
└── overlays/
    └── local/
        ├── kustomization.yaml    # يربط الكل
        ├── postgres-secret.yaml  # بيانات اعتماد PostgreSQL
        └── keycloak-secret.yaml  # بيانات اعتماد Keycloak
```

---

## ملخص الأوامر Week 2

```powershell
# 1. إنشاء namespace
kubectl create namespace prometheus
kubectl annotate namespace prometheus linkerd.io/inject=enabled

# 2. تطبيق كل الموارد
kubectl apply -k k8s/overlays/local/

# 3. التحقق من PostgreSQL
kubectl wait --namespace prometheus --for=condition=ready pod --selector=app=postgres --timeout=180s
kubectl logs -n prometheus postgres-0 -c postgres --tail=10

# 4. التحقق من Redis
kubectl wait --namespace prometheus --for=condition=ready pod --selector=app=redis --timeout=180s
kubectl exec -it -n prometheus redis-0 -c redis -- redis-cli ping

# 5. عرض كل pods
kubectl get pods -n prometheus
```

---

## ✅ Week 2 Complete!

### المكونات الحالية:
```
k3d-prometheus-local (cluster)
├── kube-system (namespace)
│   └── coredns, metrics-server, local-path-provisioner
├── ingress-nginx (namespace)
│   └── ingress-nginx-controller (LoadBalancer: 80, 443)
├── linkerd (namespace)
│   ├── linkerd-identity
│   ├── linkerd-destination
│   └── linkerd-proxy-injector
└── prometheus (namespace)  ← NEW!
    ├── postgres-0 (2/2 Running) - with Linkerd sidecar
    ├── redis-0 (2/2 Running) - with Linkerd sidecar
    └── keycloak-xxx (scaled to 0 - needs more RAM)
```

### متطلبات RAM:

| Component | RAM Usage |
|-----------|-----------|
| k3s server | ~1.5-2GB |
| PostgreSQL | ~256MB-1GB |
| Redis | ~128-256MB |
| Linkerd | ~400MB |
| nginx-ingress | ~128MB |
| **Keycloak** | **~512MB-1GB** |
| **Total (with Keycloak)** | **~4-5GB minimum** |

> 💡 **Tip:** أوصي بتخصيص 8GB على الأقل لـ Docker Desktop لتشغيل كل المكونات بشكل مريح.

---

# Week 3: Tilt Setup for Hot-Reload Development ⚡

## ملخص Week 3

| Day | Task | Status |
|-----|------|--------|
| Day 1-3 | Configure Tilt | ✅ |
| Day 4-5 | Run and Test Tilt | ✅ |
| Day 6-7 | DevContainers (Optional) | ⏳ |

---

## ما هو Tilt؟

Tilt أداة لتطوير Kubernetes المحلي مع hot-reload. يراقب ملفاتك ويعيد بناء ونشر التطبيقات تلقائياً.

---

## الملفات المُنشأة

```
promethus/
├── Tiltfile                              # تكوين Tilt الرئيسي
└── services/
    └── Dockerfile.dev.template           # قالب Docker للتطوير
```

---

## استخدام Tilt

### بدء بيئة التطوير

```powershell
cd "c:\Java Developer\promethus"
tilt up
```

**بعدها:**
- افتح Tilt UI: http://localhost:10350
- Tilt سيدير pods البنية التحتية تلقائياً

### إيقاف Tilt

```powershell
tilt down
```

---

## Port Forwards المُعدة

| Service | Local Port | Description |
|---------|------------|-------------|
| PostgreSQL | `localhost:15432` | Database (user: prometheus) |
| Redis | `localhost:6379` | Cache |
| Keycloak | `localhost:8081` | Identity (admin/admin123) |
| Tilt UI | `localhost:10350` | Dashboard |

---

## محتوى Tiltfile

```python
# Use local k3d registry
default_registry('localhost:5111')
allow_k8s_contexts('k3d-prometheus-local')

# Apply infrastructure
k8s_yaml(kustomize('k8s/overlays/local'))

# Configure resources with port forwards
k8s_resource('postgres', port_forwards=['15432:5432'])
k8s_resource('redis', port_forwards=['6379:6379'])
k8s_resource('keycloak', port_forwards=['8081:8080'])
```

---

## ✅ Week 3 Complete!

### المكونات الحالية:
```
promethus/
├── Tiltfile                          # Tilt management
├── k8s/                              # Kubernetes manifests
├── services/                         # App services (future)
│   └── Dockerfile.dev.template       # Dev container template
└── infrastructure/                   # k3d, nginx configs
```

### الخطوات القادمة:
- إنشاء خدمات Spring Boot (account-service, transaction-service, api-gateway)
- تفعيل live_update للـ hot-reload

---

# Week 4: CI/CD Pipeline (GitHub Actions) 🚀

## ملخص Week 4

| Day | Task | Status |
|-----|------|--------|
| Day 1-3 | Create CI Pipeline | ✅ |
| Day 4-5 | Create CD Pipeline | ✅ |
| Day 6-7 | Add PR checks & Dependabot | ✅ |

---

## الملفات المُنشأة

```
.github/
├── workflows/
│   ├── ci.yml          # Build, test, security scan, push to GHCR
│   ├── cd.yml          # Deploy to VPS after CI success
│   └── pr-check.yml    # Lint, conventional commits, PR size
└── dependabot.yml      # Automated dependency updates
.yamllint.yml           # YAML linting config
```

---

## CI Pipeline (ci.yml)

| Job | Description |
|-----|-------------|
| **build** | Build & test Java 21 services |
| **security-scan** | Trivy vulnerability scanner |
| **kubescape-scan** | Kubernetes manifest security (NSA framework) |
| **push-image** | Build & push to GHCR (main branch only) |

```yaml
on:
  push:
    branches: [main, develop]
  pull_request:
    branches: [main]
```

---

## CD Pipeline (cd.yml)

يعمل تلقائياً بعد نجاح CI على main branch:
1. يستخدم kubeconfig من secrets
2. ينشر الموارد باستخدام kustomize
3. يحدث صورة Docker في deployment

```yaml
on:
  workflow_run:
    workflows: ["CI"]
    types: [completed]
    branches: [main]
```

---

## GitHub Secrets المطلوبة

| Secret | Description |
|--------|-------------|
| `KUBECONFIG` | Base64 encoded kubeconfig for VPS cluster |
| `GITHUB_TOKEN` | Auto-provided by GitHub for GHCR access |

---

## ✅ Week 4 Complete!

### Project Structure:
```
promethus/
├── .github/
│   ├── workflows/
│   │   ├── ci.yml
│   │   ├── cd.yml
│   │   └── pr-check.yml
│   └── dependabot.yml
├── .yamllint.yml
├── Tiltfile
├── k8s/
├── services/
└── infrastructure/
```

