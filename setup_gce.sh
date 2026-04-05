#!/bin/bash
# A script to set up the GCE infrastructure for the socket server.

# Load environment variables from .env file
if [ -f .env ]; then
  export $(grep -v '^#' .env | xargs)
else
  echo ".env file not found. Please create one from .env-sample."
  exit 1
fi

# Exit immediately if a command exits with a non-zero status.
set -e

# Define variables (Defaults if not set in .env)
INSTANCE_NAME="${INSTANCE_NAME:-socket-server-vm}"
ZONE="${GCP_ZONE:-asia-east1-a}"
MACHINE_TYPE="${MACHINE_TYPE:-e2-standard-2}"
IMAGE_FAMILY="ubuntu-2204-lts"
IMAGE_PROJECT="ubuntu-os-cloud"
NETWORK_TAG="${NETWORK_TAG:-socket-server}"
FIREWALL_RULE="${FIREWALL_RULE:-allow-socket-poc-ingress}"
PORTS="${PORTS:-tcp:10050-10060}"
SOURCE_RANGES="${SOURCE_RANGES:-10.0.0.0/8}" # Internal VPC traffic

# Startup script to install Java 17
STARTUP_SCRIPT='#! /bin/bash
sudo apt-get update -y
sudo apt-get install -y openjdk-17-jdk-headless
'

echo "Creating GCE instance ${INSTANCE_NAME} in ${ZONE} with tag ${NETWORK_TAG}..."
gcloud compute instances create "${INSTANCE_NAME}" \
    --zone="${ZONE}" \
    --machine-type="${MACHINE_TYPE}" \
    --image-family="${IMAGE_FAMILY}" \
    --image-project="${IMAGE_PROJECT}" \
    --tags="${NETWORK_TAG}" \
    --metadata=startup-script="${STARTUP_SCRIPT}"

echo "Instance ${INSTANCE_NAME} created successfully."

echo "Creating firewall rule ${FIREWALL_RULE} to allow ingress on ports ${PORTS}..."
gcloud compute firewall-rules create "${FIREWALL_RULE}" \
    --direction=INGRESS \
    --action=ALLOW \
    --rules="${PORTS}" \
    --source-ranges="${SOURCE_RANGES}" \
    --target-tags="${NETWORK_TAG}"

echo "Firewall rule ${FIREWALL_RULE} created successfully."

echo "GCE setup complete."
echo "-----------------------------------------------------"
echo "To get the internal IP for the next steps, run:"
echo "gcloud compute instances describe ${INSTANCE_NAME} --zone=${ZONE} --format='get(networkInterfaces[0].networkIP)'"
echo "-----------------------------------------------------"
