# Author: D. Called by Test-Auth.ps1 with a new account on the isolated test database.
param($Owner, $Other)
$ErrorActionPreference = 'Stop'
$day = '2025-12-20'
$sleep = @{ kind='sleep'; recordDay=$day; durationMin=390; requestId=[guid]::NewGuid().ToString(); note='Rested' }
$invalid = $sleep.Clone()
$invalid.activity = 'Running'
$null = Invoke-DayWellApiCheck records POST 400 $Owner $invalid
$invalid = $sleep.Clone()
$invalid.recordDay = '9999-01-01'
$null = Invoke-DayWellApiCheck records POST 400 $Owner $invalid
$first = Invoke-DayWellApiCheck records POST 201 $Owner $sleep
$retry = Invoke-DayWellApiCheck records POST 200 $Owner $sleep
if ($first.id -ne $retry.id -or $first.kind -ne 'sleep' -or $null -ne $first.activity) { throw 'Sleep replay failed' }
$path = "records/$($first.id)"
$read = Invoke-DayWellApiCheck $path GET 200 $Owner
if ($read.durationMin -ne 390 -or $read.note -ne 'Rested') { throw 'Sleep details did not round trip' }
$null = Invoke-DayWellApiCheck $path GET 404 $Other
$null = Invoke-DayWellApiCheck "${path}?version=1" DELETE 404 $Other
$second = $sleep.Clone()
$second.requestId = [guid]::NewGuid().ToString()
if ((Invoke-DayWellApiCheck records POST 409 $Owner $second).code -ne 'duplicate_sleep') { throw 'Duplicate day accepted' }
$otherSleep = Invoke-DayWellApiCheck records POST 201 $Other $second
$null = Invoke-DayWellApiCheck "records/$($otherSleep.id)?version=1" DELETE 204 $Other

$run = @{kind='exercise';recordDay=$day;durationMin=30;activity='Running';requestId=[guid]::NewGuid().ToString()}
$one = Invoke-DayWellApiCheck records POST 201 $Owner $run
$run.activity = 'Swimming'
$run.durationMin = 45
$run.requestId = [guid]::NewGuid().ToString()
$two = Invoke-DayWellApiCheck records POST 201 $Owner $run
$query = "records?from=$day&to=$day"
$page = Invoke-DayWellApiCheck "$query&limit=1" GET 200 $Owner
$rest = Invoke-DayWellApiCheck "$query&cursor=$($page.nextCursor)" GET 200 $Owner
if ($page.items[0].id -ne $two.id -or $rest.items.Count -ne 2 -or $rest.items[1].id -ne $first.id) {
    throw 'Mixed pagination failed'
}
if ((Invoke-DayWellApiCheck "$query&kind=sleep" GET 200 $Owner).items.Count -ne 1 -or
    (Invoke-DayWellApiCheck "$query&kind=exercise" GET 200 $Owner).items.Count -ne 2) { throw 'Wrong type filter' }

$edit = @{kind='sleep';recordDay=$day;durationMin=420;version=1}
$null = Invoke-DayWellApiCheck "records/$($one.id)" PUT 409 $Owner $edit
$null = Invoke-DayWellApiCheck $path PUT 404 $Other $edit
$changed = Invoke-DayWellApiCheck $path PUT 200 $Owner $edit
if ($changed.durationMin -ne 420 -or $changed.version -ne 2) { throw 'Update failed' }
$null = Invoke-DayWellApiCheck $path PUT 409 $Owner $edit
$second.recordDay = '2025-12-19'
$prior = Invoke-DayWellApiCheck records POST 201 $Owner $second
if ((Invoke-DayWellApiCheck "records/$($prior.id)" PUT 409 $Owner $edit).code -ne 'duplicate_sleep') {
    throw 'Move collision accepted'
}
$null = Invoke-DayWellApiCheck "records/$($one.id)?version=1" DELETE 204 $Owner
if ((Invoke-DayWellApiCheck "$query&kind=exercise" GET 200 $Owner).items[0].durationMin -ne 45) {
    throw 'Other exercise lost'
}
$null = Invoke-DayWellApiCheck "${path}?version=1" DELETE 409 $Owner
$null = Invoke-DayWellApiCheck "${path}?version=2" DELETE 204 $Owner
$null = Invoke-DayWellApiCheck $path GET 404 $Owner
if ((Invoke-DayWellApiCheck "$query&kind=sleep" GET 200 $Owner).items.Count -ne 0) { throw 'Deleted item in history' }
if ((Invoke-DayWellApiCheck records POST 409 $Owner $sleep).code -ne 'request_deleted') { throw 'Request resurrected' }
$sleep.requestId = [guid]::NewGuid().ToString()
$null = Invoke-DayWellApiCheck records POST 201 $Owner $sleep
