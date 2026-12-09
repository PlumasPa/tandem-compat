@rem Build the fabric-1201 compat group with Gradle 9.4.0.
@rem
@rem The Fabric 1.20.1 adapters use Loom 1.16.3, which requires Gradle 9.4+.
@rem The rest of the repository builds on the Gradle 8.12 wrapper (./gradlew).
@rem This script runs the same project with the 9.4 wrapper under
@rem gradle/wrappers/gradle-9.4 and always selects the fabric-1201 group.
@echo off
setlocal
set DIR=%~dp0
java -classpath "%DIR%gradle\wrappers\gradle-9.4\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain -p "%DIR%." -PcompatGroup=fabric-1201 %*
endlocal
