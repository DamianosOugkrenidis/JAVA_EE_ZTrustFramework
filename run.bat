@echo off
chcp 65001 >nul
title ZTrust - Run (Docker)

echo ============================================================
echo   ZTrust - Risk-Adaptive Zero Trust (Java EE)
echo   Ekkinisi mesw Docker - portable se opoiodipote ypologisti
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

echo [i] Kataskevi kai ekkinisi olou tou stack (risk + OPA + telecom)...
echo.

set "RISK_PORT="
for %%P in (8080 8081 8082 8083 8084 8085) do (
    if not defined RISK_PORT (
        netstat -an | findstr /c:":%%P " | findstr /i "LISTENING" >nul 2>nul
        if errorlevel 1 set "RISK_PORT=%%P"
    )
)
if not defined RISK_PORT set "RISK_PORT=8080"

set "OPA_PORT="
for %%P in (8181 8182 8183 8184) do (
    if not defined OPA_PORT (
        netstat -an | findstr /c:":%%P " | findstr /i "LISTENING" >nul 2>nul
        if errorlevel 1 set "OPA_PORT=%%P"
    )
)
if not defined OPA_PORT set "OPA_PORT=8181"

set "TELECOM_PORT="
for %%P in (5001 5002 5003 5004) do (
    if not defined TELECOM_PORT (
        netstat -an | findstr /c:":%%P " | findstr /i "LISTENING" >nul 2>nul
        if errorlevel 1 set "TELECOM_PORT=%%P"
    )
)
if not defined TELECOM_PORT set "TELECOM_PORT=5001"

echo [i] Thyres: RISK=%RISK_PORT%  OPA=%OPA_PORT%  TELECOM=%TELECOM_PORT%
echo.
docker compose up -d --build
if errorlevel 1 goto fail

echo.
echo [i] Anamoni na einai etoima ta services...
set /a TRIES=0
:wait
set /a TRIES+=1
ping -n 4 127.0.0.1 >nul
curl -sf http://localhost:%RISK_PORT%/healthz >nul 2>nul
if not errorlevel 1 goto ready
if %TRIES% geq 50 goto timeout
goto wait

:ready
echo.
echo ============================================================
echo   ETOIMO - ta services trexoun:
echo     Risk engine : http://localhost:%RISK_PORT%/healthz
echo     Dashboard   : http://localhost:%RISK_PORT%/dashboard
echo     OPA         : http://localhost:%OPA_PORT%/health
echo     Telecom     : http://localhost:%TELECOM_PORT%/healthz
echo ============================================================
echo.
echo [i] Ektelesi tou risk-adaptive demo (4 senaria)...
echo.
docker compose --profile demo up --abort-on-container-exit demo
echo.
echo ============================================================
echo   Termatismos:  docker compose down
echo ============================================================
echo.
pause
exit /b 0

:timeout
echo.
echo [WARN] Ta services den apantisan egkaira. Deite: docker compose logs
echo.
pause
exit /b 1

:fail
echo.
echo [ERROR] To docker compose apetyxe. Deite ta pano minimata.
echo.
pause
exit /b 1
