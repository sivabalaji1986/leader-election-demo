#!/usr/bin/env bash
# Starts one App-A instance.
#   ./run-app-a.sh <port> <instance-id>
#   ./run-app-a.sh 8081 app-a-1
set -e
cd "$(dirname "$0")"
PORT="${1:-8081}"
ID="${2:-app-a-$PORT}"
echo "Starting App-A  port=$PORT  instanceId=$ID"
SERVER_PORT="$PORT" APP_INSTANCE_ID="$ID" mvn -q -pl app-a spring-boot:run
