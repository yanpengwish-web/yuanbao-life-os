@echo off
setlocal
set "TOOLS_ROOT=%LOCALAPPDATA%\YuanbaoAndroidTools"
set "JAVA_HOME=%TOOLS_ROOT%\jdk17\jdk-17.0.19+10"
set "ANDROID_HOME=%TOOLS_ROOT%\android-sdk"
set "ANDROID_SDK_ROOT=%ANDROID_HOME%"
set "GRADLE_USER_HOME=%CD%\.gradle-user-home"
set "PATH=%JAVA_HOME%\bin;%ANDROID_HOME%\platform-tools;%PATH%"
call "%TOOLS_ROOT%\gradle\gradle-8.7\bin\gradle.bat" %*
endlocal
