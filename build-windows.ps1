param(
    [string]$JdkPath,
    [string]$SdkPath,
    [ValidateSet('assembleDebug', 'testDebugUnitTest', 'lintDebug', 'assembleRelease')]
    [string[]]$Tasks = @('assembleDebug', 'testDebugUnitTest')
)

$ErrorActionPreference = 'Stop'
if ($JdkPath) { $env:JAVA_HOME = (Resolve-Path -LiteralPath $JdkPath).Path }
if ($SdkPath) { $env:ANDROID_HOME = (Resolve-Path -LiteralPath $SdkPath).Path }
if (-not $env:JAVA_HOME -or -not (Test-Path -LiteralPath (Join-Path $env:JAVA_HOME 'bin\java.exe'))) {
    throw 'Pass -JdkPath with the directory of a JDK 17 installation. See WINDOWS-SETUP.md.'
}
$java = Join-Path $env:JAVA_HOME 'bin\java.exe'
& $java --version
if ($LASTEXITCODE -ne 0) { throw "Java exited with code $LASTEXITCODE." }

$sdk = $env:ANDROID_HOME
if (-not $sdk -and $env:LOCALAPPDATA) { $sdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
if (-not $sdk -or -not (Test-Path -LiteralPath (Join-Path $sdk 'platforms\android-35\android.jar'))) {
    throw 'Install Android SDK Platform 35 in Android Studio SDK Manager or pass -SdkPath.'
}
$env:ANDROID_HOME = $sdk

$cache = Join-Path $env:LOCALAPPDATA 'FocusSwitch\build-tools'
$gradle = Join-Path $cache 'gradle-8.9\bin\gradle.bat'
if (-not (Test-Path -LiteralPath $gradle)) {
    New-Item -ItemType Directory -Force -Path $cache | Out-Null
    $zip = Join-Path $cache 'gradle-8.9-bin.zip'
    $sha = 'd725d707bfabd4dfdc958c624003b3c80accc03f7037b5122c4b1d0ef15cecab'
    if (-not (Test-Path -LiteralPath $zip) -or (Get-FileHash -LiteralPath $zip -Algorithm SHA256).Hash -ne $sha) {
        Invoke-WebRequest -UseBasicParsing -Uri 'https://services.gradle.org/distributions/gradle-8.9-bin.zip' -OutFile $zip
    }
    if ((Get-FileHash -LiteralPath $zip -Algorithm SHA256).Hash -ne $sha) {
        throw 'The downloaded Gradle ZIP did not match the official SHA-256 checksum.'
    }
    Expand-Archive -LiteralPath $zip -DestinationPath $cache -Force
}
& $gradle --project-dir $PSScriptRoot @Tasks
if ($LASTEXITCODE -ne 0) { throw "Gradle exited with code $LASTEXITCODE." }
