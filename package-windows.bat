
@echo off
echo =======================================================
echo   ClipLAN - Windows Packaging Script
echo =======================================================

echo 1. Compiling Java source files...
javac Server.java Client.java Main.java
if errorlevel 1 (
    echo Compilation failed!
    exit /b 1
)

echo 2. Packaging JAR file with assets...
jar --create --file ClipLAN.jar --main-class Main *.class assets
if errorlevel 1 (
    echo JAR creation failed!
    exit /b 1
)

echo 3. Creating clean packaging folder...
if exist "package-input" rmdir /s /q "package-input"
mkdir "package-input"

copy /Y "ClipLAN.jar" "package-input\ClipLAN.jar"
if errorlevel 1 (
    echo Failed to copy JAR!
    exit /b 1
)

echo 4. Cleaning previous build...
if exist "dist\ClipLAN" rmdir /s /q "dist\ClipLAN"

echo 5. Building Windows application (jpackage)...
jpackage --type app-image ^
  --name "ClipLAN" ^
  --input "package-input" ^
  --main-jar "ClipLAN.jar" ^
  --main-class Main ^
  --icon "assets\icon.ico" ^
  --dest "dist" ^
  --vendor "ClipLAN" ^
  --app-version 1.0.0

if errorlevel 1 (
    echo.
    echo jpackage packaging failed! Check the error above.
)

echo 6. Building single-file standalone ClipLAN.exe (under 10 MB, for Google Forms)...
if exist "C:\Windows\Microsoft.NET\Framework64\v4.0.30319\csc.exe" (
    "C:\Windows\Microsoft.NET\Framework64\v4.0.30319\csc.exe" /nologo /target:winexe /out:ClipLAN.exe /win32icon:assets\icon.ico /resource:ClipLAN.jar /reference:System.Windows.Forms.dll /reference:System.Drawing.dll ClipLANLauncher.cs
    echo [SUCCESS] Standalone executable created: ClipLAN.exe
)

echo =======================================================
echo   Build Complete!
echo   Single Executable (under 10 MB): ClipLAN.exe
echo   Full Bundled Folder: dist\ClipLAN\ClipLAN.exe
echo =======================================================
