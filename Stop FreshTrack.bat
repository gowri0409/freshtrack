@echo off
title FreshTrack
cd /d "%~dp0"
echo Stopping FreshTrack (your data is kept)...
docker compose down
echo.
echo FreshTrack stopped.
timeout /t 5 >nul
