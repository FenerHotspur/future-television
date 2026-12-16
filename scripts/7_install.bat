@echo off
rem Updates ONLY HORIZON on the TV (install -r keeps its data) and opens it. Touches no other app.
chcp 65001 >nul
call "%~dp0_env.bat"
set TV=192.168.1.186:38975
cd /d "%~dp0\.."
set LOG=%cd%\test\s7_log.txt
set S="%ADB%" -s %TV%
echo === %DATE% %TIME% === > "%LOG%"
"%ADB%" connect %TV% >> "%LOG%" 2>&1
%S% install -r release\FutureTelevision-0.4.apk >> "%LOG%" 2>&1
%S% shell am start -W -n dk.sefblood.futuretelevision/.MainActivity >> "%LOG%" 2>&1
echo ok> test\S7_DONE.txt
