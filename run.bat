@echo off
setlocal EnableExtensions
cd /d "%~dp0"
title ZTrust - Run (Docker)

set "IMAGE=ztrust-risk-java:latest"
set "TELECOM_IMAGE=ztrust-telecom-java:latest"
set "CONTAINER=ztrust-java-demo"

echo ============================================================
echo   ZTrust - Risk-Adaptive Zero Trust (Java EE)
echo   Ekkinisi mesw Docker (xoris topiko Maven/JDK/WildFly)
echo ============================================================
echo.

where docker >nul 2>nul
if errorlevel 1 (
    echo [ERROR] To Docker den einai egkatestimeno i den einai sto PATH.
    echo         Katevase to Docker Desktop: https://www.docker.com/products/docker-desktop
    echo.
    pause
    exit /b 1
)

docker info >nul 2>nul
if errorlevel 1 (
    echo [ERROR] To Docker daemon den trexei. Anoikse to Docker Desktop kai dokimase xana.
    echo.
    pause
    exit /b 1
)

set "RISK_PORT="
for %%P in (8090 8091 8092 8093 8094 8095 8096 8097) do (
    if not defined RISK_PORT (
        netstat -an | findstr /c:":%%P " | findstr /i "LISTENING" >nul 2>nul
        if errorlevel 1 set "RISK_PORT=%%P"
    )
)
if not defined RISK_PORT set "RISK_PORT=8090"
echo [i] Xrisi thyras: %RISK_PORT%
echo.

echo [i] Kataskevi image ^(risk engine^)...
docker build -t %IMAGE% .
if errorlevel 1 goto fail

echo.
echo [i] Kataskevi image ^(telecom workload^)...
docker build -t %TELECOM_IMAGE% .\telecom
if errorlevel 1 goto fail

echo.
echo [i] Katharismos tyxon palaiou container...
docker rm -f %CONTAINER% >nul 2>nul

echo [i] Ekkinisi risk engine sto http://localhost:%RISK_PORT% ...
docker run -d --name %CONTAINER% -p %RISK_PORT%:8080 -e ZTRUST_REQUIRE_MESH=false -e JAVA_OPTS="-Xms128m -Xmx512m" %IMAGE% >nul
if errorlevel 1 goto fail

echo.
echo [i] Anamoni na einai etoimo...
set /a TRIES=0
:wait
set /a TRIES+=1
ping -n 4 127.0.0.1 >nul
curl -sf http://localhost:%RISK_PORT%/healthz >nul 2>nul
if not errorlevel 1 goto ready
if %TRIES% geq 40 goto timeout
goto wait

:ready
echo.
echo ============================================================
echo   ETOIMO
echo   Risk engine : http://localhost:%RISK_PORT%/healthz
echo   Dashboard   : http://localhost:%RISK_PORT%/dashboard
echo ============================================================
echo.
echo   Pliri stack (risk + OPA + telecom): docker compose up --build
echo   Termatismos:  docker rm -f %CONTAINER%
echo.
pause
exit /b 0

:timeout
echo.
echo [WARN] To service den apantise egkaira. Deite ta logs:
echo        docker logs %CONTAINER%
echo.
pause
exit /b 1

:fail
echo.
echo [ERROR] Kapoio Docker command apetyxe. Deite ta pano minimata.
echo.
pause
exit /b 1
