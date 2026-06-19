variable "project_id" {
  description = "GCP project ID to deploy into."
  type        = string
}

variable "region" {
  description = "GCP region (default: London)."
  type        = string
  default     = "europe-west2"
}

variable "name" {
  description = "Base name for the service and its resources."
  type        = string
  default     = "customer-management"
}

variable "image" {
  description = "Container image for Cloud Run. Defaults to a public placeholder so the first apply succeeds; redeploy with your image after pushing it to Artifact Registry."
  type        = string
  default     = "us-docker.pkg.dev/cloudrun/container/hello"
}

variable "jwt_secret" {
  description = "HS256 signing key (>= 32 bytes). Leave empty to auto-generate one."
  type        = string
  default     = ""
  sensitive   = true
}

variable "allow_unauthenticated" {
  description = "Make the Cloud Run service publicly invokable (the app still enforces JWT auth)."
  type        = bool
  default     = true
}

variable "cors_allowed_origins" {
  description = "Comma-separated origins for the API's CORS allow-list. Set this to the service's own URL so the bundled SPA's module scripts (fetched in CORS mode, so they send an Origin header even same-origin) aren't rejected with 403."
  type        = string
  default     = ""
}
