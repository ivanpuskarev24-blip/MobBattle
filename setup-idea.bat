@echo off
setlocal
cd /d "%~dp0"
echo ============================================================
echo MobBattle - IntelliJ IDEA / Gradle bootstrap
echo ============================================================
echo.
echo This script bootstraps the official Gradle 8.8 Wrapper,
echo downloads Gradle dependencies, resolves the Java 17 toolchain
if needed (Foojay resolver), and runs the unit tests.
echo.
call "%~dp0gradlew.bat" --version
if errorlevel 1 goto failed
call "%~dp0gradlew.bat" test
if errorlevel 1 goto failed
echo.
echo Setup and test task finished successfully.
echo Open this folder in IntelliJ IDEA and select the Gradle Wrapper.
pause
exit /b 0
:failed
echo.
echo Setup failed. Read the error above; check Java/Internet/proxy settings.
pause
exit /b 1
