<#
.SYNOPSIS
  Puts the player library, libmpv-2.dll, in native\. It is about 100 MB, so git does not hold it.
.DESCRIPTION
  This is the LGPL build of mpv. The version is pinned and both hashes are checked.
#>
[CmdletBinding()] param()
$ErrorActionPreference = 'Stop'
$url = 'https://github.com/zhongfly/mpv-winbuild/releases/download/2026-12-23-af4a2cd749/mpv-dev-lgpl-x86_64-20261223-git-af4a2cd749.7z'
$archiveHash = '832335F33D41F659CD246E0497B931C7CE3C315DD6CB76718BA999BEDF9C7774'
$dllHash = 'B3133B614AFA21908525D276B3150B46D7AC2ECD267412B670963A899FE83305'

$native = Join-Path (Split-Path -Parent $PSScriptRoot) 'native'
$dll = Join-Path $native 'libmpv-2.dll'
if ((Test-Path $dll) -and (Get-FileHash $dll).Hash -eq $dllHash) { return }

$work = Join-Path ([IO.Path]::GetTempPath()) ('openstream-mpv-' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $work, (Join-Path $work 'x'), $native -Force | Out-Null
try {
    $archive = Join-Path $work 'mpv.7z'
    Invoke-WebRequest $url -OutFile $archive
    if ((Get-FileHash $archive).Hash -ne $archiveHash) { throw 'The libmpv archive does not match its expected hash.' }
    & "$env:SystemRoot\System32\tar.exe" -xf $archive -C (Join-Path $work 'x') libmpv-2.dll
    if ($LASTEXITCODE -ne 0) { throw 'The libmpv archive could not be unpacked.' }
    $source = Join-Path $work 'x\libmpv-2.dll'
    if ((Get-FileHash $source).Hash -ne $dllHash) { throw 'libmpv-2.dll does not match its expected hash.' }
    Copy-Item $source $dll -Force
}
finally { Remove-Item $work -Recurse -Force -ErrorAction SilentlyContinue }
