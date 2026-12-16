@echo off
chcp 65001 >nul
call "%~dp0_env.bat"
cd /d "%~dp0\.."
if not exist test mkdir test
set LOG=%cd%\test\build_log.txt
echo === %DATE% %TIME% === > "%LOG%"
"%JAVA_HOME%\bin\java.exe" -version >> "%LOG%" 2>&1
set CSDK=34
if not exist "%SDK%\platforms\android-34" for /f "delims=" %%d in ('dir /b /ad "%SDK%\platforms" 2^>nul') do set "CSDK=%%d"
set CSDK=%CSDK:android-=%
for /f "tokens=1 delims=." %%v in ("%CSDK%") do set CSDK=%%v
set BT=
for /f "delims=" %%d in ('dir /b /ad "%SDK%\build-tools" 2^>nul') do set "BT=%%d"
echo using compileSdk=%CSDK% buildTools=%BT% >> "%LOG%"
set "SDKP=%SDK:\=/%"
echo sdk.dir=%SDKP%> local.properties
call gradlew.bat --no-daemon testReleaseUnitTest assembleRelease -Pcsdk=%CSDK% -Pbtools=%BT% >> "%LOG%" 2>&1
if errorlevel 1 (echo BUILD FAILED >> "%LOG%" & exit /b 1)
if not exist release mkdir release
copy /y app\build\outputs\apk\release\app-release.apk %APK% >> "%LOG%"
echo BUILD OK >> "%LOG%"
