#!/usr/bin/env bash
# Starts the mock App-B on ws://127.0.0.1:9000/app-b (accepts ONE connection).
set -e
cd "$(dirname "$0")"
mvn -q -pl mock-app-b spring-boot:run
