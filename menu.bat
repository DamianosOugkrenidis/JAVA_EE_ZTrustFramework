@echo off
cd /d "%~dp0"
chcp 65001 >nul
title ZTrust Command Center

powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0menu.ps1"
