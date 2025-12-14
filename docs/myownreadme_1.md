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
