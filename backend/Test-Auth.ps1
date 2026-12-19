# Author: A. Run via Start-Local.ps1 -Test.
param([string]$Base, [string]$Alice, [string]$Bob)
$ErrorActionPreference = 'Stop'
function Invoke-AuthCheck($route, $expected, $token = '', $email = '', $password = '') {
    $params = @{
        Uri = "$Base/api/v1/auth/$route"
        Method = if ($route -eq 'me') { 'GET' } else { 'POST' }
        SkipHttpErrorCheck = $true
    }
    if ($token) { $params.Headers = @{ Authorization = "Bearer $token" } }
    if ($route -in 'login','register') {
        $params.ContentType = 'application/json'
        $params.Body = @{ email = $email; password = $password } | ConvertTo-Json
    }
    $response = Invoke-WebRequest @params
    if ($response.StatusCode -ne $expected) { throw "$route expected $expected, got $($response.StatusCode)" }
    Write-Host "PASS $route $expected"
    if ($response.Content) {
        $json = $response.Content | ConvertFrom-Json
        if ($expected -ge 400 -and !($json.code -and $json.detail -and $json.traceId)) { throw 'Invalid error format.' }
        return $json
    }
}
$null = Invoke-AuthCheck me 401
$address = "test+$([guid]::NewGuid())@demo.example.com"
foreach ($bad in 'missing-at', 'a@local', 'a..b@example.com', 'a@-demo.com', "a@example.com`nextra") {
    if ((Invoke-AuthCheck register 400 '' $bad $Alice).code -ne 'invalid_email') { throw 'Invalid address accepted.' }
}
if ((Invoke-AuthCheck login 401 '' $address $Alice).code -ne 'unknown_email') { throw 'Unknown email not identified.' }
$null = Invoke-AuthCheck register 400 '' $address 'short'
$newUser = Invoke-AuthCheck register 200 '' $address $Alice
$null = Invoke-AuthCheck register 409 '' $address $Bob
$null = Invoke-AuthCheck me 200 $newUser.accessToken
$null = Invoke-AuthCheck logout 204 $newUser.accessToken
$again = Invoke-AuthCheck login 200 '' $address $Alice
$null = Invoke-AuthCheck logout 204 $again.accessToken
$null = Invoke-AuthCheck login 400
if ((Invoke-AuthCheck login 401 '' 'alice@example.com' 'incorrect').code -ne 'wrong_password') { throw 'Wrong password not identified.' }
$a = Invoke-AuthCheck login 200 '' ' Alice@example.com ' $Alice
$b = Invoke-AuthCheck login 200 '' 'bob@example.com' $Bob
$otherDevice = Invoke-AuthCheck login 200 '' 'alice@example.com' $Alice
if (!$a.accessToken -or [datetimeoffset]$a.expiresAt -le [datetimeoffset]::UtcNow) { throw 'Missing token or expiry.' }
$id = (Invoke-AuthCheck me 200 $a.accessToken).userId
if (!$id -or $id -eq (Invoke-AuthCheck me 200 $b.accessToken).userId) { throw 'Expected two identities.' }
$null = Invoke-AuthCheck logout 204 $a.accessToken
$null = Invoke-AuthCheck me 401 $a.accessToken
$null = Invoke-AuthCheck logout 401 $a.accessToken
if ($id -ne (Invoke-AuthCheck me 200 $otherDevice.accessToken).userId) { throw 'Wrong user on second device.' }
$third = Invoke-AuthCheck login 200 '' 'alice@example.com' $Alice
& "$PSScriptRoot/Test-Profile.ps1" $Base $otherDevice.accessToken $b.accessToken
$null = Invoke-AuthCheck me 401 $third.accessToken
$null = Invoke-AuthCheck logout 204 $otherDevice.accessToken
$null = Invoke-AuthCheck me 200 $b.accessToken
$null = Invoke-AuthCheck logout 204 $b.accessToken
