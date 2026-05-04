#!/bin/bash
echo "==================================================="
echo "ROBO-PATH 2000 Setup and Run Script (Linux)"
echo "==================================================="

echo "Checking dependencies..."

if ! command -v java &> /dev/null; then
    echo "[ERROR] Java 21+ is not installed."
    echo "You can install it using your package manager, e.g.:"
    echo "sudo apt update && sudo apt install openjdk-21-jdk"
    exit 1
fi
echo "[OK] Java is installed."

if ! command -v mvn &> /dev/null; then
    echo "[ERROR] Maven is not installed."
    echo "You can install it using your package manager, e.g.:"
    echo "sudo apt install maven"
    exit 1
fi
echo "[OK] Maven is installed."

echo ""
echo "Starting backend server..."
cd ../../backend || exit
mvn spring-boot:run
