locals {
  kubernetes_version_number = trimprefix(var.kubernetes_version, "v")

  # Oracle Linux aarch64 OKE images built for the selected Kubernetes version (GPU images excluded).
  node_images = [
    for source in data.oci_containerengine_node_pool_option.all.sources : source
    if alltrue([
      length(regexall("aarch64", source.source_name)) > 0,
      length(regexall("OKE-${local.kubernetes_version_number}-", source.source_name)) > 0,
      length(regexall("GPU", source.source_name)) == 0,
    ])
  ]
}

data "oci_identity_availability_domains" "all" {
  compartment_id = var.tenancy_ocid
}

data "oci_containerengine_node_pool_option" "all" {
  node_pool_option_id = "all"
  compartment_id      = var.compartment_ocid
}

resource "oci_containerengine_cluster" "this" {
  compartment_id     = var.compartment_ocid
  kubernetes_version = var.kubernetes_version
  name               = var.cluster_name
  vcn_id             = oci_core_vcn.this.id
  type               = "BASIC_CLUSTER"

  cluster_pod_network_options {
    cni_type = "FLANNEL_OVERLAY"
  }

  endpoint_config {
    is_public_ip_enabled = true
    subnet_id            = oci_core_subnet.api.id
  }

  options {
    service_lb_subnet_ids = [oci_core_subnet.lb.id]

    kubernetes_network_config {
      pods_cidr     = "10.244.0.0/16"
      services_cidr = "10.96.0.0/16"
    }
  }
}

resource "oci_containerengine_node_pool" "this" {
  cluster_id         = oci_containerengine_cluster.this.id
  compartment_id     = var.compartment_ocid
  kubernetes_version = var.kubernetes_version
  name               = "${var.cluster_name}-arm"
  node_shape         = "VM.Standard.A1.Flex"

  node_shape_config {
    ocpus         = var.node_ocpus
    memory_in_gbs = var.node_memory_gbs
  }

  node_source_details {
    source_type             = "IMAGE"
    image_id                = try(local.node_images[0].image_id, "")
    boot_volume_size_in_gbs = var.node_boot_volume_gbs
  }

  node_config_details {
    size = var.node_count

    # Spread across every AD so OCI can place nodes wherever Ampere capacity is available.
    dynamic "placement_configs" {
      for_each = data.oci_identity_availability_domains.all.availability_domains
      content {
        availability_domain = placement_configs.value.name
        subnet_id           = oci_core_subnet.workers.id
      }
    }
  }

  lifecycle {
    precondition {
      condition     = length(local.node_images) > 0
      error_message = "No aarch64 OKE node image found for ${var.kubernetes_version}; choose a supported version."
    }
  }
}
