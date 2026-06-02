@REM Maven wrapper for Windows
@echo off

set MAVEN_OPTS=-Xmx512m
set MAVEN_CONFIG=-Dmaven.repo.local=.m2/repository

@REM Find Java
if defined JAVA_HOME (
    set JAVA_CMD="%JAVA_HOME%\bin\java"
) else (
    set JAVA_CMD=java
)

@REM Download Maven wrapper if needed
if not exist "%~dp0.mvn\wrapper\maven-wrapper.jar" (
    echo Downloading Maven wrapper...
    powershell -Command "Invoke-WebRequest -Uri 'https://repo.maven.apache.org/maven2/org/apache/maven/wrapper/maven-wrapper/3.2.0/maven-wrapper-3.2.0.jar' -OutFile '%~dp0.mvn\wrapper\maven-wrapper.jar'"
)

@REM Run Maven
"%JAVA_CMD%" -jar "%~dp0.mvn\wrapper\maven-wrapper.jar" %*