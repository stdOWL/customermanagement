locals {
  apis = [
    "run.googleapis.com",
    "artifactregistry.googleapis.com",
    "secretmanager.googleapis.com",
    "iam.googleapis.com",
  ]
}

resource "google_project_service" "apis" {
  for_each           = toset(local.apis)
  service            = each.value
  disable_on_destroy = false
}

# Resolve the project ID — Artifact Registry's create API rejects the project number.
data "google_project" "this" {
  depends_on = [google_project_service.apis]
}

# --- Image registry --------------------------------------------------------
resource "google_artifact_registry_repository" "app" {
  project       = data.google_project.this.project_id
  location      = var.region
  repository_id = var.name
  description   = "Container images for ${var.name}"
  format        = "DOCKER"

  depends_on = [google_project_service.apis]
}

# --- JWT signing key (Secret Manager) --------------------------------------
resource "random_password" "jwt" {
  length  = 48
  special = false
}

resource "google_secret_manager_secret" "jwt" {
  secret_id = "${var.name}-jwt-secret"

  replication {
    auto {}
  }

  depends_on = [google_project_service.apis]
}

resource "google_secret_manager_secret_version" "jwt" {
  secret      = google_secret_manager_secret.jwt.id
  secret_data = var.jwt_secret != "" ? var.jwt_secret : random_password.jwt.result
}

# --- Runtime identity ------------------------------------------------------
resource "google_service_account" "run" {
  account_id   = "${var.name}-run"
  display_name = "Cloud Run runtime SA for ${var.name}"
}

resource "google_secret_manager_secret_iam_member" "run_secret_access" {
  secret_id = google_secret_manager_secret.jwt.secret_id
  role      = "roles/secretmanager.secretAccessor"
  member    = "serviceAccount:${google_service_account.run.email}"
}

# --- Cloud Run service -----------------------------------------------------
resource "google_cloud_run_v2_service" "app" {
  name                = var.name
  location            = var.region
  ingress             = "INGRESS_TRAFFIC_ALL"
  deletion_protection = false

  template {
    service_account = google_service_account.run.email

    # Scale to zero (no cost when idle); cap at 1 so the in-memory H2 DB and
    # in-memory rate limiter stay consistent.
    scaling {
      min_instance_count = 0
      max_instance_count = 1
    }

    containers {
      image = var.image

      ports {
        container_port = 8080
      }

      resources {
        limits = {
          cpu    = "1"
          memory = "1Gi"
        }
      }

      env {
        name  = "SPRING_PROFILES_ACTIVE"
        value = "prod"
      }
      # No managed Redis in this minimal setup — use the in-memory rate limiter.
      env {
        name  = "RATELIMIT_BACKEND"
        value = "memory"
      }
      env {
        name  = "RATELIMIT_ENABLED"
        value = "true"
      }
      # No Redis in this minimal deploy — drop the Redis health indicator so
      # /actuator/health doesn't report DOWN for a dependency we don't run.
      env {
        name  = "MANAGEMENT_HEALTH_REDIS_ENABLED"
        value = "false"
      }
      # Allow the deployed SPA's own origin. Vite module scripts are fetched in CORS mode and
      # send an Origin header even same-origin, which Spring would otherwise reject with 403.
      dynamic "env" {
        for_each = var.cors_allowed_origins != "" ? [var.cors_allowed_origins] : []
        content {
          name  = "CORS_ALLOWED_ORIGINS"
          value = env.value
        }
      }
      env {
        name = "JWT_SECRET"
        value_source {
          secret_key_ref {
            secret  = google_secret_manager_secret.jwt.secret_id
            version = "latest"
          }
        }
      }
    }
  }

  lifecycle {
    # The running image is updated by CI/CD (gcloud run deploy); don't revert it on apply.
    ignore_changes = [template[0].containers[0].image]
  }

  depends_on = [
    google_secret_manager_secret_version.jwt,
    google_secret_manager_secret_iam_member.run_secret_access,
  ]
}

# Public access (the app still requires a JWT on protected endpoints).
resource "google_cloud_run_v2_service_iam_member" "public" {
  count    = var.allow_unauthenticated ? 1 : 0
  name     = google_cloud_run_v2_service.app.name
  location = var.region
  role     = "roles/run.invoker"
  member   = "allUsers"
}
