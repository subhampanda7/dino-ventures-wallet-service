#!/bin/bash

echo "Starting Wallet Service..."

if command -v docker-compose &> /dev/null; then
    docker-compose up --build -d
elif command -v docker &> /dev/null; then
    docker compose up --build -d
else
    echo "Docker not found. Please install Docker and Docker Compose."
    exit 1
fi

echo "Waiting for services to start..."
sleep 10

echo "Checking service health..."
curl -s http://localhost:8080/api/v1/wallet/balance/USR-001 | head -c 200

echo ""
echo "Wallet Service is running at http://localhost:8080"
echo ""
echo "Available endpoints:"
echo "  POST /api/v1/wallet/topup   - Top up wallet"
echo "  POST /api/v1/wallet/bonus   - Issue bonus"
echo "  POST /api/v1/wallet/spend   - Spend credits"
echo "  GET  /api/v1/wallet/balance/{accountNumber} - Get balance"
echo "  GET  /api/v1/wallet/ledger/{accountNumber}  - Get ledger"
