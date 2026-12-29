$ErrorActionPreference = 'Stop'
$trigger = New-ScheduledTaskTrigger -AtStartup
$settings = New-ScheduledTaskSettingsSet -ExecutionTimeLimit ([TimeSpan]::Zero) -RestartCount 10 -RestartInterval (New-TimeSpan -Minutes 1)
$principal = New-ScheduledTaskPrincipal -UserId 'S-1-5-19' -LogonType ServiceAccount
$config = Join-Path (Split-Path $PSScriptRoot) 'config'
icacls.exe $PSScriptRoot /grant '*S-1-5-19:(OI)(CI)RX'
if ($LASTEXITCODE) { throw 'Cannot grant access to app.' }
icacls.exe $config /grant '*S-1-5-19:RX'
if ($LASTEXITCODE) { throw 'Cannot grant access to config.' }
foreach ($file in 'rtc.env','Caddyfile','boot-background.webp') {
    $path = Join-Path $config $file
    if (Test-Path -LiteralPath $path) {
        icacls.exe $path /grant '*S-1-5-19:R'
        if ($LASTEXITCODE) { throw "Cannot grant read access to $file." }
    }
}
$state = Join-Path $config 'web-state'
New-Item -ItemType Directory -Path $state -Force | Out-Null
icacls.exe $state /grant '*S-1-5-19:(OI)(CI)M'
if ($LASTEXITCODE) { throw 'Cannot grant access to Caddy storage.' }
foreach ($part in 'Api','Web') {
    $argsText = "-NoProfile -NonInteractive -ExecutionPolicy RemoteSigned -File `"$PSScriptRoot\Start.ps1`" -Component $part"
    $action = New-ScheduledTaskAction -Execute 'powershell.exe' -Argument $argsText -WorkingDirectory $PSScriptRoot
    Register-ScheduledTask -TaskName "RTC-$part" -Trigger $trigger -Settings $settings -Action $action -Principal $principal -Force
    Start-ScheduledTask -TaskName "RTC-$part"
}
