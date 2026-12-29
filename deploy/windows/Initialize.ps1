param(
    [Parameter(Mandatory)][ValidateSet('fresh','restore')][string]$Mode,
    [string]$Domain = 'echoxun.dpdns.org'
)
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
foreach ($line in (Get-Content SHA256SUMS)) {
    $digest, $file = $line -split '  ', 2
    if ((Get-FileHash -LiteralPath $file -Algorithm SHA256).Hash -ne $digest) {
        throw "Package checksum mismatch: $file"
    }
}
if (Test-Path ..\config) { throw 'Configuration already exists. Keep it when upgrading.' }
$staging = Join-Path (Split-Path $PSScriptRoot) ('init-' + [Guid]::NewGuid())
New-Item -ItemType Directory -Path $staging | Out-Null
$sid = [System.Security.Principal.WindowsIdentity]::GetCurrent().User.Value
icacls.exe $staging /inheritance:r /grant:r "*${sid}:(OI)(CI)F" '*S-1-5-18:(OI)(CI)F' '*S-1-5-32-544:(OI)(CI)F'
if ($LASTEXITCODE) { throw 'Failed to protect configuration directory.' }
java -cp jbcrypt.jar Setup.java $Mode $Domain "$staging\config"
if ($LASTEXITCODE) { throw 'Java configuration failed. Check JDK 17 and domain.' }
.\caddy.exe validate --config "$staging\config\Caddyfile" --adapter caddyfile
if ($LASTEXITCODE) { throw 'Invalid Caddy configuration.' }
Move-Item -LiteralPath "$staging\config" -Destination ..\config
Remove-Item -LiteralPath $staging
Write-Host 'Configuration ready. Continue with the database steps in README.md.'
