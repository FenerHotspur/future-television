@echo off
rem Builds the APK and renders the HORIZON screens to previews\ (Paparazzi, JVM). No TV, no ADB.
chcp 65001 >nul
call "%~dp0_env.bat"
cd /d "%~dp0\.."
if not exist test mkdir test
if exist test\PREVIEW_DONE.txt del test\PREVIEW_DONE.txt
set LOG=%cd%\test\preview_log.txt
echo === %DATE% %TIME% === > "%LOG%"
set CSDK=34
set BT=
for /f "delims=" %%d in ('dir /b /ad "%SDK%\build-tools" 2^>nul') do set "BT=%%d"
set "SDKP=%SDK:\=/%"
echo sdk.dir=%SDKP%> local.properties
call gradlew.bat --no-daemon recordPaparazziDebug assembleRelease -Pcsdk=%CSDK% -Pbtools=%BT% >> "%LOG%" 2>&1
if errorlevel 1 (echo BUILD FAILED >> "%LOG%" & echo FAILED> test\PREVIEW_DONE.txt & exit /b 1)
if not exist release mkdir release
copy /y app\build\outputs\apk\release\app-release.apk release\FutureTelevision-0.4.apk >> "%LOG%"
if not exist previews mkdir previews
del /q previews\*.png >nul 2>&1
copy /y app\src\test\snapshots\images\*.png previews\ >> "%LOG%"
where git >nul 2>&1 && (git add -A >nul 2>&1 & git -c user.name="SefBlood" -c user.email="futuretv@localhost" commit -q -m "HORIZON 0.4 Plex + VHS Store" >nul 2>&1)
echo BUILD OK >> "%LOG%"
echo OK> test\PREVIEW_DONE.txt
