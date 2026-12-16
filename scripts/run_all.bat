@echo off
rem Future Television: build + unit tests + install + TV test. Writes test\DONE.txt at the end.
chcp 65001 >nul
cd /d "%~dp0\.."
if not exist test mkdir test
if exist test\DONE.txt del test\DONE.txt
where git >nul 2>&1 && if not exist .git (git init -q && git add -A && git -c user.name="SefBlood" -c user.email="futuretv@localhost" commit -q -m "Future Television 0.1: HORIZON prototype")
call "%~dp01_build.bat"
if errorlevel 1 (echo BUILD FAILED> test\DONE.txt & exit /b 1)
call "%~dp02_test_tv.bat"
if errorlevel 1 (echo TV NOT REACHABLE> test\DONE.txt & exit /b 2)
echo OK> test\DONE.txt
