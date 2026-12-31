output "cluster_id" {
  value = oci_containerengine_cluster.this.id
}

output "kubernetes_api_endpoint" {
  value = oci_containerengine_cluster.this.endpoints[0].public_endpoint
}

output "kubeconfig_command" {
  description = "Run in OCI Cloud Shell or with the OCI CLI to obtain an admin kubeconfig."
  value       = "oci ce cluster create-kubeconfig --cluster-id ${oci_containerengine_cluster.this.id} --file $HOME/.kube/config --region ${var.region} --token-version 2.0.0 --kube-endpoint PUBLIC_ENDPOINT"
}
