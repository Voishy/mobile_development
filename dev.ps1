<#
.SYNOPSIS
Builds the app, installs it on the connected phone, starts it and shows the phone.
.EXAMPLE
./dev.ps1 offline
./dev.ps1 online -NoMirror
#>
param(
    [Parameter(Mandatory)][ValidateSet('offline', 'online')][string]$Mode,
    [switch]$NoMirror
)

$phones = @(adb devices | Select-Object -Skip 1 | Where-Object { $_ -match '\S' })
if ($phones.Count -ne 1) {
    Write-Error "Found $($phones.Count) phones. Connect exactly one with USB debugging on."
    exit 1
}
if ($phones[0] -notmatch '\tdevice$') {
    Write-Error "The phone is not ready: $($phones[0]). Unlock it and allow USB debugging."
    exit 1
}

$flavor = $Mode.Substring(0, 1).ToUpper() + $Mode.Substring(1)
& "$PSScriptRoot/gradlew.bat" -p $PSScriptRoot "install${flavor}Debug" '-Pvoishy.server=http://localhost:8000'
if ($LASTEXITCODE) { exit $LASTEXITCODE }

$app = 'com.capstonebangkit.voishy'
$id = $app
if ($Mode -eq 'online') {
    $id = "$app.online"
    # The phone reaches the server on this laptop as http://localhost:8000.
    adb reverse tcp:8000 tcp:8000 | Out-Null
}
adb shell am start -n "$id/$app.MainActivity"
if (-not $NoMirror) { scrcpy --window-title "Voishy $Mode" --stay-awake }
