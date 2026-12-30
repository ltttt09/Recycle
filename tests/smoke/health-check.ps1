$ErrorActionPreference = 'Stop'

$checks = @(
    @{ Name = 'backend'; Url = 'http://localhost:8080/business/health'; Expect = 'ruoyi-business ok' },
    @{ Name = 'frontend'; Url = 'http://127.0.0.1:80/'; Expect = '' },
    @{ Name = 'ai'; Url = 'http://localhost:8000/health'; Expect = 'recycle-ai' }
)

$failed = 0
foreach ($check in $checks) {
    try {
        $response = Invoke-WebRequest -Uri $check.Url -UseBasicParsing -TimeoutSec 5
        $ok = ($response.StatusCode -eq 200) -and ($check.Expect -eq '' -or $response.Content -like "*$($check.Expect)*")
        if ($ok) {
            Write-Output ("[PASS] " + $check.Name + " " + $check.Url)
        } else {
            Write-Output ("[FAIL] " + $check.Name + " " + $check.Url + " status=" + $response.StatusCode)
            $failed++
        }
    } catch {
        Write-Output ("[FAIL] " + $check.Name + " " + $check.Url + " " + $_.Exception.Message)
        $failed++
    }
}

if ($failed -gt 0) {
    exit 1
}
Write-Output 'all checks passed'
