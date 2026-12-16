@echo off
rem Opens HORIZON on the TV, sends keys ONLY if HORIZON is in front, screenshots PLEX. Touches no other app or setting.
chcp 65001 >nul
call "%~dp0_env.bat"
set TV=192.168.1.186:38975
cd /d "%~dp0\.."
if exist test\S5_DONE.txt del test\S5_DONE.txt
set LOG=%cd%\test\s5_log.txt
set S="%ADB%" -s %TV%
echo === %DATE% %TIME% === > "%LOG%"
"%ADB%" connect %TV% >> "%LOG%" 2>&1
%S% logcat -d -s FT_PLEX FT_ENGINE AndroidRuntime >> "%LOG%" 2>&1
%S% shell am start -W -n dk.sefblood.futuretelevision/.MainActivity >> "%LOG%" 2>&1
timeout /t 5 >nul
%S% shell dumpsys activity activities > test\s5_act.txt
findstr /c:"ResumedActivity" test\s5_act.txt >> "%LOG%"
findstr /c:"ResumedActivity" test\s5_act.txt | findstr /c:"futuretelevision" >nul
if errorlevel 1 (echo HORIZON NOT IN FRONT - no keys sent >> "%LOG%" & echo ok> test\S5_DONE.txt & exit /b 3)
%S% exec-out screencap -p > test\s5_now.png
%S% shell input keyevent 21
timeout /t 2 >nul
%S% shell input keyevent 21
timeout /t 6 >nul
%S% exec-out screencap -p > test\s5_plex.png
%S% shell input keyevent 20
timeout /t 4 >nul
%S% exec-out screencap -p > test\s5_plex_titles.png
%S% logcat -d -s FT_PLEX FT_ENGINE AndroidRuntime >> "%LOG%" 2>&1
echo === BITTI === >> "%LOG%"
echo ok> test\S5_DONE.txt
