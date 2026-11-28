# Finds the Android TV on the LAN (its IP changes on reboot) and runs `adb connect`.
# Usage: .\scripts\tv-connect.ps1 [-Subnet 192.168.1] [-Port 5555]
param([string]$Subnet = "192.168.1", [int]$Port = 5555)

$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
$found = $null

# 1) mDNS: ADB advertises itself. Skip emulator ranges (10.0.2.x).
$m = & $adb mdns services 2>$null | Select-String "(\d+\.\d+\.\d+\.\d+):$Port" |
    ForEach-Object { $_.Matches[0].Groups[1].Value } | Where-Object { $_ -notlike "10.0.2.*" } | Select-Object -First 1
if ($m) { $found = $m }

# 2) Fallback: parallel TCP scan of the subnet for the ADB port.
if (-not $found) {
    $tasks = 1..254 | ForEach-Object {
        $c = New-Object Net.Sockets.TcpClient
        @{ Ip = "$Subnet.$_"; Client = $c; Task = $c.ConnectAsync("$Subnet.$_", $Port) }
    }
    Start-Sleep -Milliseconds 1500
    $hit = $tasks | Where-Object { $_.Task.Status -eq "RanToCompletion" -and $_.Client.Connected } | Select-Object -First 1
    $tasks | ForEach-Object { $_.Client.Dispose() }
    if ($hit) { $found = $hit.Ip }
}

if (-not $found) { Write-Error "No ADB listener found on $Subnet.0/24:$Port. Is USB/network debugging on?"; exit 1 }
Write-Host "TV at $found"
& $adb connect "${found}:$Port"
& $adb devices
