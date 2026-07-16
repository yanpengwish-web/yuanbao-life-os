#!/usr/bin/env sh
TOOLS_ROOT="${LOCALAPPDATA:-$HOME/AppData/Local}/YuanbaoAndroidTools"
export JAVA_HOME="$TOOLS_ROOT/jdk17/jdk-17.0.19+10"
export ANDROID_HOME="$TOOLS_ROOT/android-sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export GRADLE_USER_HOME="$(pwd)/.gradle-user-home"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"
exec "$TOOLS_ROOT/gradle/gradle-8.7/bin/gradle" "$@"
