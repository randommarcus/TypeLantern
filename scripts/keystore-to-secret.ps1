# Copies the upload keystore to the clipboard as base64, ready to paste into the TL_KEYSTORE_BASE64
# GitHub secret (repo Settings > Secrets and variables > Actions). See docs/RELEASING.md.
param([string]$KeystorePath = "$HOME\.android\typelantern-upload.jks")
$ErrorActionPreference = "Stop"
[Convert]::ToBase64String([IO.File]::ReadAllBytes($KeystorePath)) | Set-Clipboard
Write-Host "Keystore copied to the clipboard as base64. Paste it into the TL_KEYSTORE_BASE64 secret, then clear the clipboard."
