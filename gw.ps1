# Runs Gradle for this project. Use this instead of gradlew.bat:
# the "&" in the folder path breaks gradlew.bat.
#   .\gw.ps1 jars       -> build all 7 jars (MC 1.12.2 - 26.4.1, 4 loaders) into jars\, then check them
#   .\gw.ps1 checkJars  -> only check the jars against every Minecraft version and loader
$ErrorActionPreference = 'Continue'
$needJdk = -not $env:JAVA_HOME -or -not (Test-Path "$env:JAVA_HOME\bin\java.exe")
if (-not $needJdk) {
    $ver = cmd /c "`"$env:JAVA_HOME\bin\java.exe`" -version 2>&1" | Out-String
    if ($ver -notmatch 'version "25') { $needJdk = $true }
}
if ($needJdk) {
    $jdk = Get-ChildItem 'C:\Program Files\Eclipse Adoptium' -Directory -Filter 'jdk-25*' -ErrorAction SilentlyContinue | Select-Object -First 1
    if (-not $jdk) { throw 'Java 25 not found. Install it: winget install EclipseAdoptium.Temurin.25.JDK' }
    $env:JAVA_HOME = $jdk.FullName
}
Push-Location -LiteralPath $PSScriptRoot
try {
    & "$env:JAVA_HOME\bin\java.exe" --enable-native-access=ALL-UNNAMED -cp 'gradle\wrapper\gradle-wrapper.jar' org.gradle.wrapper.GradleWrapperMain @args
    exit $LASTEXITCODE
} finally {
    Pop-Location
}
