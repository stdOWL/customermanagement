output "service_url" {
  description = "Public URL of the Cloud Run service."
  value       = google_cloud_run_v2_service.app.uri
}

output "artifact_registry_repo" {
  description = "Docker image prefix — build and push the app image here."
  value       = "${var.region}-docker.pkg.dev/${data.google_project.this.project_id}/${google_artifact_registry_repository.app.repository_id}"
}

output "image_in_use" {
  description = "Image the service is currently running."
  value       = var.image
}

output "jwt_secret_id" {
  description = "Secret Manager secret holding the JWT signing key."
  value       = google_secret_manager_secret.jwt.secret_id
}
