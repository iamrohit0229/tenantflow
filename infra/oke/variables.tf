variable "tenancy_ocid" {
  description = "Tenancy OCID, used to look up availability domains."
  type        = string
}

variable "compartment_ocid" {
  description = "Compartment that will own the network, cluster, and node pool."
  type        = string
}

variable "region" {
  description = "OCI home region; Always Free Ampere capacity is only available there."
  type        = string
}

variable "config_file_profile" {
  description = "Profile name in ~/.oci/config."
  type        = string
  default     = "DEFAULT"
}

variable "cluster_name" {
  type    = string
  default = "tenantflow"
}

variable "kubernetes_version" {
  description = "OKE Kubernetes version, for example v1.31.1 (list with: oci ce cluster-options get --cluster-option-id all)."
  type        = string
}

variable "vcn_cidr" {
  type    = string
  default = "10.0.0.0/16"
}

variable "api_allowed_cidrs" {
  description = "CIDRs allowed to reach the Kubernetes API on 6443; GitHub-hosted runners need broad access."
  type        = list(string)
  default     = ["0.0.0.0/0"]
}

variable "node_count" {
  type    = number
  default = 2
}

variable "node_ocpus" {
  type    = number
  default = 2
}

variable "node_memory_gbs" {
  type    = number
  default = 12
}

variable "node_boot_volume_gbs" {
  description = "Boot volume per node; local-path PersistentVolumes are stored here."
  type        = number
  default     = 100
}
