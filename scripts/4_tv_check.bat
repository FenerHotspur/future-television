@echo off
rem Installs ONLY dk.sefblood.futuretelevision (HORIZON) on the TV and takes screenshots. Touches no other app, data or setting.
chcp 65001 >nul
call "%~dp0_env.bat"
set TV=192.168.1.186:38975
cd /d "%~dp0\.."
if not exist test mkdir test
if exist test\TV_DONE.txt del test\TV_DONE.txt
set LOG=%cd%\test\tv_log.txt
set S="%ADB%" -s %TV%
echo === %DATE% %TIME% === > "%LOG%"
"%ADB%" connect %TV% >> "%LOG%" 2>&1
%S% get-state >> "%LOG%" 2>&1
if errorlevel 1 (echo TV NOT REACHABLE >> "%LOG%" & echo NOTV> test\TV_DONE.txt & exit /b 2)
%S% shell getprop ro.product.model >> "%LOG%"
%S% shell getprop ro.build.version.release >> "%LOG%"
echo --- install >> "%LOG%"
%S% install -r release\FutureTelevision-0.4.apk >> "%LOG%" 2>&1
%S% shell pm list packages dk.sefblood >> "%LOG%"
%S% logcat -c
%S% shell am force-stop dk.sefblood.futuretelevision
%S% shell am start -W -n dk.sefblood.futuretelevision/.MainActivity >> "%LOG%" 2>&1
timeout /t 8 /nobreak >nul
%S% exec-out screencap -p > test\tv_01_now.png
%S% shell input keyevent 21
timeout /t 2 /nobreak >nul
%S% shell input keyevent 21
timeout /t 3 /nobreak >nul
%S% exec-out screencap -p > test\tv_02_plex.png
%S% shell input keyevent 21
timeout /t 3 /nobreak >nul
%S% exec-out screencap -p > test\tv_03_plex_link.png
%S% shell input keyevent 23
timeout /t 6 /nobreak >nul
%S% exec-out screencap -p > test\tv_04_plex_code.png
%S% shell input keyevent 4
timeout /t 2 /nobreak >nul
%S% shell input keyevent 20
timeout /t 2 /nobreak >nul
%S% shell input keyevent 21
timeout /t 3 /nobreak >nul
%S% exec-out screencap -p > test\tv_05_holte.png
%S% shell input keyevent 21
timeout /t 3 /nobreak >nul
%S% exec-out screencap -p > test\tv_06_vhs.png
%S% shell input keyevent 4
timeout /t 2 /nobreak >nul
%S% shell input keyevent 22
timeout /t 2 /nobreak >nul
%S% shell input keyevent 22
timeout /t 2 /nobreak >nul
%S% shell input keyevent 22
timeout /t 2 /nobreak >nul
%S% shell input keyevent 22
timeout /t 3 /nobreak >nul
%S% exec-out screencap -p > test\tv_07_settings_or_live.png
%S% shell input keyevent 4
echo --- plex.tv pin from PC >> "%LOG%"
curl.exe -s -m 10 -X POST -H "Accept: application/json" -H "X-Plex-Product: Future Television" -H "X-Plex-Client-Identifier: horizon-diag" "https://plex.tv/api/v2/pins?strong=false" >> "%LOG%" 2>&1
echo. >> "%LOG%"
echo --- local plex server on PC >> "%LOG%"
curl.exe -s -m 5 http://127.0.0.1:32400/identity >> "%LOG%" 2>&1
echo. >> "%LOG%"
echo --- engine/log >> "%LOG%"
%S% logcat -d -s FT_ENGINE FT_LIVE FT_PERF FT_LAUNCH FT_PLEX AndroidRuntime >> "%LOG%"
echo --- crash >> "%LOG%"
%S% logcat -d -b crash -t 60 >> "%LOG%"
%S% shell pidof dk.sefblood.futuretelevision >> "%LOG%"
%S% shell dumpsys meminfo dk.sefblood.futuretelevision | findstr /i /c:"TOTAL PSS" /c:"TOTAL:" >> "%LOG%"
echo === BITTI === >> "%LOG%"
echo OK> test\TV_DONE.txt
