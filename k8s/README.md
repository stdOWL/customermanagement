# Kubernetes deployment

Manifests for the customer-management service plus its Redis (rate-limit backend).

## Build & load the image

The Deployment uses `customermanagement:latest` with `imagePullPolicy: IfNotPresent`,
so build it and make it available to your cluster:

```bash
docker build -t customermanagement:latest .

# kind:
kind load docker-image customermanagement:latest
# minikube:
minikube image load customermanagement:latest
# remote cluster: push to a registry and update image: in k8s/app.yaml
```

## Apply

```bash
kubectl apply -f k8s/namespace.yaml
# Pick the environment — applies a ConfigMap named app-config (dev|qa|sandbox|prod):
kubectl apply -f k8s/configmap-qa.yaml
# k8s/secret.yaml is only a fail-fast template — create a real secret instead:
kubectl -n customer-management create secret generic app-secret \
  --from-literal=JWT_SECRET="$(openssl rand -base64 48)"
kubectl apply -f k8s/redis.yaml
kubectl apply -f k8s/app.yaml
kubectl -n customer-management rollout status deploy/customer-management
```

## Try it

```bash
kubectl -n customer-management port-forward svc/customer-management 8080:80
curl -s localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"admin123"}'
```

## Environments

The image is the same across environments; the env is chosen by `SPRING_PROFILES_ACTIVE`
(set in the per-env `configmap-<env>.yaml`). `local` (the default profile, used on a dev
machine) uses the in-memory rate limiter; `dev`/`qa`/`sandbox`/`prod` use Redis. Apply the
ConfigMap for the target env (they're all named `app-config`, so the Deployment is
env-agnostic), then the Deployment picks it up via `envFrom`.

## Notes

- **Secret:** `k8s/secret.yaml` is a fail-fast template — its placeholder is `< 32` bytes so
  the app refuses to start. Provide a real one via `kubectl create secret` (above), Sealed
  Secrets, or External Secrets; never commit a usable value.
- **Health:** probes hit Actuator `/actuator/health/liveness` and `/readiness` (permitted
  without auth); the readiness group includes Redis in the `prod` profile.
- **Replicas = 1:** data is in-memory H2 (per-pod), so scaling beyond one replica needs a
  shared database. The Redis-backed rate limiter is already cluster-safe. To scale out:
  add `r2dbc-postgresql`, point `spring.r2dbc.url` at Postgres in the `prod` profile, port
  the schema/trigger to Postgres (the H2 audit trigger is H2-specific), then raise replicas.
