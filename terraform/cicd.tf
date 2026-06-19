# CI/CD identity: lets GitHub Actions authenticate to GCP keylessly (Workload Identity
# Federation) as a deployer service account that can push images and deploy Cloud Run.
# Disabled until you set `github_repository` (so a plain demo apply stays minimal).

variable "github_repository" {
  description = "GitHub repo allowed to deploy, as \"owner/repo\". Leave empty to skip creating the CI/CD identity."
  type        = string
  default     = ""
}

locals {
  cicd_enabled = var.github_repository != ""
}

resource "google_project_service" "cicd_apis" {
  for_each           = local.cicd_enabled ? toset(["sts.googleapis.com", "iamcredentials.googleapis.com"]) : toset([])
  service            = each.value
  disable_on_destroy = false
}

# --- Workload Identity Federation pool + GitHub OIDC provider ---
resource "google_iam_workload_identity_pool" "github" {
  count                     = local.cicd_enabled ? 1 : 0
  workload_identity_pool_id = "${var.name}-github"
  display_name              = "GitHub Actions"
  depends_on                = [google_project_service.cicd_apis]
}

resource "google_iam_workload_identity_pool_provider" "github" {
  count                              = local.cicd_enabled ? 1 : 0
  workload_identity_pool_id          = google_iam_workload_identity_pool.github[0].workload_identity_pool_id
  workload_identity_pool_provider_id = "github-oidc"
  display_name                       = "GitHub OIDC"

  attribute_mapping = {
    "google.subject"       = "assertion.sub"
    "attribute.repository" = "assertion.repository"
  }
  # Only tokens issued to the configured repo are accepted.
  attribute_condition = "assertion.repository == \"${var.github_repository}\""

  oidc {
    issuer_uri = "https://token.actions.githubusercontent.com"
  }
}

# --- Deployer service account used by the workflow ---
resource "google_service_account" "deployer" {
  count        = local.cicd_enabled ? 1 : 0
  account_id   = "${var.name}-ci"
  display_name = "GitHub Actions deployer for ${var.name}"
}

# Let the GitHub repo impersonate the deployer SA via WIF.
resource "google_service_account_iam_member" "deployer_wif" {
  count              = local.cicd_enabled ? 1 : 0
  service_account_id = google_service_account.deployer[0].name
  role               = "roles/iam.workloadIdentityUser"
  member             = "principalSet://iam.googleapis.com/${google_iam_workload_identity_pool.github[0].name}/attribute.repository/${var.github_repository}"
}

# Push images, deploy Cloud Run, and act as the runtime SA when deploying.
resource "google_project_iam_member" "deployer_run" {
  count   = local.cicd_enabled ? 1 : 0
  project = data.google_project.this.project_id
  role    = "roles/run.admin"
  member  = "serviceAccount:${google_service_account.deployer[0].email}"
}

resource "google_project_iam_member" "deployer_ar" {
  count   = local.cicd_enabled ? 1 : 0
  project = data.google_project.this.project_id
  role    = "roles/artifactregistry.writer"
  member  = "serviceAccount:${google_service_account.deployer[0].email}"
}

resource "google_service_account_iam_member" "deployer_actas_runtime" {
  count              = local.cicd_enabled ? 1 : 0
  service_account_id = google_service_account.run.name
  role               = "roles/iam.serviceAccountUser"
  member             = "serviceAccount:${google_service_account.deployer[0].email}"
}

# --- Values to set as GitHub repo variables ---
output "cicd_workload_identity_provider" {
  description = "GitHub repo variable GCP_WORKLOAD_IDENTITY_PROVIDER."
  value       = local.cicd_enabled ? google_iam_workload_identity_pool_provider.github[0].name : null
}

output "cicd_deployer_service_account" {
  description = "GitHub repo variable GCP_DEPLOYER_SA."
  value       = local.cicd_enabled ? google_service_account.deployer[0].email : null
}
