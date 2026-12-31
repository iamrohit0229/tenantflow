terraform {
  required_version = ">= 1.5.0"

  required_providers {
    oci = {
      source  = "oracle/oci"
      version = "~> 6.0"
    }
  }
}

# Credentials come from ~/.oci/config, so no keys live in this repository.
provider "oci" {
  region              = var.region
  config_file_profile = var.config_file_profile
}
