@REM Licensed to the Apache Software Foundation (ASF) under one
@REM or more contributor license agreements.
@echo off
setlocal

set MAVEN_PROJECTBASEDIR=%MAVEN_BASEDIR%
if not "%MAVEN_PROJECTBASEDIR%"=="" goto endDetectBaseDir
set "MAVEN_PROJECTBASEDIR=%~dp0"
:endDetectBaseDir

if exist "%MAVEN_PROJECTBASEDIR%\.mvn\wrapper\maven-wrapper.jar" goto runWrapper

@REM Fallback to cached wrapper distribution in %USERPROFILE%\.m2\wrapper\dists if present
for /d %%D in ("%USERPROFILE%\.m2\wrapper\dists\apache-maven-3.9.9\*") do (
    if exist "%%D\bin\mvn.cmd" (
        call "%%D\bin\mvn.cmd" %*
        exit /b %ERRORLEVEL%
    )
)

@REM Otherwise download maven-wrapper.jar via PowerShell
if not exist "%MAVEN_PROJECTBASEDIR%\.mvn\wrapper" mkdir "%MAVEN_PROJECTBASEDIR%\.mvn\wrapper"
powershell -NoProfile -ExecutionPolicy Bypass -Command "[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; Invoke-WebRequest -Uri 'https://repo.maven.apache.org/maven2/org/apache/maven/wrapper/maven-wrapper/3.3.2/maven-wrapper.jar' -OutFile '%MAVEN_PROJECTBASEDIR%\.mvn\wrapper\maven-wrapper.jar'"
if errorlevel 1 (
    echo Failed to download maven-wrapper.jar and no local Maven distribution found.
    exit /b 1
)

:runWrapper
if "%JAVA_HOME%"=="" (
    echo Error: JAVA_HOME is not set. Please set JAVA_HOME to JDK 17+.
    exit /b 1
)
"%JAVA_HOME%\bin\java.exe" -classpath "%MAVEN_PROJECTBASEDIR%\.mvn\wrapper\maven-wrapper.jar" "-Dmaven.multiModuleProjectDirectory=%MAVEN_PROJECTBASEDIR%" org.apache.maven.wrapper.MavenWrapperMain %*
exit /b %ERRORLEVEL%
