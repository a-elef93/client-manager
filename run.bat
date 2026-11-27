@echo off
cd /d "%~dp0"
if not exist "target\client-license-manager.jar" (
  echo Build first with: mvn clean verify
  exit /b 1
)
if defined JAVA_HOME (
  "%JAVA_HOME%\bin\java.exe" -jar "target\client-license-manager.jar" %*
) else (
  java -jar "target\client-license-manager.jar" %*
)
