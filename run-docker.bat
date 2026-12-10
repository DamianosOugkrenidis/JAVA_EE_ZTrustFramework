@echo off
setlocal
cd /d "%~dp0"

if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" goto :havejava
for /f "tokens=1,* delims==" %%a in ('java -XshowSettings:properties -version 2^>^&1 ^| findstr /i "java.home"') do set "JH=%%b"
if defined JH for /f "tokens=* delims= " %%h in ("%JH%") do set "JAVA_HOME=%%h"
:havejava
if not defined JAVA_HOME (
  echo [ERROR] JAVA_HOME not found. Install JDK 17+ and retry.
  exit /b 1
)
if not exist "%JAVA_HOME%\bin\java.exe" (
  echo [ERROR] Invalid JAVA_HOME=%JAVA_HOME% ^(missing bin\java.exe^).
  exit /b 1
)

set "MVN=mvn"
where mvn >nul 2>nul
if errorlevel 1 set "MVN=%TEMP%\apache-maven-3.9.9\bin\mvn.cmd"

echo Building WAR...
call "%MVN%" -B -q -DskipTests package
if errorlevel 1 exit /b 1

docker rm -f ztrust-java-demo >nul 2>&1
echo Starting WildFly + WAR on http://localhost:8090 ...
docker run -d --name ztrust-java-demo -p 8090:8080 ^
  -v "%CD%\target\ztrust-risk.war:/opt/jboss/wildfly/standalone/deployments/ROOT.war" ^
  quay.io/wildfly/wildfly:31.0.0.Final-jdk17 >nul
if errorlevel 1 exit /b 1

echo Waiting for deployment...
:wait
timeout /t 3 >nul
curl -sf http://localhost:8090/healthz >nul 2>&1
if errorlevel 1 goto wait

echo.
echo READY: http://localhost:8090/dashboard
echo Stop with: docker rm -f ztrust-java-demo
endlocal
