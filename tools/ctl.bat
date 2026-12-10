@echo off
setlocal
cd /d "%~dp0"
if not exist "build\ctl" mkdir "build\ctl"
javac -d "build\ctl" "ZtrustCtl.java"
if errorlevel 1 exit /b 1
java -cp "build\ctl" ZtrustCtl %*
endlocal
