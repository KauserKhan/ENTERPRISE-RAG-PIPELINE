@echo off
REM Enterprise RAG Pipeline - Quick Start Script for Windows

echo ============================================
echo   Enterprise RAG Pipeline Setup
echo ============================================

REM Check if Java is installed
java -version >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Java 17+ is not installed. Please install from https://adoptium.net/
    exit /b 1
)

echo [OK] Java is installed

REM Check if Node.js is installed
node --version >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Node.js is not installed. Please install from https://nodejs.org/
    exit /b 1
)

echo [OK] Node.js is installed

REM Check if Maven is installed
mvn --version >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Maven is not installed. Please install Maven.
    exit /b 1
)

echo [OK] Maven is installed

REM Check if .env file exists
if not exist backend\.env (
    echo Creating .env file from example...
    copy backend\.env.example backend\.env
    echo [WARNING] Please edit backend\.env and add your API keys!
)

REM Start PostgreSQL with Docker (if Docker is available)
docker --version >nul 2>&1
if %ERRORLEVEL% EQU 0 (
    echo Starting PostgreSQL with pgvector...
    docker run -d --name rag-postgres -e POSTGRES_DB=rag_enterprise -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD=postgres -p 5432:5432 ankane/pgvector:latest
) else (
    echo [WARNING] Docker not available. Please start PostgreSQL manually.
    echo Ensure pgvector extension is enabled.
)

echo.
echo ============================================
echo   Setup Complete!
echo ============================================
echo.
echo To start the backend:
echo   cd backend
echo   mvn spring-boot:run
echo.
echo To start the frontend:
echo   cd frontend
echo   npm install
echo   npm run dev
echo.
echo Or use Docker:
echo   docker-compose up
echo.
pause