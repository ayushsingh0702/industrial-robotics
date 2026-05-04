#!/bin/bash

# Kill any existing process on port 8000
echo "Stopping any existing processes on port 8000..."
fuser -k 8000/tcp || true

# Build and Run the Spring Boot Backend
echo "Starting ROBO-PATH 2000 System..."
cd backend
mvn spring-boot:run
