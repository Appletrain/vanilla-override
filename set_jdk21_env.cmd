@echo off
if not defined JAVA_HOME (
  echo Set JAVA_HOME to an installed JDK 21 first.
  exit /b 1
)
if not exist "%JAVA_HOME%\bin\javac.exe" exit /b 1
set "PATH=%JAVA_HOME%\bin;%PATH%"
echo Run build_with_jdk21.bat for an isolated no-daemon build.
exit /b 0
