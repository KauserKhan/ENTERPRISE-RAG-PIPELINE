#!/bin/bash
# Enterprise RAG Pipeline - Linux/Mac Quick Start

set -e

echo "============================================"
echo "  Enterprise RAG Pipeline Setup"
echo "============================================"

# Check Java
if ! command -v java &> /dev/null; then
    echo "[ERROR] Java 17+ is not installed"
    exit 1
fi
echo "[OK] Java installed: $(java -version 2>&1 | head -n1)"

# Check Node.js
if ! command -v node &> /dev/null; then
    echo "[ERROR] Node.js is not installed"
    exit 1
fi
echo "[OK] Node.js installed: $(node --version)"

# Check Maven
if ! command -v mvn &> /dev/null; then
    echo "[ERROR] Maven is not installed"
    exit 1
fi
echo "[OK] Maven installed: $(mvn --version | head -n1)"

# Create .env if not exists
if [ ! -f backend/.env ]; then
    echo "Creating .env file..."
    cp backend/.env.example backend/.env
    echo "[WARNING] Please edit backend/.env and add your API keys!"
fi

# Start Docker services
if command -v docker &> /dev/null; then
    echo "Starting PostgreSQL with pgvector..."
    docker run -d --name rag-postgres \
        -e POSTGRES_DB=rag_enterprise \
        -e POSTGRES_USER=postgres \
        -e POSTGRES_PASSWORD=postgres \
        -p 5432:5432 \
        ankane/pgvector:latest
else
    echo "[WARNING] Docker not available. Start PostgreSQL manually."
fi

echo ""
echo "============================================"
echo "  Setup Complete!"
echo "============================================"
echo ""
echo "Start backend:  cd backend && mvn spring-boot:run"
echo "Start frontend: cd frontend && npm install && npm run dev"
echo ""
echo "Or use Docker: docker-compose up"
echo ""