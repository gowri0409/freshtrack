@echo off
title FreshTrack
cd /d "%~dp0"

echo Starting FreshTrack...
echo.

rem Start Docker Desktop if it is not running yet
docker info >nul 2>&1
if not errorlevel 1 goto dockerready
echo Starting Docker Desktop, please wait...
if exist "%LOCALAPPDATA%\Programs\DockerDesktop\Docker Desktop.exe" start "" "%LOCALAPPDATA%\Programs\DockerDesktop\Docker Desktop.exe"
if exist "%ProgramFiles%\Docker\Docker\Docker Desktop.exe" start "" "%ProgramFiles%\Docker\Docker\Docker Desktop.exe"
:waitdocker
timeout /t 5 /nobreak >nul
docker info >nul 2>&1
if errorlevel 1 goto waitdocker
:dockerready

if not exist ".env" copy ".env.example" ".env" >nul

docker compose up -d --build
if errorlevel 1 (
    echo.
    echo Something went wrong. See the messages above.
    pause
    exit /b 1
)

echo.
echo Waiting for the app to be ready...
:waitapp
timeout /t 3 /nobreak >nul
curl -s http://localhost:8080/actuator/health | find "UP" >nul
if errorlevel 1 goto waitapp

start "" http://localhost:3000
echo.
echo FreshTrack is running at http://localhost:3000
echo To stop it, double-click "Stop FreshTrack.bat".
timeout /t 8 >nul
