# Author: A. Run via Start-Local.ps1 -Test.
param([string]$Base, [string]$Alice, [string]$Bob)
$ErrorActionPreference = 'Stop'
function Invoke-DayWellApiCheck($route, $method, $status, $token, $body = $null) {
    $params = @{
        Uri = "$Base/api/v1/$route"
        Method = $method
        SkipHttpErrorCheck = $true
    }
    if ($token) { $params.Headers = @{ Authorization = "Bearer $token" } }
    if ($null -ne $body) {
        $params.Body = $body | ConvertTo-Json
        $params.ContentType = 'application/json; charset=utf-8'
    }
    $result = Invoke-WebRequest @params
    if ($result.StatusCode -ne $status) { throw "$method $route expected $status, got $($result.StatusCode)" }
    Write-Host "PASS $method $route $status"
    if ($result.Content) {
        $data = $result.Content | ConvertFrom-Json
        if ($status -ge 400) {
            if (!($data.code -and $data.detail -and $data.traceId)) { throw 'Invalid API error.' }
        }
        return $data
    }
}

function Invoke-AuthCheck($route, $expected, $token = '', $email = '', $password = '') {
    $method = if ($route -eq 'me') { 'GET' } else { 'POST' }
    $body = if ($route -in 'login','register') { @{ email = $email; password = $password } }
    Invoke-DayWellApiCheck "auth/$route" $method $expected $token $body
}

$null = Invoke-AuthCheck me 401
$null = Invoke-DayWellApiCheck records GET 401 ''
$address = "test+$([guid]::NewGuid())@demo.example.com"
foreach ($bad in 'missing-at', 'a@local', 'a..b@example.com', 'a@-demo.com', "a@example.com`nextra") {
    if ((Invoke-AuthCheck register 400 '' $bad $Alice).code -ne 'invalid_email') { throw 'Invalid address accepted.' }
}
if ((Invoke-AuthCheck login 401 '' $address $Alice).code -ne 'unknown_email') { throw 'Unknown email not identified.' }
$null = Invoke-AuthCheck register 400 '' $address 'short'
$newUser = Invoke-AuthCheck register 200 '' $address $Alice
$null = Invoke-AuthCheck register 409 '' $address $Bob
$null = Invoke-AuthCheck me 200 $newUser.accessToken
# Author: lycalyc. Invalid messages and invalid sessions must never reach an AI service.
$null = Invoke-DayWellApiCheck chat/messages POST 401 '' @{message='hello'}
$null = Invoke-DayWellApiCheck chat/messages POST 400 $newUser.accessToken @{message='   '}
$null = Invoke-DayWellApiCheck chat/messages POST 400 $newUser.accessToken @{message=('x' * 1001)}
if (!$env:OPENAI_API_KEY) {
    $null = Invoke-DayWellApiCheck chat/messages POST 503 $newUser.accessToken @{message='Sleep routine?'}
}
$null = Invoke-AuthCheck logout 204 $newUser.accessToken
$null = Invoke-DayWellApiCheck chat/messages POST 401 $newUser.accessToken @{message='hello'}
$again = Invoke-AuthCheck login 200 '' $address $Alice
$null = Invoke-AuthCheck login 400
if ((Invoke-AuthCheck login 401 '' 'alice@example.com' 'incorrect').code -ne 'wrong_password') { throw 'Wrong password not identified.' }
$a = Invoke-AuthCheck login 200 '' ' Alice@example.com ' $Alice
$b = Invoke-AuthCheck login 200 '' 'bob@example.com' $Bob
& "$PSScriptRoot/Test-Records.ps1" $again.accessToken $b.accessToken
$null = Invoke-AuthCheck logout 204 $again.accessToken
$otherDevice = Invoke-AuthCheck login 200 '' 'alice@example.com' $Alice
if (!$a.accessToken -or [datetimeoffset]$a.expiresAt -le [datetimeoffset]::UtcNow) { throw 'Missing token or expiry.' }
$null = Invoke-DayWellApiCheck 'records?kind=exercise' GET 200 $a.accessToken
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
