@echo off
rem Shared paths (read-only use of Unity's bundled Android SDK / JDK / ADB on this laptop)
set "UA=C:\Program Files\Unity\Hub\Editor\6000.6.9f1\Editor\Data\PlaybackEngines\AndroidPlayer"
set "SDK=%UA%\SDK"
set "ADB=%SDK%\platform-tools\adb.exe"
if not defined JAVA_HOME if exist "%UA%\OpenJDK\bin\java.exe" set "JAVA_HOME=%UA%\OpenJDK"
set TV=192.168.1.138:5555
set PK=dk.sefblood.futuretelevision
set APK=release\FutureTelevision-0.1.apk
