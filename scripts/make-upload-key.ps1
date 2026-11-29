# Creates the TypeLantern upload key (used to sign the GitHub APK and the AAB you upload to Google Play)
# and writes keystore.properties so local release builds are signed. Run it once, from the repo root:
#   .\scripts\make-upload-key.ps1
# Both files are gitignored. BACK UP the .jks file and the password somewhere safe (a password manager):
# without them you cannot ship updates to the GitHub APK, and Play needs an upload-key reset.
param(
    [string]$KeystorePath = "$HOME\.android\typelantern-upload.jks",
    [string]$Alias = "typelantern"
)
$ErrorActionPreference = "Stop"

$keytool = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME "bin\keytool.exe" } else { "keytool" }
if (Test-Path $KeystorePath) { throw "$KeystorePath already exists. Delete it first or pass -KeystorePath." }

$secure = Read-Host "Choose a keystore password (at least 8 characters)" -AsSecureString
$plain = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure))
if ($plain.Length -lt 8) { throw "Password too short." }
$name = Read-Host "Your name or organisation for the certificate (e.g. Jane Doe)"

New-Item -ItemType Directory -Force (Split-Path $KeystorePath) | Out-Null
& $keytool -genkeypair -v -keystore $KeystorePath -alias $Alias -keyalg RSA -keysize 4096 -validity 10000 `
    -storetype PKCS12 -storepass $plain -keypass $plain -dname "CN=$name, O=TypeLantern"
if ($LASTEXITCODE -ne 0) { throw "keytool failed." }

$props = @"
storeFile=$($KeystorePath -replace '\\', '/')
storePassword=$plain
keyAlias=$Alias
keyPassword=$plain
"@
Set-Content -Path (Join-Path $PSScriptRoot "..\keystore.properties") -Value $props -Encoding ascii
Write-Host "`nCreated $KeystorePath and keystore.properties. Back up the .jks file and the password now."
Write-Host "For GitHub releases, see docs/RELEASING.md (scripts\keystore-to-secret.ps1 copies the key as base64)."
