$ErrorActionPreference = "Stop"

# Syncs all 684 3D exercise assets (~200-300 MB) from cihataykas/talktofit-3d-exercises
# into app\src\main\assets\data for 100% offline use in LyangFitness.

$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$RootDir = Resolve-Path (Join-Path $ScriptDir "..")
$TargetDir = Join-Path $RootDir "app\src\main\assets\data"
$TmpDir = Join-Path ([System.IO.Path]::GetTempPath()) ("talktofit-data-" + [System.Guid]::NewGuid().ToString("N"))

try {
    Write-Host ">>> Cloning data/ from cihataykas/talktofit-3d-exercises (sparse checkout)..." -ForegroundColor Cyan
    git clone --depth=1 --filter=blob:none --sparse https://github.com/cihataykas/talktofit-3d-exercises.git "$TmpDir\repo"
    git -C "$TmpDir\repo" sparse-checkout set data

    Write-Host ">>> Copying data/ into $TargetDir..." -ForegroundColor Cyan
    if (Test-Path $TargetDir) {
        Remove-Item -Recurse -Force $TargetDir
    }
    New-Item -ItemType Directory -Force -Path (Split-Path -Parent $TargetDir) | Out-Null
    Move-Item "$TmpDir\repo\data" $TargetDir

    $ClipCount = (Get-ChildItem (Join-Path $TargetDir "clips")).Count
    Write-Host ">>> Done! $ClipCount clip files synced to app\src\main\assets\data." -ForegroundColor Green
} finally {
    if (Test-Path $TmpDir) {
        Remove-Item -Recurse -Force $TmpDir
    }
}
