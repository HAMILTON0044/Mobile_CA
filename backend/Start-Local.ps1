# Authors: A, D. PowerShell 7. Dedicated local database, independent of the MySQL service.
param([switch]$Test, [switch]$ShowAccounts, [switch]$Stop, [switch]$TestData)
#Requires -Version 7.2
$ErrorActionPreference = 'Stop'
$tools = Join-Path $PSScriptRoot '../.tools'
$local = Join-Path $tools $(if ($Test -or $TestData) { 'daywell-tests' } else { 'daywell-local' })
$accounts = if ($Test -or $TestData) { @('alice', 'bob') } else { @('bob') }
$data = Join-Path $local 'data'
$project = Join-Path $PSScriptRoot 'DayWell.Api'
$secrets = Join-Path $local 'secrets.xml'
$port = 13306
$base = 'http://127.0.0.1:5080'
$stopFile = Join-Path $local 'stop'
$demoPassword = 'DayWell@2026' # Public, fictional data only. Never used by the API for authentication.
if ($Stop) {
    New-Item -ItemType File -Force $stopFile | Out-Null
    return
}

function New-DayWellSecret {
    [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
}
function Get-DayWellSecret($name) {
    [Net.NetworkCredential]::new('', $keys[$name]).Password
}

New-Item -ItemType Directory -Force $local | Out-Null
if (!(Test-Path $secrets)) {
    if (Test-Path $data) { throw 'Database exists without its local credentials.' }
    $keys = @{}
    foreach ($name in @('root','db','jwt') + $accounts) {
        $keys[$name] = ConvertTo-SecureString (New-DayWellSecret) -AsPlainText -Force
    }
    $keys | Export-Clixml $secrets
}
$keys = Import-Clixml $secrets
if ($ShowAccounts) {
    if (!$Test -and !$TestData -and !$keys.SkipDemoSeed) {
        Write-Host "demo@daywell.com  $demoPassword (local sample account)"
    }
    foreach ($name in $accounts) {
        if ($keys.ContainsKey($name)) { Write-Host "$name@example.com  $(Get-DayWellSecret $name)" }
    }
    return
}

if (Test-Path "$tools/dotnet/dotnet.exe") {
    $env:DOTNET_ROOT = (Resolve-Path "$tools/dotnet").Path
    $env:PATH = "$env:DOTNET_ROOT;$env:PATH"
    $env:DOTNET_CLI_HOME = (Resolve-Path $tools).Path
    $env:NUGET_PACKAGES = Join-Path $env:DOTNET_CLI_HOME 'packages'
}
dotnet build $project
if ($LASTEXITCODE) { throw 'API build failed.' }
$dll = Join-Path $project 'bin/Debug/net10.0/DayWell.Api.dll'
$mysql = (Get-Command mysqld.exe).Source
$admin = (Get-Command mysqladmin.exe).Source
$init = Join-Path $local 'bootstrap.sql'
foreach ($p in $port,5080) {
    if ($p -in [Net.NetworkInformation.IPGlobalProperties]::GetIPGlobalProperties().GetActiveTcpListeners().Port) {
        throw "Port $p is in use."
    }
}
$api = $null
$server = $null
try {
    if (Test-Path $stopFile) { Remove-Item -LiteralPath $stopFile }
    if (!(Test-Path "$data/mysql")) {
        & $mysql --no-defaults --initialize-insecure "--datadir=$data" --console
        if ($LASTEXITCODE) { throw 'MySQL initialization failed.' }
    }
    # Each statement must fit on one line for mysqld --init-file.
    @"
ALTER USER 'root'@'localhost' IDENTIFIED BY '$(Get-DayWellSecret root)';
CREATE DATABASE IF NOT EXISTS daywell CHARACTER SET utf8mb4;
CREATE USER IF NOT EXISTS 'daywell'@'localhost' IDENTIFIED BY '$(Get-DayWellSecret db)';
GRANT CREATE, REFERENCES, SELECT, INSERT, UPDATE, DELETE, INDEX ON daywell.* TO 'daywell'@'localhost';
"@ | Set-Content $init -Encoding utf8NoBOM
    $server = Start-Process $mysql -PassThru -WindowStyle Hidden -ArgumentList @(
        '--no-defaults', "--datadir=""$data""", "--port=$port", '--mysqlx=OFF',
        '--bind-address=127.0.0.1', "--init-file=""$init""", '--secure-file-priv=NULL'
    )
    $deadline = [datetime]::Now.AddSeconds(45)
    $env:MYSQL_PWD = Get-DayWellSecret root
    do {
        Start-Sleep -Milliseconds 400
        if ($server.HasExited -or [datetime]::Now -gt $deadline) { throw "Check MySQL error log under $data." }
        & $admin --no-defaults '--host=127.0.0.1' "-P$port" -uroot status 2>$null | Out-Null
    } while ($LASTEXITCODE)
    Remove-Item Env:MYSQL_PWD
    Remove-Item -LiteralPath $init
    $env:ConnectionStrings__DayWell = "Server=127.0.0.1;Port=$port;Database=daywell;User ID=daywell;Password=$(Get-DayWellSecret db);SslMode=Required"
    Remove-Item Env:Demo__alice,Env:Demo__bob -ErrorAction SilentlyContinue
    if (!$keys.SkipDemoSeed) {
        if ($Test -or $TestData) { $env:Demo__alice = Get-DayWellSecret alice }
        $env:Demo__bob = Get-DayWellSecret bob
    }
    if (!$Test -and !$TestData -and !$keys.SkipDemoSeed) {
        $env:Demo__localPassword = $demoPassword
        try { dotnet $dll --init --seed-local-demo }
        finally { Remove-Item Env:Demo__localPassword -ErrorAction SilentlyContinue }
    } else {
        dotnet $dll --init
    }
    if ($LASTEXITCODE) { throw 'Auth schema initialization failed.' }
    $env:Jwt__Key = Get-DayWellSecret jwt
    # The loopback demo can label the exact field. Shared deployments default to generic errors.
    $env:Auth__DetailedErrors = 'true'
    Remove-Item Env:Demo__alice,Env:Demo__bob -ErrorAction SilentlyContinue
    $api = Start-Process dotnet -ArgumentList """$dll"" --urls $base" -PassThru -WindowStyle Hidden -WorkingDirectory $project -RedirectStandardOutput "$local/api.log" -RedirectStandardError "$local/api-error.log"
    $deadline = [datetime]::Now.AddSeconds(20)
    do {
        Start-Sleep -Milliseconds 300
        if ($api.HasExited -or [datetime]::Now -gt $deadline) { throw "Check API logs under $local." }
        try { $ready = (Invoke-WebRequest "$base/api/v1/auth/me" -SkipHttpErrorCheck).StatusCode -eq 401 }
        catch { $ready = $false }
    } until ($ready)
    Write-Host "DayWell ready at $base/api/v1/ (Ctrl+C to stop)."
    if ($Test) {
        & "$PSScriptRoot/Test-Auth.ps1" -Base $base -Alice (Get-DayWellSecret alice) -Bob (Get-DayWellSecret bob)
    } else {
        # Android Studio can install its SDK on a different drive.
        $adb = (Get-Command adb.exe -ErrorAction SilentlyContinue).Source
        foreach ($sdk in $env:ANDROID_HOME, $env:ANDROID_SDK_ROOT, "$HOME\AppData\Local\Android\Sdk") {
            if ($sdk -and (Test-Path -LiteralPath "$sdk\platform-tools\adb.exe")) {
                $adb = "$sdk\platform-tools\adb.exe"
                break
            }
        }
        while (!$api.HasExited -and !(Test-Path $stopFile)) {
            if (!$TestData -and $adb) {
                foreach ($line in (& $adb devices)) {
                    if ($line -match '^(emulator-\d+)\s+device$') {
                        $device = $Matches[1]
                        if (!(& $adb -s $device reverse --list | Select-String ' tcp:5080 ')) {
                            & $adb -s $device reverse --no-rebind tcp:5080 tcp:5080
                        }
                    }
                }
            }
            Start-Sleep -Seconds 3
        }
    }
} finally {
    if ($api -and !$api.HasExited) { $api.Kill(); $api.WaitForExit() }
    if ($server -and !$server.HasExited) {
        $env:MYSQL_PWD = Get-DayWellSecret root
        & $admin --no-defaults '--host=127.0.0.1' "-P$port" -uroot shutdown
    }
    Remove-Item Env:MYSQL_PWD,Env:Jwt__Key,Env:Auth__DetailedErrors,Env:ConnectionStrings__DayWell,Env:Demo__alice,Env:Demo__bob -ErrorAction SilentlyContinue
    if (Test-Path $init) { Remove-Item -LiteralPath $init }
}
