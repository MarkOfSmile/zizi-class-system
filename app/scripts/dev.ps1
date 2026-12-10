# 本地调试：设备端口转发（真机）+ 启动 Metro。
# 用法：.\scripts\dev.ps1 [-Serial emulator-5554] [-ApiBase http://10.0.2.2:8080]
param(
    [string]$Serial = '',
    [string]$ApiBase = 'http://10.0.2.2:8080'
)

$ErrorActionPreference = 'Stop'
$adb = Get-Command adb -ErrorAction SilentlyContinue

if ($adb) {
    if ($Serial) {
        & adb -s $Serial reverse tcp:8080 tcp:8080 | Out-Null
        Write-Host "已为 $Serial 执行 adb reverse tcp:8080 tcp:8080"
    }
    else {
        $devices = & adb devices | Select-String 'device$'
        if ($devices) {
            & adb reverse tcp:8080 tcp:8080 | Out-Null
            Write-Host '已为当前设备执行 adb reverse tcp:8080 tcp:8080'
        }
        else {
            Write-Warning '未检测到已连接设备：模拟器请用 10.0.2.2，真机请先连接 USB 并开启调试。'
        }
    }
}
else {
    Write-Warning '未找到 adb，跳过端口转发。'
}

$env:EXPO_PUBLIC_API_BASE = $ApiBase
Write-Host "API_BASE=$ApiBase，启动 Metro…"
npm start -- -c
