terraform {
  required_version = ">= 1.5"

  required_providers {
    google = {
      source  = "hashicorp/google"
      version = "~> 6.0"
    }
    random = {
      source  = "hashicorp/random"
      version = "~> 3.6"
    }
  }

  # For real use, keep state in a GCS bucket (state holds the generated JWT secret):
  # backend "gcs" {
  #   bucket = "REPLACE_ME-tfstate"
  #   prefix = "customer-management-cloudrun"
  # }
}

provider "google" {
  project = var.project_id
  region  = var.region
}
