Developer-only Windows rebuild kit. Do not distribute this ZIP to shop owners.
Daftar.jar includes a targeted first-launch patch; hsqldb.jar is unchanged. A replacement Windows
launcher uses .NET Framework ProcessStartInfo and a bundled JDK 21 runtime,
with a relative application classpath and no jpackage launcher. Inno Setup
creates one installer. Version 3.1.3 adds a first-launch empty home screen after PIN setup. It does not create a notebook until the user clicks Create Notebook. Existing notebooks and demo behavior follow the original startup flow. The patch was applied to the supplied compiled JAR, not the original source repository. The added Java source, bytecode patch tool and test harness are in patch-source for review. Automated Java GUI tests under Linux/Xvfb passed: first run without PIN, first run with PIN, cancel, create first notebook, and open existing notebook. Windows installer and Arabic install path remain unverified.

Requirements on the developer PC: Windows x64, JDK 21 x64 (JAVA_HOME or PATH),
Inno Setup 6 (https://jrsoftware.org/isdl.php), .NET Framework 4.x compiler.
Run from extracted kit directory:
  powershell -NoProfile -ExecutionPolicy Bypass -File .\Build.ps1

Distribute only output\Daftari-Setup-3.1.3-x64.exe after verification.
Installation files are internal; runtime and app folders must not be moved
separately. The installer defaults to a per-user path, allows changing it,
creates desktop and Start Menu shortcuts, and does not explicitly delete
application data. The original MSI and this Inno installer have distinct
product identities. Back up real customer data before migration and verify
that upgrading or uninstalling preserves it. Do not test on live shop data.

This kit was assembled from the provided installer, but not compiled or run
on Windows in the authoring environment. Test both English and Arabic paths,
including Arabic Windows username, offline installation and launch on a PC
without system Java, and backup/restore of test data. If startup fails, see
%LOCALAPPDATA%\DaftariLauncher\startup-*.log. No universal path guarantee;
Windows permissions, filesystem limits and bundled Java compatibility apply.
