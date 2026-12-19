# Author: A. Called by Test-Auth.ps1 on the isolated test database.
param($Base, $AliceToken, $BobToken)
$ErrorActionPreference = 'Stop'
# Reuse the API assertions from the calling Test-Auth.ps1 script.
function Invoke-ProfileCheck($route, $method, $status, $token, $body = $null) {
    $data = Invoke-DayWellApiCheck $route $method $status $token $body
    if ($status -lt 400) { return $data }
}

Invoke-ProfileCheck profile GET 401 ''
Invoke-ProfileCheck goals PUT 401 '' @{ sleepMin = 480; exerciseMin = 30 }
$empty = @{ displayName = $null; avatar = 'dawn'; birthYear = $null; heightCm = $null; weightKg = $null }
$clear = @{ sleepMin = $null; exerciseMin = $null }
Invoke-ProfileCheck profile PUT 204 $BobToken $empty
Invoke-ProfileCheck goals PUT 204 $BobToken $clear
$details = @{ displayName = '  小林  '; avatar = 'peak'; birthYear = 2000; heightCm = 170; weightKg = 64.5 }
Invoke-ProfileCheck profile PUT 204 $AliceToken $details
Invoke-ProfileCheck goals PUT 204 $AliceToken @{ sleepMin = 465; exerciseMin = 30 }
Invoke-ProfileCheck goals PUT 400 $AliceToken @{ sleepMin = 1441; exerciseMin = 30 }
Invoke-ProfileCheck goals PUT 400 $AliceToken @{ exerciseMin = 30 }
Invoke-ProfileCheck goals PUT 400 $AliceToken @{ sleepMin = $null; exerciseMin = 0 }
$details.weightKg = 64.55
Invoke-ProfileCheck profile PUT 400 $AliceToken $details
$details.weightKg = $null
$details.avatar = 'invalid'
Invoke-ProfileCheck profile PUT 400 $AliceToken $details
$profile = Invoke-ProfileCheck profile GET 200 $AliceToken
if ($profile.email -ne 'alice@example.com' -or $profile.details.displayName -ne '小林' -or
    $profile.details.weightKg -ne 64.5 -or $profile.details.avatar -ne 'peak' -or $profile.otherSessions -lt 1) {
    throw 'Profile did not round trip.'
}
$goals = Invoke-ProfileCheck goals GET 200 $AliceToken
if ($goals.sleepMin -ne 465 -or $goals.exerciseMin -ne 30) { throw 'Goals did not round trip.' }
if ((Invoke-ProfileCheck profile GET 200 $BobToken).details.displayName -or
    (Invoke-ProfileCheck goals GET 200 $BobToken).exerciseMin) { throw 'Account isolation failed.' }
Invoke-ProfileCheck goals PUT 204 $AliceToken @{ sleepMin = $null; exerciseMin = 45 }
$goals = Invoke-ProfileCheck goals GET 200 $AliceToken
if ($null -ne $goals.sleepMin -or $goals.exerciseMin -ne 45) { throw 'Clearing a single goal failed.' }
Invoke-ProfileCheck profile PUT 204 $AliceToken $empty
Invoke-ProfileCheck goals PUT 204 $AliceToken $clear
Invoke-ProfileCheck profile/other-sessions DELETE 204 $AliceToken
if ((Invoke-ProfileCheck profile GET 200 $AliceToken).otherSessions -ne 0) { throw 'Other sessions remain.' }
