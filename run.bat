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
if not exist "%MVN%" if /i not "%MVN%"=="mvn" (
  echo [ERROR] Maven not found. Install Maven or place it at %TEMP%\apache-maven-3.9.9
  exit /b 1
)

echo ==================================================
echo   Java EE (Jakarta) build + tests
echo   JAVA_HOME=%JAVA_HOME%
echo ==================================================
call "%MVN%" -B test
if errorlevel 1 exit /b 1

call "%MVN%" -B -DskipTests package
if errorlevel 1 exit /b 1

echo.
echo WAR built: %CD%\target\ztrust-risk.war
endlocal
