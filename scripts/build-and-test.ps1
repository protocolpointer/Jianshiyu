<#
.SYNOPSIS
  构建 Debug APK，装进 MuMu 模拟器并截图。

.DESCRIPTION
  一条命令走完「构建 -> 连接 -> 安装 -> 启动 -> 截图」。
  截图必须走 sdcard 中转：MuMu 上 `adb exec-out screencap` 抓到的图层是错的（会抓到开机动画），
  落盘再 pull 才正常。

.PARAMETER SkipBuild
  跳过构建，直接用上次的 APK 重装。

.PARAMETER Serial
  adb 设备序列号，默认 MuMu 的 127.0.0.1:7555。

.EXAMPLE
  .\scripts\build-and-test.ps1
  .\scripts\build-and-test.ps1 -SkipBuild
#>
param(
    [switch]$SkipBuild,
    [string]$Serial = '127.0.0.1:7555'
)
$ErrorActionPreference = 'Stop'

$jdk = 'C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot'
if (-not (Test-Path $jdk)) { throw "未找到 JDK：$jdk" }
$sdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
if (-not (Test-Path $sdk)) { throw "未找到 Android SDK：$sdk" }

$env:JAVA_HOME = $jdk
$env:ANDROID_HOME = $sdk
$env:ANDROID_SDK_ROOT = $sdk
$adb = Join-Path $sdk 'platform-tools\adb.exe'

$root = Split-Path -Parent $PSScriptRoot
$apk = Join-Path $root 'app\build\outputs\apk\debug\app-debug.apk'

if (-not $SkipBuild) {
    Write-Host '[1/4] 构建 ...' -ForegroundColor Cyan
    Push-Location $root
    try {
        & .\gradlew.bat assembleDebug --console=plain
        if ($LASTEXITCODE -ne 0) { throw "构建失败（exit=$LASTEXITCODE）" }
    } finally { Pop-Location }
} else {
    Write-Host '[1/4] 跳过构建' -ForegroundColor DarkGray
}
if (-not (Test-Path $apk)) { throw "没有找到 APK：$apk" }

Write-Host '[2/4] 等待设备 ...' -ForegroundColor Cyan
& $adb connect $Serial | Out-Null
$state = ''
$deadline = (Get-Date).AddSeconds(30)
while ((Get-Date) -lt $deadline) {
    $state = (& $adb -s $Serial get-state 2>$null)
    if ($state -eq 'device') { break }
    Start-Sleep -Seconds 1
}
if ($state -ne 'device') { throw "设备 $Serial 未就绪（当前：$state）。先在 MuMu 里把模拟器启动起来。" }

Write-Host '[3/4] 安装并启动 ...' -ForegroundColor Cyan
& $adb -s $Serial install -r $apk | Select-Object -Last 1
& $adb -s $Serial shell am force-stop com.fatloss.diary | Out-Null
& $adb -s $Serial shell am start -W -n com.fatloss.diary/.MainActivity | Out-Null
Start-Sleep -Seconds 3

Write-Host '[4/4] 截图 ...' -ForegroundColor Cyan
$shotDir = Join-Path $root 'docs\screens'
New-Item -ItemType Directory -Force -Path $shotDir | Out-Null
$shot = Join-Path $shotDir 'latest.png'
& $adb -s $Serial shell screencap -p /sdcard/_shot.png | Out-Null
& $adb -s $Serial pull /sdcard/_shot.png $shot | Select-Object -Last 1
& $adb -s $Serial shell rm /sdcard/_shot.png | Out-Null

Write-Host "完成：$shot" -ForegroundColor Green
exit 0
