# 安卓构建：生成原生工程并编译 APK。
# 用法：.\scripts\build.ps1 [-Profile debug|release] [-Abi arm64-v8a|x86_64] [-Install]
param(
    [ValidateSet('debug', 'release')]
    [string]$Profile = 'debug',
    [string]$Abi = 'arm64-v8a',
    [switch]$Install
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot

Push-Location $root
try {
    npx expo prebuild -p android --clean
    Push-Location (Join-Path $root 'android')
    try {
        if ($Profile -eq 'release') {
            .\gradlew.bat assembleRelease "-PreactNativeArchitectures=$Abi"
        }
        else {
            .\gradlew.bat assembleDebug "-PreactNativeArchitectures=$Abi"
        }
    }
    finally {
        Pop-Location
    }

    $variant = if ($Profile -eq 'release') { 'release' } else { 'debug' }
    $apk = Get-ChildItem (Join-Path $root "android\app\build\outputs\apk\$variant") -Filter '*.apk' -Recurse |
        Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (-not $apk) {
        throw "未找到 $variant APK"
    }
    $dist = Join-Path $root 'dist'
    New-Item -ItemType Directory -Force -Path $dist | Out-Null
    $target = Join-Path $dist $apk.Name
    Copy-Item $apk.FullName $target -Force
    Write-Host "APK: $target"

    if ($Install) {
        if (-not (Get-Command adb -ErrorAction SilentlyContinue)) {
            throw '未找到 adb，无法安装'
        }
        & adb install -r $target
    }
}
finally {
    Pop-Location
}
