#Requires -Version 7.2
# Author: D. Refresh the local sample profile, goals and records while Start-Local is running.
[CmdletBinding(SupportsShouldProcess)]
param()
$ErrorActionPreference = 'Stop'
$tools = Join-Path $PSScriptRoot '../.tools'
$secrets = Join-Path $tools 'daywell-local/secrets.xml'
$dll = Join-Path $PSScriptRoot 'DayWell.Api/bin/Debug/net10.0/DayWell.Api.dll'
$ports = [Net.NetworkInformation.IPGlobalProperties]::GetIPGlobalProperties().GetActiveTcpListeners().Port
if (!(Test-Path -LiteralPath $secrets) -or !(Test-Path -LiteralPath $dll) -or
    13306 -notin $ports -or 5080 -notin $ports) {
    throw 'Start the local backend with backend/Start-Local.ps1 first and wait for DayWell ready.'
}
if (!$PSCmdlet.ShouldProcess('demo@daywell.com (local)', 'Replace profile, goals and all sleep/exercise records')) {
    return
}
$keys = Import-Clixml -LiteralPath $secrets
if ($keys.SkipDemoSeed) { throw 'Demo data is disabled for this local database.' }
$dotnet = Join-Path $tools 'dotnet/dotnet.exe'
if (!(Test-Path -LiteralPath $dotnet)) { $dotnet = 'dotnet' }
$previous = $env:ConnectionStrings__DayWell
try {
    $password = [Net.NetworkCredential]::new('', $keys['db']).Password
    $env:ConnectionStrings__DayWell = "Server=127.0.0.1;Port=13306;Database=daywell;User ID=daywell;Password=$password;SslMode=Required"
    $result = & $dotnet $dll --init --reset-local-demo
    if ($LASTEXITCODE -or !($result -match 'Local demo ready:')) {
        throw 'Demo reset failed. Check the account and restart Start-Local.ps1 from the demo-data branch.'
    }
    $result
} finally {
    $env:ConnectionStrings__DayWell = $previous
}
