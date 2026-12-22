#define AppVersion "0.1.0"
[Setup]
AppId={{2E3F9826-B62D-4D57-90E7-E1830E0EF7AF}
AppName=Controle dos Pais
AppVersion={#AppVersion}
AppPublisher=Edson Meira
DefaultDirName={localappdata}\Programs\Controle dos Pais
DefaultGroupName=Controle dos Pais
DisableProgramGroupPage=yes
PrivilegesRequired=lowest
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
MinVersion=10.0
OutputDir=..\artifacts
OutputBaseFilename=Controle-dos-Pais-Windows-v{#AppVersion}-Setup
SetupIconFile=..\artifacts\controle.ico
UninstallDisplayIcon={app}\ControleDosPais.exe
Compression=lzma2
SolidCompression=yes
WizardStyle=modern
CloseApplications=yes
[Languages]
Name: "brazilian"; MessagesFile: "compiler:Languages\BrazilianPortuguese.isl"
[Tasks]
Name: "desktopicon"; Description: "Criar atalho na área de trabalho"; GroupDescription: "Atalhos:"
[Files]
Source: "..\artifacts\publish\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs
Source: "..\artifacts\MicrosoftEdgeWebview2Setup.exe"; DestDir: "{tmp}"; Flags: deleteafterinstall; Check: NeedsWebView
[Icons]
Name: "{userprograms}\Controle dos Pais"; Filename: "{app}\ControleDosPais.exe"
Name: "{userdesktop}\Controle dos Pais"; Filename: "{app}\ControleDosPais.exe"; Tasks: desktopicon
[Run]
Filename: "{tmp}\MicrosoftEdgeWebview2Setup.exe"; Parameters: "/silent /install"; StatusMsg: "Instalando Microsoft WebView2..."; Flags: waituntilterminated; Check: NeedsWebView
Filename: "{app}\ControleDosPais.exe"; Description: "Abrir Controle dos Pais"; Flags: nowait postinstall skipifsilent
[Code]
function NeedsWebView(): Boolean;
var Version: String;
begin
  Result := True;
  if RegQueryStringValue(HKLM32, 'SOFTWARE\Microsoft\EdgeUpdate\Clients\{F3017226-FE2A-4295-8BDF-00C3A9A7E4C5}', 'pv', Version) then
    if (Version <> '') and (Version <> '0.0.0.0') then Result := False;
  if RegQueryStringValue(HKCU, 'SOFTWARE\Microsoft\EdgeUpdate\Clients\{F3017226-FE2A-4295-8BDF-00C3A9A7E4C5}', 'pv', Version) then
    if (Version <> '') and (Version <> '0.0.0.0') then Result := False;
end;

function InitializeSetup(): Boolean;
var Release: Cardinal;
begin
  Result := RegQueryDWordValue(HKLM, 'SOFTWARE\Microsoft\NET Framework Setup\NDP\v4\Full', 'Release', Release) and (Release >= 528040);
  if not Result then
    MsgBox('É necessário o Microsoft .NET Framework 4.8 ou superior. Instale pela Microsoft e execute novamente o instalador.', mbError, MB_OK);
end;
