@echo off
setlocal enabledelayedexpansion

echo ====================================================================
echo   Mio Wealth - Build UI, Embed Assets, and Start Spring Boot Server
echo ====================================================================
echo.

set "ROOT_DIR=%~dp0"
cd /d "%ROOT_DIR%"

:: 1. Verify Node.js and npm
where npm >nul 2>nul
if %ERRORLEVEL% neq 0 goto :err_node

:: 2. Build Angular UI and embed it in Spring Boot static resources
echo [1/2] Building the Angular UI and embedding it in the server...
cd /d "%ROOT_DIR%imui"
if not exist "node_modules" call npm ci
call npm run build:static
if %ERRORLEVEL% neq 0 goto :err_ng

:: 3. Start Spring Boot Server
echo.
echo [2/2] Starting Spring Boot Server on http://localhost:8080...
echo [TIP] Ensure PostgreSQL is running on port 5432 - e.g. via 'docker compose up -d postgres'
echo.

cd /d "%ROOT_DIR%server"
:: Local development defaults (DB login, dev-only JWT secret) live in application-local.yml
set "SPRING_PROFILES_ACTIVE=local"
if exist "mvnw.cmd" (
    call mvnw.cmd clean spring-boot:run
) else (
    call mvn clean spring-boot:run
)

if %ERRORLEVEL% neq 0 goto :err_server

exit /b 0

:err_node
echo [ERROR] Node.js or npm is not installed or not in your system PATH.
echo Please install Node.js v20+ from https://nodejs.org/
pause
exit /b 1

:err_ng
echo [ERROR] Angular build failed. Please review the errors above.
pause
exit /b 1

:err_server
echo [ERROR] Spring Boot server stopped or encountered an error.
pause
exit /b 1
