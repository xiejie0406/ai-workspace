@echo off
cd /d "%~dp0"
"%~dp0node_modules\electron\dist\electron.exe" "%~dp0" 1>"%~dp0desktop.out.log" 2>"%~dp0desktop.err.log"
