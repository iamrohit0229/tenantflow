#!/usr/bin/env bash
# Prints a base64 kubeconfig for the GitHub `KUBE_CONFIG` environment secret.
# Run with an admin kubeconfig whose server is the cluster's PUBLIC endpoint (e.g. in OCI Cloud Shell).
set -euo pipefail

env_name="${1:-}"
case "$env_name" in
  uat|prod) ;;
  *) echo "usage: $0 uat|prod" >&2; exit 1 ;;
esac

account="deployer-${env_name}"
secret="${account}-token"
server="$(kubectl config view --minify -o jsonpath='{.clusters[0].cluster.server}')"
ca_data="$(kubectl get secret "$secret" -n tenantflow-ci -o jsonpath='{.data.ca\.crt}')"
token="$(kubectl get secret "$secret" -n tenantflow-ci -o jsonpath='{.data.token}' | base64 --decode)"

if [[ -z "$ca_data" || -z "$token" ]]; then
  echo "Token for ${account} not populated yet; apply k8s/cluster and retry." >&2
  exit 1
fi

cat <<EOF | base64 -w0
apiVersion: v1
kind: Config
clusters:
  - name: tenantflow-oke
    cluster:
      server: ${server}
      certificate-authority-data: ${ca_data}
users:
  - name: ${account}
    user:
      token: ${token}
contexts:
  - name: ${account}
    context:
      cluster: tenantflow-oke
      user: ${account}
      namespace: tenantflow-${env_name}
current-context: ${account}
EOF
echo
