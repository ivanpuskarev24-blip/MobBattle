@echo off
setlocal
set "APP_HOME=%~dp0"
set "WRAPPER_DIR=%APP_HOME%gradle\wrapper"
set "WRAPPER_JAR=%WRAPPER_DIR%\gradle-wrapper.jar"
set "WRAPPER_TMP=%WRAPPER_JAR%.tmp"
set "WRAPPER_URL=https://raw.githubusercontent.com/gradle/gradle/v8.8.0/gradle/wrapper/gradle-wrapper.jar"
set "EXPECTED_SHA256=cb0da6751c2b753a16ac168bb354870ebb1e162e9083f116729cec9c781156b8"

rem Download the official Gradle 8.8 Wrapper JAR when it is absent.
powershell -NoLogo -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; $target='%WRAPPER_JAR%'; $tmp='%WRAPPER_TMP%'; $url='%WRAPPER_URL%'; $expected='%EXPECTED_SHA256%'; if (-not (Test-Path -LiteralPath $target)) { if (Test-Path -LiteralPath $tmp) { Remove-Item -LiteralPath $tmp -Force }; Invoke-WebRequest -UseBasicParsing -Uri $url -OutFile $tmp; $h=(Get-FileHash -LiteralPath $tmp -Algorithm SHA256).Hash.ToLowerInvariant(); if ($h -ne $expected) { Remove-Item -LiteralPath $tmp -Force; throw ('Wrapper SHA-256 mismatch. Expected ' + $expected + ', got ' + $h) }; Move-Item -LiteralPath $tmp -Destination $target }; $actual=(Get-FileHash -LiteralPath $target -Algorithm SHA256).Hash.ToLowerInvariant(); if ($actual -ne $expected) { Remove-Item -LiteralPath $target -Force; throw ('Wrapper SHA-256 mismatch. Expected ' + $expected + ', got ' + $actual) }"
if errorlevel 1 exit /b 1

set "JAVA_EXE=java"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
"%JAVA_EXE%" -classpath "%WRAPPER_JAR%" org.gradle.wrapper.GradleWrapperMain %*
exit /b %ERRORLEVEL%
