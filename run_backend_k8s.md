# Backend Deployment Manual (Kubernetes on Windows)

This guide provides step-by-step PowerShell commands to build and deploy the Prometheus backend to a local Kubernetes cluster (like Docker Desktop or Minikube).

## Prerequisites
1.  **Kubernetes Cluster**: Ensure it's running.
2.  **Context**: Ensure you use `docker-desktop`:
    ```powershell
    kubectl config use-context docker-desktop
    ```
3.  **Tools**: `kubectl` and `docker`.
4.  **Terminal**: PowerShell Admin.

---

## Part 1: Build the Application Image
Build the JAR and Docker image manually.

1.  Navigate to service directory:
    ```powershell
    cd "services/account-service"
    ```

2.  Build JAR:
    ```powershell
    ./gradlew bootJar -x test
    ```

3.  Build Docker Image:
    ```powershell
    docker build -t account-service:latest .
    ```

4.  Navigate back:
    ```powershell
    cd ../..
    ```

---

## Part 2: Deploy Everything
We will deploy the entire stack (Database, Cache, Auth, App) using the **local overlay**. This ensures all secrets and configurations are correct.

1.  **Create Namespace**:
    ```powershell
    kubectl create namespace prometheus
    ```
    *(Ignore if it already exists)*

2.  **Apply All Manifests**:
    This single command deploys Postgres, Redis, Keycloak, and Account Service with the correct secrets.
    ```powershell
    kubectl apply -k k8s/overlays/local
    ```

3.  **Verify Status**:
    ```powershell
    kubectl get pods -n prometheus -w
    ```
    *Wait until ALL pods (postgres-0, redis-0, keycloak-xxx, account-service-xxx) are `Running`.*
    *If Postgres was erroring before, delete the old pod to force a restart:*
    ```powershell
    kubectl delete pod postgres-0 -n prometheus
    ```

---

## Part 3: Access Services
Forward ports to access from Windows. Open a **new PowerShell window**:

1.  **Keycloak**:
    ```powershell
    kubectl port-forward svc/prometheus-iam -n prometheus 8081:8081
    ```
    [http://localhost:8081](http://localhost:8081)

2.  **Account Service API**:
    ```powershell
    kubectl port-forward svc/account-service -n prometheus 8080:8080
    ```
    [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health)

---

## Cleanup
To remove everything:
```powershell
kubectl delete namespace prometheus
```
