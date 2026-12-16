@echo off
cd /d "%~dp0"
echo Starting ShareRide test server...
python shareride_server.py 8080
pause
