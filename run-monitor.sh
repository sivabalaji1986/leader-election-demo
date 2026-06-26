#!/usr/bin/env bash
# Starts the live Redis monitor UI on http://127.0.0.1:8090
set -e
cd "$(dirname "$0")"
mvn -q -pl monitor spring-boot:run
