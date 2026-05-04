@echo off
echo ===================================================
echo ROBO-PATH 2000 Setup and Run Script (Windows)
echo ===================================================

echo Checking dependencies...
java -version >nul 2>&1
if %errorlevel% neq 0 (
    echo [ERROR] Java 21+ is not installed or not in PATH.
    echo Download it from: https://adoptium.net/
    pause
    exit /b 1
)
echo [OK] Java is installed.

mvn -version >nul 2>&1
if %errorlevel% neq 0 (
    echo [ERROR] Maven is not installed or not in PATH.
    echo Download it from: https://maven.apache.org/download.cgi
    pause
    exit /b 1
)
echo [OK] Maven is installed.

echo.
echo Starting backend server...
cd ..\..\backend
call mvn spring-boot:run
pause
