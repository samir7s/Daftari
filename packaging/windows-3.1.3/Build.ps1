$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
function Run-Checked($exe, $argv) {
    & $exe @argv
    if ($LASTEXITCODE -ne 0) { throw "Build failed: $exe (exit $LASTEXITCODE)" }
}
$jlink = $null
if ($env:JAVA_HOME) {
    $candidate = Join-Path $env:JAVA_HOME 'bin\jlink.exe'
    if (Test-Path -LiteralPath $candidate) { $jlink = $candidate }
}
if (-not $jlink) { $jlink = (Get-Command jlink.exe -ErrorAction Stop).Source }
$jdk = Split-Path (Split-Path $jlink -Parent) -Parent
$release = Get-Content -LiteralPath (Join-Path $jdk 'release') -Raw
if ($release -notmatch 'JAVA_VERSION="21(?:\.|\")') { throw 'Use a Windows x64 JDK 21 (JAVA_HOME or PATH).' }
$iscc = (Get-Command ISCC.exe -ErrorAction SilentlyContinue).Source
if (-not $iscc) {
    foreach ($base in @(${env:ProgramFiles(x86)}, $env:ProgramFiles, "$env:LOCALAPPDATA\Programs")) {
        if ($base) { $p = Join-Path $base 'Inno Setup 6\ISCC.exe'; if (Test-Path -LiteralPath $p) { $iscc = $p; break } }
    }
}
if (-not $iscc) { throw 'Install Inno Setup 6 first: https://jrsoftware.org/isdl.php' }
$csc = Join-Path $env:WINDIR 'Microsoft.NET\Framework64\v4.0.30319\csc.exe'
if (-not (Test-Path -LiteralPath $csc)) { throw 'Windows .NET Framework C# compiler not found.' }
$build = Join-Path $PSScriptRoot 'build'
$image = Join-Path $build 'image'
if (Test-Path -LiteralPath $build) { Remove-Item -LiteralPath $build -Recurse -Force }
New-Item -ItemType Directory -Path "$image\app" -Force | Out-Null
Copy-Item -Path "$PSScriptRoot\payload\*" -Destination "$image\app" -Recurse -Force
$modules = 'java.base,java.compiler,java.datatransfer,java.xml,java.prefs,java.desktop,java.instrument,java.logging,java.management,java.security.sasl,java.naming,java.rmi,java.management.rmi,java.net.http,java.scripting,java.security.jgss,java.smartcardio,java.transaction.xa,java.sql,java.sql.rowset,java.xml.crypto,jdk.accessibility,jdk.internal.jvmstat,jdk.attach,jdk.charsets,jdk.internal.opt,jdk.zipfs,jdk.compiler,jdk.crypto.ec,jdk.crypto.cryptoki,jdk.crypto.mscapi,jdk.dynalink,jdk.internal.ed,jdk.editpad,jdk.httpserver,jdk.incubator.vector,jdk.internal.le,jdk.jartool,jdk.javadoc,jdk.management,jdk.management.agent,jdk.jconsole,jdk.jdeps,jdk.jdwp.agent,jdk.jdi,jdk.jfr,jdk.jlink,jdk.jpackage,jdk.jshell,jdk.jsobject,jdk.jstatd,jdk.localedata,jdk.management.jfr,jdk.naming.dns,jdk.naming.rmi,jdk.net,jdk.nio.mapmode,jdk.random,jdk.sctp,jdk.security.auth,jdk.security.jgss,jdk.unsupported,jdk.unsupported.desktop,jdk.xml.dom'
Run-Checked $jlink @('--module-path', (Join-Path $jdk 'jmods'), '--add-modules', $modules, '--strip-debug', '--no-header-files', '--no-man-pages', '--compress=2', '--output', "$image\runtime")
Run-Checked "$image\runtime\bin\java.exe" @('-version')
Add-Type -AssemblyName System.Drawing
$icon = [System.Drawing.Icon]::ExtractAssociatedIcon((Join-Path $PSScriptRoot 'assets\icon-source.exe'))
if ($null -eq $icon) { throw 'Unable to extract application icon.' }
$iconPath = Join-Path $build 'Daftari.ico'
$stream = [System.IO.File]::Create($iconPath)
try { $icon.Save($stream) } finally { $stream.Dispose(); $icon.Dispose() }
Run-Checked $csc @('/nologo', '/target:winexe', '/platform:x64', '/optimize+', '/reference:System.Windows.Forms.dll', "/win32icon:$iconPath", "/out:$image\Daftari.exe", (Join-Path $PSScriptRoot 'Launcher.cs'))
Run-Checked $iscc @((Join-Path $PSScriptRoot 'Daftari.iss'))
Write-Host "Installer: $PSScriptRoot\output\Daftari-Setup-3.1.3-x64.exe" -ForegroundColor Green
Write-Host 'Before distribution, test on Windows with no Java installed and an Arabic installation directory.'
