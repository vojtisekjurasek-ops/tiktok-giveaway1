@echo off
cd /d "%~dp0tiktok"
if not exist node_modules call npm install
node bridge.mjs
pause
