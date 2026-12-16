@echo off
rem Plays the focused Plex title in HORIZON (keys only if HORIZON is in front), screenshots, then BACK. Touches no other app or setting.
chcp 65001 >nul
call "%~dp0_env.bat"
set TV=192.168.1.186:38975
cd /d "%~dp0\.."
if exist test\S6_DONE.txt del test\S6_DONE.txt
set LOG=%cd%\test\s6_log.txt
set S="%ADB%" -s %TV%
echo === %DATE% %TIME% === > "%LOG%"
"%ADB%" connect %TV% >> "%LOG%" 2>&1
%S% shell dumpsys activity activities > test\s6_act.txt
findstr /c:"ResumedActivity" test\s6_act.txt | findstr /c:"futuretelevision" >nul
if errorlevel 1 (echo HORIZON NOT IN FRONT - no keys sent >> "%LOG%" & echo ok> test\S6_DONE.txt & exit /b 3)
%S% logcat -c
%S% shell input keyevent 23
timeout /t 3 >nul
%S% exec-out screencap -p > test\s6_detail.png
%S% shell input keyevent 23
timeout /t 15 >nul
%S% exec-out screencap -p > test\s6_play.png
%S% shell dumpsys activity activities > test\s6_act.txt
findstr /c:"ResumedActivity" test\s6_act.txt >> "%LOG%"
%S% logcat -d -s FT_PLEX FT_PLAY ExoPlayerImplInternal MediaCodec AndroidRuntime >> "%LOG%" 2>&1
timeout /t 15 >nul
%S% exec-out screencap -p > test\s6_play2.png
%S% shell input keyevent 4
timeout /t 4 >nul
%S% exec-out screencap -p > test\s6_back.png
%S% shell dumpsys activity activities > test\s6_act.txt
findstr /c:"ResumedActivity" test\s6_act.txt >> "%LOG%"
echo === BITTI === >> "%LOG%"
echo ok> test\S6_DONE.txt
