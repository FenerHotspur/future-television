@echo off
rem Installs ONLY dk.sefblood.futuretelevision as a normal app. No other app, launcher or setting is touched.
chcp 65001 >nul
call "%~dp0_env.bat"
cd /d "%~dp0\.."
if not exist test mkdir test
set LOG=%cd%\test\test_log.txt
set S="%ADB%" -s %TV%
echo === %DATE% %TIME% === > "%LOG%"
"%ADB%" connect %TV% >> "%LOG%" 2>&1
%S% get-state >nul 2>&1
if errorlevel 1 (echo TV NOT REACHABLE - TV acik mi, ayni Wi-Fi ve ADB hata ayiklama acik mi? >> "%LOG%" & echo === BITTI === >> "%LOG%" & exit /b 2)
%S% shell getprop ro.product.model >> "%LOG%"
%S% shell getprop ro.build.version.release >> "%LOG%"
%S% shell getprop ro.product.cpu.abi >> "%LOG%"
%S% shell wm size >> "%LOG%"
echo --- install >> "%LOG%"
%S% install -r %APK% >> "%LOG%" 2>&1
%S% logcat -c
echo --- cold start >> "%LOG%"
%S% shell am force-stop %PK%
%S% shell am start -W -n %PK%/.MainActivity >> "%LOG%" 2>&1
timeout /t 4 /nobreak >nul
%S% exec-out screencap -p > test\01_now.png
call :keys 22 22 22
%S% exec-out screencap -p > test\02_live.png
call :keys 4 21 21 21 21
%S% exec-out screencap -p > test\03_watch.png
call :keys 20 20
%S% exec-out screencap -p > test\04_watch_reel.png
call :keys 4 19
%S% exec-out screencap -p > test\05_discover.png
call :keys 19 22
%S% exec-out screencap -p > test\06_discover_signals.png
call :keys 4 20
%S% exec-out screencap -p > test\07_library.png
call :keys 4 19 21 21 21 21 21
%S% exec-out screencap -p > test\08_games.png
call :keys 4 19 22 22 22 22 22
%S% exec-out screencap -p > test\09_ambient.png
call :keys 4 20 21 21 21 21
%S% exec-out screencap -p > test\10_myspace.png
call :keys 4 20 22 22 22 22
%S% exec-out screencap -p > test\11_settings.png
call :keys 4 23
timeout /t 1 /nobreak >nul
%S% exec-out screencap -p > test\12_detail.png
call :keys 22 23
%S% exec-out screencap -p > test\13_detail_fav.png
call :keys 4 82
%S% exec-out screencap -p > test\14_menu.png
call :keys 4 20 22
%S% exec-out screencap -p > test\15_library_fav.png
call :keys 4
echo --- stress 60 moves >> "%LOG%"
%S% shell dumpsys gfxinfo %PK% reset >nul
for /l %%i in (1,1,6) do %S% shell "input keyevent 22 22 22 4 21 21 21 4 19 4"
timeout /t 2 /nobreak >nul
%S% shell dumpsys gfxinfo %PK% | findstr /i "Total.frames Janky.frames: 50th.percentile 90th.percentile 95th.percentile" >> "%LOG%"
%S% shell dumpsys meminfo %PK% | findstr /i /c:"TOTAL PSS" /c:"TOTAL:" >> "%LOG%"
%S% exec-out screencap -p > test\16_after_stress.png
echo --- idle (5 s test timer) >> "%LOG%"
%S% shell am force-stop %PK%
%S% shell am start -n %PK%/.MainActivity --el ft_idle_ms 5000 >nul 2>&1
timeout /t 10 /nobreak >nul
%S% exec-out screencap -p > test\17_idle.png
call :keys 23
%S% exec-out screencap -p > test\18_woke.png
echo --- live probe default >> "%LOG%"
%S% logcat -d -s FT_LIVE FT_PERF >> "%LOG%"
echo --- try grant EPG permission (probe only) >> "%LOG%"
%S% shell pm grant %PK% com.android.providers.tv.permission.READ_EPG_DATA >> "%LOG%" 2>&1
%S% logcat -c
%S% shell am force-stop %PK%
%S% shell am start -n %PK%/.MainActivity >nul 2>&1
timeout /t 4 /nobreak >nul
call :keys 22 22 22
%S% exec-out screencap -p > test\19_live_after_grant.png
%S% logcat -d -s FT_LIVE >> "%LOG%"
echo --- warm start >> "%LOG%"
%S% shell input keyevent 3
timeout /t 2 /nobreak >nul
%S% shell am start -W -n %PK%/.MainActivity >> "%LOG%" 2>&1
timeout /t 2 /nobreak >nul
echo --- back exits >> "%LOG%"
call :keys 4 4
%S% shell dumpsys activity activities | findstr /i "topResumedActivity mResumedActivity" >> "%LOG%"
echo --- crash buffer >> "%LOG%"
%S% logcat -d -b crash -t 80 >> "%LOG%"
%S% logcat -d *:E | findstr /i "futuretelevision AndroidRuntime" >> "%LOG%"
echo === BITTI === >> "%LOG%"
exit /b 0

:keys
for %%k in (%*) do (
  %S% shell input keyevent %%k
)
timeout /t 2 /nobreak >nul
exit /b 0
