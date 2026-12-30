$ErrorActionPreference = 'Stop'
$mysql = 'D:\MySQL\bin\mysql.exe'
$sqlDir = Join-Path (Split-Path -Parent $PSScriptRoot) 'backend\sql'
$db = 'ry-vue'
$user = 'root'

$password = $env:MYSQL_ROOT_PASSWORD
if ([string]::IsNullOrEmpty($password)) {
    $secure = Read-Host '请输入 MySQL root 密码' -AsSecureString
    $bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
    $password = [Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
}

$env:MYSQL_PWD = $password
try {
    & $mysql '--default-character-set=utf8mb4' "--user=$user" -e "CREATE DATABASE IF NOT EXISTS ``$db`` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;"
    if ($LASTEXITCODE -ne 0) { throw '创建数据库失败' }

    Get-ChildItem $sqlDir -Filter *.sql | Sort-Object Name | ForEach-Object {
        Write-Output ('导入 ' + $_.Name)
        $process = Start-Process -FilePath $mysql -ArgumentList @('--default-character-set=utf8mb4', "--user=$user", $db) -RedirectStandardInput $_.FullName -NoNewWindow -PassThru -Wait
        if ($process.ExitCode -ne 0) { throw ('导入失败: ' + $_.Name) }
    }
    Write-Output '数据库初始化完成'
} finally {
    Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
}
