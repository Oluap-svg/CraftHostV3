@echo off

setlocal

set APP_HOME=%~dp0

if defined JAVA_HOME (
    set JAVACMD=%JAVA_HOME%\bin\java.exe
) else (
    set JAVACMD=java.exe
)

"%JAVACMD%" -classpath "%APP_HOME%gradle\wrapper\gradle-wrapper.jar;%APP_HOME%gradle\wrapper\gradle-wrapper-shared-8.2.jar;%APP_HOME%gradle\wrapper\gradle-cli-8.2.jar" org.gradle.wrapper.GradleWrapperMain %*
