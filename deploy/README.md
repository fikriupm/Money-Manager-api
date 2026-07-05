# Deployment

Money Manager runs as four services: **MySQL** (data), **Redis Stack** (RAG vector
store), the **Spring Boot backend**, and the **React/nginx frontend**. The frontend
serves the SPA and reverse-proxies `/api` to the backend, so the whole stack is
reached through a single origin — no CORS, and the same images run everywhere.

```
browser ──▶ frontend (nginx :80) ──/api──▶ backend (:8080) ──▶ MySQL :3306
                  └ static SPA                              └▶ Redis :6379
```

## Local: Docker Compose

```bash
cd deploy
cp .env.example .env        # fill in GEMINI_API_KEY, JWT_SECRET, DB password, Brevo (optional)
docker compose up --build
```

- App:           http://localhost:5173
- API (direct):  http://localhost:8080/api/v1.0
- RedisInsight:  http://localhost:8001

The frontend talks to the backend over the compose network via `BACKEND_URL`;
nothing about the API URL is baked into the frontend image.

## Kubernetes (Kustomize)

Manifests live in [k8s/](k8s/). They assume locally-built images and an
nginx ingress controller.

```bash
# 1. Build the images so the cluster can find them (tag matches kustomization.yaml)
docker build -t moneymanager-backend:latest  .
docker build -t moneymanager-frontend:latest ../../moneymanagerwebapp

#    kind:     kind load docker-image moneymanager-backend:latest moneymanager-frontend:latest
#    minikube: minikube image load moneymanager-backend:latest moneymanager-frontend:latest
#    (Docker Desktop's built-in k8s sees local images directly)

# 2. Provide secrets
cd k8s
cp secret.env.example secret.env   # fill in real values (git-ignored)

# 3. Apply everything
kubectl apply -k .

# 4. Reach the app
#    Add to your hosts file:  127.0.0.1  moneymanager.local
#    then open http://moneymanager.local
```

Check rollout:

```bash
kubectl -n moneymanager get pods,svc,ingress
kubectl -n moneymanager rollout status deploy/moneymanager-backend
```

### What's in here

| File | Purpose |
|------|---------|
| `namespace.yaml`     | `moneymanager` namespace |
| `mysql.yaml`         | MySQL Deployment + PVC + Service (Recreate strategy on a RWO volume) |
| `redis.yaml`         | Redis Stack (RediSearch) Deployment + PVC + Service |
| `backend.yaml`       | Backend Deployment + Service; init-container waits for DB/Redis; startup/liveness/readiness probes on Actuator |
| `frontend.yaml`      | Frontend Deployment (2 replicas) + Service; probes on `/healthz` |
| `ingress.yaml`       | Routes `moneymanager.local` to the frontend |
| `kustomization.yaml` | Wires it together; generates `app-config` (ConfigMap) and `app-secrets` (Secret from `secret.env`) |

### Health probes

The backend exposes Spring Boot Actuator health groups under the context path:

- Liveness:  `GET /api/v1.0/actuator/health/liveness`  (process is up)
- Readiness: `GET /api/v1.0/actuator/health/readiness` (DB + Redis reachable)

Kubernetes uses readiness to gate traffic and liveness to restart wedged pods;
`server.shutdown=graceful` lets in-flight requests drain on rollout.

### Production notes

- Push images to a registry and update the `images:` tags in `kustomization.yaml`
  (or add an overlay) instead of relying on local builds.
- Replace the generated `app-secrets` with a managed secret (External Secrets,
  Sealed Secrets, or a cloud secret manager) — `secret.env` is only for local clusters.
- For real load, run managed MySQL/Redis instead of the in-cluster single-replica
  Deployments here, and front the ingress with TLS.
