; The setup wizard for Windows, made with Inno Setup 6.3 or newer (https://jrsoftware.org/isinfo.php).
; packaging/windows/build.ps1 calls it, after packaging/bundle.sh.

#define Repo "https://github.com/janvanwassenhove/scrum"

[Setup]
; Never change the AppId: an upgrade is recognised by it.
AppId={{7B0D1D0E-5C35-4B7C-9C62-2E4B6C1F5A21}
AppName=SCRUM
AppVersion={#AppVersion}
AppVerName=SCRUM {#AppVersion}
AppPublisher=Jan Van Wassenhove
AppPublisherURL={#Repo}
AppSupportURL={#Repo}/issues
AppUpdatesURL={#Repo}/releases
VersionInfoVersion={#NumericVersion}
LicenseFile={#Sdk}\LICENSE
; "Only for me" needs no administrator rights and uses the same folder as install.ps1.
DefaultDirName={autopf}\SCRUM
DefaultGroupName=SCRUM
DisableProgramGroupPage=yes
PrivilegesRequired=lowest
PrivilegesRequiredOverridesAllowed=dialog commandline
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
ChangesEnvironment=yes
ChangesAssociations=yes
WizardStyle=modern
SetupIconFile=scrum.ico
UninstallDisplayIcon={app}\scrum.ico
Compression=lzma2/max
SolidCompression=yes
OutputDir={#Output}
OutputBaseFilename=scrum-setup-windows-x64

[Languages]
Name: "en"; MessagesFile: "compiler:Default.isl"
Name: "nl"; MessagesFile: "compiler:Languages\Dutch.isl"
Name: "fr"; MessagesFile: "compiler:Languages\French.isl"
Name: "de"; MessagesFile: "compiler:Languages\German.isl"

[CustomMessages]
en.AddPath=Add the scrum command to the PATH
nl.AddPath=Voeg het commando scrum toe aan het PATH
fr.AddPath=Ajouter la commande scrum au PATH
de.AddPath=Den Befehl scrum zum PATH hinzufügen
en.OpenFiles=Run .scrum files with a double click
nl.OpenFiles=Voer .scrum-bestanden uit met een dubbelklik
fr.OpenFiles=Exécuter les fichiers .scrum avec un double-clic
de.OpenFiles=.scrum-Dateien mit einem Doppelklick ausführen
en.ChooseAI=Choose which AI may write code (optional)
nl.ChooseAI=Kies welke AI code mag schrijven (niet verplicht)
fr.ChooseAI=Choisir quelle IA peut écrire du code (facultatif)
de.ChooseAI=Wählen, welche KI Code schreiben darf (optional)
en.Examples=SCRUM examples
nl.Examples=SCRUM-voorbeelden
fr.Examples=Exemples SCRUM
de.Examples=SCRUM-Beispiele
en.NotEmpty=This folder is not empty and is not a SCRUM installation. Choose another folder.
nl.NotEmpty=Deze map is niet leeg en is geen SCRUM-installatie. Kies een andere map.
fr.NotEmpty=Ce dossier n'est pas vide et ne contient pas SCRUM. Choisissez un autre dossier.
de.NotEmpty=Dieser Ordner ist nicht leer und enthält kein SCRUM. Wählen Sie einen anderen Ordner.

[Tasks]
Name: "path"; Description: "{cm:AddPath}"
Name: "open"; Description: "{cm:OpenFiles}"

[InstallDelete]
; An upgrade replaces what the SDK put there. Everything else in the folder stays. PrepareToInstall checks the folder first.
Type: filesandordirs; Name: "{app}\bin"
Type: filesandordirs; Name: "{app}\lib"
Type: filesandordirs; Name: "{app}\runtime"
Type: filesandordirs; Name: "{app}\examples"
Type: filesandordirs; Name: "{app}\docs"
Type: filesandordirs; Name: "{app}\installers"

[Files]
; Without "installers": this installation is changed with this wizard and removed in "Installed apps".
Source: "{#Sdk}\*"; DestDir: "{app}"; Excludes: "\installers"; Flags: ignoreversion recursesubdirs createallsubdirs
Source: "scrum.ico"; DestDir: "{app}"; Flags: ignoreversion

[Icons]
Name: "{group}\{cm:Examples}"; Filename: "{app}\examples"
Name: "{group}\{cm:ChooseAI}"; Filename: "{cmd}"; Parameters: "/d /s /c """"{app}\bin\scrum.bat"" --setup & pause"""; IconFilename: "{app}\scrum.ico"

[Registry]
Root: HKA; Subkey: "Software\Classes\.scrum"; ValueType: string; ValueData: "SCRUM.Program"; Flags: uninsdeletevalue; Tasks: open
Root: HKA; Subkey: "Software\Classes\.scrum\OpenWithProgids"; ValueType: string; ValueName: "SCRUM.Program"; Flags: uninsdeletevalue; Tasks: open
Root: HKA; Subkey: "Software\Classes\SCRUM.Program"; ValueType: string; ValueData: "SCRUM program"; Flags: uninsdeletekey; Tasks: open
Root: HKA; Subkey: "Software\Classes\SCRUM.Program\DefaultIcon"; ValueType: string; ValueData: "{app}\scrum.ico"; Tasks: open
; "pause" keeps the window open, so that the answer can be read.
Root: HKA; Subkey: "Software\Classes\SCRUM.Program\shell\open\command"; ValueType: string; ValueData: """{cmd}"" /d /s /c """"{app}\bin\scrum.bat"" ""%1"" & pause"""; Tasks: open
Root: HKA; Subkey: "Software\Classes\SCRUM.Program\shell\edit\command"; ValueType: string; ValueData: """{win}\notepad.exe"" ""%1"""; Tasks: open

[Run]
Filename: "{cmd}"; Parameters: "/d /s /c """"{app}\bin\scrum.bat"" --setup & pause"""; Description: "{cm:ChooseAI}"; Flags: postinstall nowait skipifsilent unchecked

[Code]
function PathKey: String;
begin
  if IsAdminInstallMode then
    Result := 'SYSTEM\CurrentControlSet\Control\Session Manager\Environment'
  else
    Result := 'Environment';
end;

function TrimSemicolon(Entry: String): String;
begin
  Result := Entry;
  if (Result <> '') and (Result[Length(Result)] = ';') then
    Delete(Result, Length(Result), 1);
end;

{ Works on the raw value, so that entries such as %USERPROFILE%\bin stay as they are. }
procedure ChangePath(Bin: String; Add: Boolean);
var
  Old, Rest, Entry, New: String;
  P: Integer;
begin
  Old := '';
  if not RegQueryStringValue(HKA, PathKey, 'Path', Old) and RegValueExists(HKA, PathKey, 'Path') then
  begin
    Log('The PATH cannot be read, so it stays as it is.');
    exit;
  end;
  Rest := Old;
  New := '';
  while Rest <> '' do
  begin
    P := Pos(';', Rest);
    if P = 0 then P := Length(Rest);
    Entry := Copy(Rest, 1, P);
    Delete(Rest, 1, P);
    { Everything else stays exactly as it is, also an empty entry. }
    if CompareText(RemoveBackslashUnlessRoot(TrimSemicolon(Entry)), Bin) <> 0 then
      New := New + Entry;
  end;
  if Add then
  begin
    if New <> '' then New := ';' + New;
    New := Bin + New;
  end;
  if New <> Old then
    if not RegWriteExpandStringValue(HKA, PathKey, 'Path', New) then
      Log('The PATH cannot be changed.');
end;

function PrepareToInstall(var NeedsRestart: Boolean): String;
var
  Found: TFindRec;
  Empty: Boolean;
begin
  Result := '';
  Empty := True;
  if FindFirst(ExpandConstant('{app}\*'), Found) then
  try
    repeat
      if (Found.Name <> '.') and (Found.Name <> '..') then Empty := False;
    until not FindNext(Found);
  finally
    FindClose(Found);
  end;
  if not Empty and not FileExists(ExpandConstant('{app}\lib\scrum.jar')) then
    Result := CustomMessage('NotEmpty');
end;

procedure CurStepChanged(CurStep: TSetupStep);
begin
  if CurStep = ssPostInstall then
    ChangePath(ExpandConstant('{app}\bin'), WizardIsTaskSelected('path'));
end;

procedure CurUninstallStepChanged(CurUninstallStep: TUninstallStep);
begin
  if CurUninstallStep = usUninstall then
    ChangePath(ExpandConstant('{app}\bin'), False);
end;
