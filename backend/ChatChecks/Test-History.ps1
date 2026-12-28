# Author: lycalyc. Run with pwsh. The temporary API copy uses only an in-process model fixture.
$ErrorActionPreference = 'Stop'
$root = Join-Path ([IO.Path]::GetTempPath()) ("DayWellChat-" + [guid]::NewGuid())
$backend = New-Item -ItemType Directory "$root/backend" -Force
Copy-Item "$PSScriptRoot/../DayWell.Api" $backend -Recurse
Copy-Item "$PSScriptRoot/../*.ps1" $backend
$program = "$backend/DayWell.Api/Program.cs"
$source = Get-Content $program -Raw
if (!$source.Contains('new HttpClientHandler { AllowAutoRedirect = false, UseCookies = false }')) { throw 'Missing HTTP handler' }
$source.Replace('new HttpClientHandler { AllowAutoRedirect = false, UseCookies = false }','new ModelFixture()') | Set-Content $program
@'
sealed class ModelFixture : HttpMessageHandler
{
    protected override async Task<HttpResponseMessage> SendAsync(HttpRequestMessage req, CancellationToken ct)
    {
        using var body = System.Text.Json.JsonDocument.Parse(await req.Content!.ReadAsStringAsync(ct));
        var input = body.RootElement.GetProperty("input");
        var text = string.Join(",", input.EnumerateArray().Where(x => x.GetProperty("role").GetString()=="user")
            .Select(x => x.GetProperty("content").GetString()));
        return new HttpResponseMessage(System.Net.HttpStatusCode.OK) { Content = JsonContent.Create(new {
            status = "completed", output = new[] { new { type="message", content = new[] { new { type="output_text", text } } } }
        }) };
    }
}
'@ | Add-Content $program
$tests = "$backend/Test-Auth.ps1"
$checks = @'
$owner = $a.accessToken
$other = $b.accessToken
$session = $null
foreach ($i in 1..7) {
    $body = @{ message="Q$i"; sessionId=$session; requestId=[guid]::NewGuid().ToString() }
    $result = Invoke-DayWellApiCheck chat/messages POST 200 $owner $body
    $session = $result.sessionId
}
if ($result.reply -ne 'Q2,Q3,Q4,Q5,Q6,Q7') { throw 'Wrong memory window' }
$repeat = Invoke-DayWellApiCheck chat/messages POST 200 $owner $body
if ($repeat.id -ne $result.id) { throw 'Duplicate exchange' }
$path = "chat/sessions/$session"
$history = Invoke-DayWellApiCheck $path GET 200 $owner
if ($history.Count -ne 7 -or $history[0].question -ne 'Q1') { throw 'History lost' }
if (Invoke-DayWellApiCheck chat/sessions GET 200 $other) { throw 'History leaked' }
$null = Invoke-DayWellApiCheck $path GET 404 $other
$null = Invoke-DayWellApiCheck $path DELETE 404 $other
$null = Invoke-DayWellApiCheck chat/messages POST 404 $other @{sessionId=$session;message='foreign'}
$second = Invoke-DayWellApiCheck chat/messages POST 200 $owner @{message='New'}
if ($second.reply -ne 'New') { throw 'Context crossed sessions' }
$sessions = Invoke-DayWellApiCheck chat/sessions GET 200 $owner
$null = Invoke-DayWellApiCheck chat/messages POST 409 $owner @{message='stale';sessionId=$session;lastId=0}
$null = Invoke-DayWellApiCheck $path GET 401 ''
if ($sessions.Count -ne 2 -or $sessions[0].sessionId -ne $second.sessionId) { throw 'Session list incorrect' }
$null = Invoke-DayWellApiCheck $path DELETE 204 $owner
$null = Invoke-DayWellApiCheck $path GET 404 $owner
$remaining = Invoke-DayWellApiCheck chat/sessions GET 200 $owner
if ($remaining.sessionId -ne $second.sessionId) { throw 'Deleting one chat affected another' }
Write-Host 'PASS history, five-turn context, retry, isolation, new chat and delete'
'@
(Get-Content $tests -Raw).Replace('& "$PSScriptRoot/Test-Records.ps1"', $checks + "`n" + '& "$PSScriptRoot/Test-Records.ps1"') | Set-Content $tests
$previous = $env:OPENAI_API_KEY
try {
    $env:OPENAI_API_KEY = 'fixture'
    & "$backend/Start-Local.ps1" -Test
} finally {
    $env:OPENAI_API_KEY = $previous
    if ((Split-Path $root -Parent) -eq [IO.Path]::GetTempPath().TrimEnd('\') -and
        (Split-Path $root -Leaf) -match '^DayWellChat-[0-9a-f-]{36}$') {
        for ($attempt = 0; $attempt -lt 6; $attempt++) {
            Start-Sleep -Seconds 1
            try { Remove-Item -LiteralPath $root -Recurse -Force; break }
            catch { if ($attempt -eq 5) { Write-Warning "Cleanup pending for $root" } }
        }
    }
}
