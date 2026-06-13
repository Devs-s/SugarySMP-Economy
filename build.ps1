$ErrorActionPreference = "Stop"

Write-Host ""
Write-Host "  Building SugarySMP Economy Forge and Fabric Mods"
Write-Host ""

if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    Write-Error "java not found. Install Java 21+ from https://adoptium.net/"
}

Write-Host "[1/3] Building Forge jar..."
.\gradlew.bat clean build --no-daemon --console=plain --no-configuration-cache --no-build-cache --rerun-tasks
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}

Write-Host "[2/3] Building Fabric jar..."
.\gradlew.bat -p fabric-build clean remapJar --no-daemon --console=plain
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}

$forgeJar = "build/libs/SugarySMP-Economy-1.0-forge-1.21.11.jar"
$fabricJar = "fabric-build/build/libs/SugarySMP-Economy-1.0-fabric-1.21.11.jar"
if ((Test-Path $forgeJar) -and (Test-Path $fabricJar)) {
    Write-Host "[3/3] Build successful!"
    Write-Host ""
    Write-Host "  Forge:  $forgeJar"
    Write-Host "  Fabric: $fabricJar"
    Write-Host ""
} else {
    Write-Error "Build failed - one or more jars were not found."
}
