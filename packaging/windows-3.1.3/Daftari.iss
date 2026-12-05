[Setup]
AppId=Daftari.Desktop.Inno
AppName=Daftari
AppVersion=3.1.3
DefaultDirName={localappdata}\Programs\Daftari
DefaultGroupName=Daftari
DisableDirPage=no
DisableProgramGroupPage=yes
PrivilegesRequired=lowest
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
OutputDir=output
OutputBaseFilename=Daftari-Setup-3.1.3-x64
Compression=lzma2
SolidCompression=yes
SetupIconFile=build\Daftari.ico
UninstallDisplayIcon={app}\Daftari.exe
CloseApplications=yes
RestartApplications=no
WizardStyle=modern

[Files]
Source: "build\image\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{group}\Daftari"; Filename: "{app}\Daftari.exe"; WorkingDir: "{app}"
Name: "{userdesktop}\Daftari"; Filename: "{app}\Daftari.exe"; WorkingDir: "{app}"

[Run]
Filename: "{app}\Daftari.exe"; Description: "Launch Daftari"; Flags: nowait postinstall skipifsilent
