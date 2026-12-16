@echo off
rem HORIZON VHS STORE check (keys only if HORIZON is in front) + read-only Holte Station /state. Changes nothing.
chcp 65001 >nul
call "%~dp0_env.bat"
set TV=192.168.1.186:38975
cd /d "%~dp0\.."
set LOG=%cd%\test\s8_log.txt
set S="%ADB%" -s %TV%
echo === %DATE% %TIME% === > "%LOG%"
"%ADB%" connect %TV% >> "%LOG%" 2>&1
%S% shell pidof dk.sefblood.danishanttube >> "%LOG%" 2>&1
%S% forward tcp:18765 tcp:8765 >> "%LOG%" 2>&1
curl -s -m 5 http://127.0.0.1:18765/state >> "%LOG%" 2>&1
echo. >> "%LOG%"
%S% forward --remove tcp:18765 >> "%LOG%" 2>&1
%S% shell dumpsys activity activities > test\s8_act.txt
findstr /c:"ResumedActivity" test\s8_act.txt | findstr /c:"futuretelevision" >nul
if errorlevel 1 (echo HORIZON NOT IN FRONT - no keys sent >> "%LOG%" & echo ok> test\S8_DONE.txt & exit /b 3)
%S% shell input keyevent 4
timeout /t 2 >nul
%S% shell input keyevent 20
timeout /t 2 >nul
%S% shell input keyevent 21
timeout /t 2 >nul
%S% shell input keyevent 21
timeout /t 5 >nul
%S% exec-out screencap -p > test\s8_vhs.png
%S% shell input keyevent 20
timeout /t 3 >nul
%S% exec-out screencap -p > test\s8_vhs2.png
%S% shell input keyevent 22
timeout /t 4 >nul
%S% exec-out screencap -p > test\s8_vhs3.png
echo === BITTI === >> "%LOG%"
echo ok> test\S8_DONE.txt
