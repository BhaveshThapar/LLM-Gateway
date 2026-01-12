#!/bin/bash

# LLM Gateway Startup Script
# Loads .env and starts the application

cd "$(dirname "$0")/backend"

# Load environment variables from .env
if [ -f "../.env" ]; then
    export $(cat ../.env | grep -v '^#' | xargs)
fi

# Start Spring Boot
JAVA_HOME=$(/usr/libexec/java_home -v 20) mvn spring-boot:run
