param([Parameter(Mandatory)][ValidateSet('Web','Api')][string]$Component)
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
if ($Component -eq 'Web') {
    $env:APPDATA = Join-Path (Split-Path $PSScriptRoot) 'config\web-state'
    .\caddy.exe run --config ..\config\Caddyfile --adapter caddyfile
} else {
    foreach ($line in (Get-Content -LiteralPath ..\config\rtc.env -Encoding UTF8)) {
        if ($line -match '^([A-Z_]+)=(.+)$') {
            [Environment]::SetEnvironmentVariable($Matches[1], $Matches[2], 'Process')
        }
    }
    if (!$env:DB_PASSWORD -or $env:JWT_SECRET.Length -lt 32 -or !$env:COLLAB_ALLOWED_ORIGINS) {
        throw 'Missing server credentials or origin.'
    }
    java '-Duser.timezone=Asia/Shanghai' -jar rtc.jar
}
exit $LASTEXITCODE
