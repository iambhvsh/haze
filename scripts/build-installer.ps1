<#
.SYNOPSIS
  Builds the self-contained OpenStream publish folder, the portable zip and the MSI.

.DESCRIPTION
  The MSI is per-user: no administrator prompt, default install folder
  %LOCALAPPDATA%\Programs\OpenStream, with a Start Menu shortcut, a desktop
  shortcut and an entry in Installed apps. The wizard lets the user change the
  folder before installing.

  The TMDB key is read from -KeyFile and built into the app. By default that is
  local.properties in this repository, or in an Android checkout beside it. It is never printed or written in this repository.

.EXAMPLE
  .\scripts\build-installer.ps1
#>
[CmdletBinding()]
param(
    [ValidateSet('win-x64')]
    [string]$Runtime = 'win-x64',
    [string]$Output,
    [string]$KeyFile
)

$ErrorActionPreference = 'Stop'
$repo = Split-Path -Parent $PSScriptRoot
if (-not $Output) { $Output = Join-Path $repo 'artifacts' }

$dotnet = (Get-Command dotnet -ErrorAction SilentlyContinue)?.Source
if (-not $dotnet) { throw 'dotnet not found on PATH. Install the .NET 10 SDK.' }

$project = Join-Path $repo 'src\OpenStream.Desktop\OpenStream.Desktop.csproj'
$publish = Join-Path $Output "publish\$Runtime"
$msiFolder = Join-Path $Output 'installer'
$platform = 'x64'

if (-not $KeyFile) {
    $KeyFile = Join-Path $repo 'local.properties'
    if (-not (Test-Path $KeyFile)) { $KeyFile = Join-Path (Split-Path -Parent $repo) 'OpenStream\OpenStream\local.properties' }
}
$keyLine = if (Test-Path $KeyFile) { Get-Content $KeyFile | Where-Object { $_ -match '^\s*TMDB_API_KEY\s*=' } | Select-Object -First 1 }
$key = if ($keyLine) { ($keyLine -split '=', 2)[1].Trim().Trim('"') }
if (-not $key) { throw "No TMDB_API_KEY in $KeyFile. A build without one cannot show any films." }

& (Join-Path $PSScriptRoot 'get-libmpv.ps1')

[xml]$projectXml = Get-Content $project
$version = (($projectXml.Project.PropertyGroup | Where-Object { $_.Version } | Select-Object -First 1).Version)
if (-not $version) { $version = '0.1.0' }
$msiVersion = if (($version -split '\.').Count -lt 4) { "$version.0" } else { $version }

Write-Host "==> Publishing OpenStream $version ($Runtime, self-contained)"
if (Test-Path $publish) { Remove-Item $publish -Recurse -Force }
# MSBuild reads this as a property. An environment variable stays out of the command line.
$env:OpenStreamTmdbKey = $key
try {
& $dotnet publish $project `
    -c Release `
    -r $Runtime `
    --self-contained true `
    -p:Platform=$platform `
    -p:WindowsAppSDKSelfContained=true `
    -p:PublishSingleFile=false `
    -p:PublishReadyToRun=true `
    -m:6 `
    -p:DebugType=None `
    -p:DebugSymbols=false `
    -o $publish `
    --nologo `
    -v:minimal
}
finally { Remove-Item Env:OpenStreamTmdbKey -ErrorAction SilentlyContinue }
if ($LASTEXITCODE -ne 0) { throw "publish failed ($LASTEXITCODE)" }

$exe = Join-Path $publish 'OpenStream.exe'
if (-not (Test-Path $exe)) { throw "publish output is missing OpenStream.exe: $publish" }
foreach ($needed in 'Assets\icon.ico', 'Assets\extensions.json', 'libmpv-2.dll', 'licenses.txt', 'LICENSE.txt') {
    if (-not (Test-Path (Join-Path $publish $needed))) { throw "publish output is missing ${needed}: $publish" }
}

New-Item -ItemType Directory -Force -Path $msiFolder | Out-Null
$zip = Join-Path $Output "OpenStream-$version-$Runtime-portable.zip"
Write-Host "==> Packaging $zip"
if (Test-Path $zip) { Remove-Item $zip -Force }
# The zip and the MSI only read the publish folder, so they are packed side by side.
$zipJob = Start-ThreadJob {
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    [System.IO.Compression.ZipFile]::CreateFromDirectory(
        $using:publish, $using:zip, [System.IO.Compression.CompressionLevel]::Optimal, $false)
}

$wix = (Get-Command wix -ErrorAction SilentlyContinue)?.Source
if (-not $wix) {
    throw 'WiX not found. Install WiX 5: dotnet tool install --global wix --version 5.0.2'
}

# The wizard comes from WixToolset.UI.wixext. Install it user-globally so the
# repository is not polluted with a local .wix cache. The call is idempotent.
& $wix extension add WixToolset.UI.wixext/5.0.2 -g 2>$null | Out-Null

$msi = Join-Path $msiFolder "OpenStream-$version-$Runtime.msi"
Write-Host "==> Packaging $msi"
Push-Location $repo
try {
    & $wix build "installer\OpenStream.wxs" `
        -arch $platform `
        -ext WixToolset.UI.wixext `
        -d "PublishDir=$publish" `
        -d "ProductVersion=$msiVersion" `
        -o $msi
    if ($LASTEXITCODE -ne 0) { throw "WiX build failed ($LASTEXITCODE)" }
}
finally {
    Pop-Location
}

$zipJob | Receive-Job -Wait -AutoRemoveJob -ErrorAction Stop

Get-FileHash $msi -Algorithm SHA256 | ForEach-Object {
    "$($_.Hash)  $(Split-Path $msi -Leaf)"
} | Set-Content ($msi + '.sha256')

Write-Host ''
Write-Host 'Artifacts:'
Get-Item $msi, ($msi + '.sha256'), $zip |
    ForEach-Object { '    {0}  ({1:N1} MB)' -f $_.FullName, ($_.Length / 1MB) }
