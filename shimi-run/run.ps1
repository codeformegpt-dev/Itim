# Runs the shimiTests demo (Main) in this terminal, without Gradle and without an emulator.
# Usage, from the repo root:  powershell -ExecutionPolicy Bypass -File .\shimi-run\run.ps1
# The model classes use androidx annotations; shimi-run\stubs has empty copies of them so plain javac can compile.

$root = Split-Path -Parent $PSScriptRoot

# ---- 1. find javac (the JDK that ships with Android Studio) ----
$bin = $null
$candidates = @()
$studio = Get-Process studio64 -ErrorAction SilentlyContinue | Select-Object -First 1
if ($studio -and $studio.Path) { $candidates += (Join-Path (Split-Path (Split-Path $studio.Path)) 'jbr\bin') }
if ($env:JAVA_HOME) { $candidates += (Join-Path $env:JAVA_HOME 'bin') }
$candidates += "$env:ProgramFiles\Android\Android Studio\jbr\bin"
$candidates += "$env:LOCALAPPDATA\Programs\Android Studio\jbr\bin"
foreach ($c in $candidates) {
  if ($c -and (Test-Path (Join-Path $c 'javac.exe'))) { $bin = $c; break }
}
if (-not $bin) {
  $cmd = Get-Command javac.exe -ErrorAction SilentlyContinue
  if ($cmd) { $bin = Split-Path $cmd.Source }
}
if (-not $bin) {
  Write-Host 'javac.exe not found. Send this screen to Claude.' -ForegroundColor Red
  return
}
Write-Host "Using JDK: $bin" -ForegroundColor Cyan

# ---- 2. compile: stubs + model (content, distribution, state) + shimiTests ----
$out = Join-Path $env:TEMP 'itim-shimi-out'
$list = Join-Path $env:TEMP 'itim-shimi-sources.txt'
if (Test-Path $out) { Remove-Item $out -Recurse -Force }
New-Item -ItemType Directory -Path $out | Out-Null

$model = Join-Path $root 'app\src\main\java\com\itim\app\model'
$dirs = @(
  (Join-Path $PSScriptRoot 'stubs'),
  (Join-Path $model 'content'),
  (Join-Path $model 'distribution'),
  (Join-Path $model 'state'),
  (Join-Path $root 'app\src\test\java\com\itim\app\shimiTests')
)
$files = foreach ($d in $dirs) { Get-ChildItem -Path $d -Recurse -Filter *.java }
$files | ForEach-Object { '"' + $_.FullName.Replace('\', '/') + '"' } | Set-Content -Path $list -Encoding ASCII

& (Join-Path $bin 'javac.exe') -encoding UTF-8 -nowarn -d $out ('@' + $list)
if ($LASTEXITCODE -ne 0) {
  Write-Host 'COMPILE FAILED. Send this screen to Claude.' -ForegroundColor Red
  return
}

# ---- 3. run ----
chcp 65001 | Out-Null
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
[Console]::InputEncoding = [System.Text.Encoding]::UTF8
& (Join-Path $bin 'java.exe') '-Dstdout.encoding=UTF-8' '-Dfile.encoding=UTF-8' -cp $out com.itim.app.shimiTests.Main
