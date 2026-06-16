#!/bin/sh
# Gradle start up script for POSIX systems
APP_HOME="$(cd "$(cd "$(dirname "$0")" && pwd -P)" && pwd)"
APP_NAME="Gradle"
DEFAULT_JVM_OPTS="-Xmx64m -Xms64m"
CLASSPATH="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"
exec java $DEFAULT_JVM_OPTS -classpath "$CLASSPATH" org.gradle.wrapper.GradleWrapperMain "$@"
