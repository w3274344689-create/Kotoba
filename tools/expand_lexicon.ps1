<#
.SYNOPSIS
    Kotoba 一键扩充离线词库并自动重编 Android APK 脚本
.EXAMPLE
    .\tools\expand_lexicon.ps1
    .\tools\expand_lexicon.ps1 -ImportCsv .\tools\custom_words_sample.csv -RebuildApk
    .\tools\expand_lexicon.ps1 -ImportJmdictJson .\jmdict-eng-common-3.5.0.json -JmdictLimit 1500 -RebuildApk
#>
param(
    [string]$ImportCsv = "",
    [string]$ImportJmdictJson = "",
    [int]$JmdictLimit = 1000,
    [switch]$RebuildApk
)

$ErrorActionPreference = "Stop"
$ProjectRoot = Split-Path -Parent $PSScriptRoot
$Builder = Join-Path $PSScriptRoot "build_offline_lexicon.py"

$pyArgs = @($Builder)
if ($ImportCsv -ne "") {
    $pyArgs += @("--import-csv", $ImportCsv)
}
if ($ImportJmdictJson -ne "") {
    $pyArgs += @("--import-jmdict-json", $ImportJmdictJson, "--jmdict-limit", "$JmdictLimit")
}

Write-Host "==> [1/2] 正在构建离线只读内容库 kotoba_content_v3.db (50音 + N5~N1) ..." -ForegroundColor Cyan
python @pyArgs
if ($LASTEXITCODE -ne 0) {
    throw "离线词库生成失败 (exit $LASTEXITCODE)"
}

if ($RebuildApk) {
    Write-Host "==> [2/2] 正在自动重编 Android Debug APK ..." -ForegroundColor Cyan
    if (Test-Path "D:\Android Studio\jbr") {
        $env:JAVA_HOME = "D:\Android Studio\jbr"
    }
    if (-not $env:ANDROID_HOME -and (Test-Path "$env:LOCALAPPDATA\Android\Sdk")) {
        $env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
    }
    Push-Location $ProjectRoot
    try {
        & .\gradlew.bat assembleDebug --console=plain
        if ($LASTEXITCODE -ne 0) {
            throw "APK 编译失败 (exit $LASTEXITCODE)"
        }
        $apk = Join-Path $ProjectRoot "app\build\outputs\apk\debug\app-debug.apk"
        Write-Host "==> 扩充完成！最新 APK: $apk" -ForegroundColor Green
    } finally {
        Pop-Location
    }
} else {
    Write-Host "==> 离线词库已更新。加上 -RebuildApk 参数可一步重编最新 APK。" -ForegroundColor Green
}
