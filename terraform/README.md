# Cloud Run deployment (Terraform)

Minimal infrastructure-as-code to run the service on **Google Cloud Run** — the cheapest option for a demo (scales to zero, pay-per-use, generous free tier). The app keeps its in-memory H2 database and uses the in-memory rate limiter, so there's no database or Redis to provision.

## What it creates

| Resource | Purpose |
|---|---|
| `google_project_service` | Enables the Run, Artifact Registry, Secret Manager, and IAM APIs. |
| `google_artifact_registry_repository` | Docker repo for the app image. |
| `random_password` + `google_secret_manager_secret` (+version) | Auto-generated JWT signing key, stored in Secret Manager. |
| `google_service_account` (+ secret IAM) | Cloud Run runtime identity with read access to the secret. |
| `google_cloud_run_v2_service` | The service: scale-to-zero, max 1 instance, JWT injected from Secret Manager. |
| `google_cloud_run_v2_service_iam_member` | Public access (`allUsers` invoker) — toggle with `allow_unauthenticated`. |

## Prerequisites

- [Terraform](https://developer.hashicorp.com/terraform) ≥ 1.5, the [`gcloud`](https://cloud.google.com/sdk) CLI, and Docker.
- A GCP project with billing enabled; `gcloud auth application-default login` for Terraform credentials.

## Deploy

```bash
cd terraform
cp terraform.tfvars.example terraform.tfvars   # set project_id

terraform init
terraform validate
terraform apply        # provisions everything; runs a placeholder image first
```

Then build, push, and roll out the real image:

```bash
REPO=$(terraform output -raw artifact_registry_repo)
gcloud auth configure-docker "${REPO%%/*}"

# Build for linux/amd64 (Cloud Run is amd64 — required when building on Apple Silicon):
docker build --platform linux/amd64 -t "$REPO/customer-management:1.0" ..
docker push "$REPO/customer-management:1.0"

terraform apply -var="image=$REPO/customer-management:1.0"
```

Get the URL and smoke-test it:

```bash
URL=$(terraform output -raw service_url)
curl -s "$URL/actuator/health"
curl -s "$URL/api/auth/login" -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"admin123"}'
```

Swagger UI is at `"$URL/swagger-ui.html"`.

## CI/CD (GitHub Actions → Cloud Run)

Enable keyless deploys from GitHub Actions by setting `github_repository`:

```bash
terraform apply -var project_id=<id> -var github_repository=owner/repo
```

That creates a Workload Identity pool/provider (locked to that repo) and a deployer service
account. Then add the repo's Actions **variables** (Settings → Secrets and variables → Actions
→ Variables):

| Variable | Value |
|---|---|
| `GCP_PROJECT_ID` | your project id |
| `GCP_REGION` | e.g. `europe-west2` |
| `GCP_WORKLOAD_IDENTITY_PROVIDER` | `terraform output -raw cicd_workload_identity_provider` |
| `GCP_DEPLOYER_SA` | `terraform output -raw cicd_deployer_service_account` |

A push to `main` then builds the full-stack image, pushes it to Artifact Registry, and deploys
to Cloud Run. Terraform ignores the service's image afterward, so the two don't fight.

## Notes

- **Cost** — idle = $0 (scales to zero). A low-traffic demo stays within the Cloud Run free tier. Run `terraform destroy` when done.
- **Cold starts** — the JVM takes a few seconds on the first request after idle. Set `min_instance_count = 1` in [`main.tf`](main.tf) if you want it always warm (small cost).
- **Port** — the container listens on 8080 and Cloud Run targets 8080, so no change is needed. For extra robustness against a custom port you could set `server.port=${PORT:8080}`.
- **State** holds the generated JWT secret — use the commented-out GCS backend for anything beyond a throwaway run.
- **Validation** — authored without a live GCP project; run `terraform validate` / `plan` against your project before applying.
