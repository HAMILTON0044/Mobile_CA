using DayWell.Chat;
using System.Net;
using System.Text.Json;

// Author: lycalyc. Offline contract tests; never use a real key.
var config = new ConfigurationBuilder().AddInMemoryCollection(new Dictionary<string, string?>
    { ["OPENAI_API_KEY"] = "fixture" }).Build();
var handler = new Fixture();
using var http = new HttpClient(handler);
var client = new WellnessClient(http, config);
if (await client.AskAsync("Sleep?", default) != "Try a routine.") throw new Exception("Reply parsing");
handler.WithHistory = true;
var turns = Enumerable.Range(1, 7).Select(i => new ChatTurn(i, $"Q{i}", $"A{i}")).ToList();
await client.AskAsync("Sleep?", default, turns);
handler.WithHistory = false;
handler.Status = "incomplete";
if (await client.AskAsync("Sleep?", default) != null) throw new Exception("Partial response");
handler.Code = HttpStatusCode.Unauthorized;
try {
    await client.AskAsync("Sleep?", default);
    throw new Exception("Provider failure ignored");
} catch (HttpRequestException ex) when (ex.StatusCode == handler.Code) { }
Console.WriteLine("PASS payload, reply parsing, incomplete output and provider failure");

// Author: lycalyc
sealed class Fixture : HttpMessageHandler
{
    public bool WithHistory;
    public string Status = "completed";
    public HttpStatusCode Code = HttpStatusCode.OK;
    protected override async Task<HttpResponseMessage> SendAsync(HttpRequestMessage request, CancellationToken ct)
    {
        using var json = JsonDocument.Parse(await request.Content!.ReadAsStringAsync(ct));
        var body = json.RootElement;
        var input = body.GetProperty("input");
        if (input.GetArrayLength() != (WithHistory ? 11 : 1)) throw new Exception("History size");
        for (var i = 0; i < input.GetArrayLength(); i++)
        {
            var role = i % 2 == 0 ? "user" : "assistant";
            var content = i == input.GetArrayLength() - 1 ? "Sleep?" : (i % 2 == 0 ? "Q" : "A") + (3 + i / 2);
            if (input[i].GetProperty("role").GetString() != role || input[i].GetProperty("content").GetString() != content ||
                input[i].EnumerateObject().Count() != 2) throw new Exception("Unexpected context");
        }
        if (request.RequestUri?.AbsoluteUri != "https://api.openai.com/v1/responses" ||
            request.Headers.Authorization?.ToString() != "Bearer fixture" ||
            body.EnumerateObject().Count() != 5 || body.GetProperty("store").GetBoolean() ||

            body.GetProperty("model").GetString() != "gpt-5.4-mini" ||
            body.GetProperty("max_output_tokens").GetInt32() <= 0 ||
            !body.GetProperty("instructions").GetString()!.Contains("DayWell AI"))
            throw new Exception("Unexpected payload");
        return new HttpResponseMessage(Code) { Content = new StringContent(
            $$"""{"status":"{{Status}}","output":[{"type":"reasoning"},{"type":"message","content":[{"type":"output_text","text":"Try a routine."}]}]}""",
            System.Text.Encoding.UTF8, "application/json") };
    }
}
