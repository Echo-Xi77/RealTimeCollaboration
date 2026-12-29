param(
    [string]$PublicUrl = 'https://echoxun.dpdns.org'
)
$ErrorActionPreference = 'Continue'

Write-Host '== Local ports =='
foreach ($port in 3306, 8080, 9092) {
    $result = Test-NetConnection 127.0.0.1 -Port $port -WarningAction SilentlyContinue
    [pscustomobject]@{ Port = $port; TcpTestSucceeded = $result.TcpTestSucceeded }
}

Write-Host '== Java / MySQL / Kafka memory =='
Get-Process java, mysqld, kafka -ErrorAction SilentlyContinue |
    Select-Object ProcessName, Id, @{Name='WorkingSetMB'; Expression = { [math]::Round($_.WorkingSet64 / 1MB, 1) }}, CPU |
    Format-Table -AutoSize

Write-Host '== Local API timing =='
foreach ($url in 'http://127.0.0.1:8080/api/auth/captcha', 'http://127.0.0.1:8080/api/auth/info') {
    & curl.exe -sS -o NUL -w "$url code=%{http_code} ttfb=%{time_starttransfer}s total=%{time_total}s`n" --max-time 15 $url
}

Write-Host '== Public timing =='
foreach ($url in "$PublicUrl/", "$PublicUrl/api/auth/captcha") {
    & curl.exe -k -sS -o NUL -w "$url code=%{http_code} ttfb=%{time_starttransfer}s total=%{time_total}s`n" --max-time 20 $url
}

Write-Host '== Memory summary =='
Get-CimInstance Win32_OperatingSystem |
    Select-Object @{Name='TotalMemoryMB'; Expression = { [math]::Round($_.TotalVisibleMemorySize / 1024, 0) }},
                  @{Name='FreeMemoryMB'; Expression = { [math]::Round($_.FreePhysicalMemory / 1024, 0) }},
                  @{Name='FreeVirtualMemoryMB'; Expression = { [math]::Round($_.FreeVirtualMemory / 1024, 0) }} |
    Format-List
