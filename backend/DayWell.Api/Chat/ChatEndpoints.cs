using static DayWell.ApiResults;
using DayWell.Auth;

namespace DayWell.Chat;

// Author: lycalyc
internal record ChatQuestion(string? Message, string? SessionId, Guid? RequestId, long? LastId);

// Author: lycalyc
internal static class ChatEndpoints
{
    public static void MapChat(this RouteGroupBuilder api)
    {
        api.MapGet("/chat/sessions", (HttpContext ctx, ChatStore store, CancellationToken ct) =>
            store.Sessions(ctx.User.UserId(), ct));
        api.MapGet("/chat/sessions/{session}", async (string session, HttpContext ctx, ChatStore store, CancellationToken ct) =>
        {
            var turns = await store.Read(ctx.User.UserId(), session, int.MaxValue, ct);
            return turns.Count == 0 ? Missing(ctx) : Results.Ok(turns);
        });
        api.MapDelete("/chat/sessions/{session}", async (string session, HttpContext ctx, ChatStore store, CancellationToken ct) =>
            await store.Delete(ctx.User.UserId(), session, ct) ? Results.NoContent() : Missing(ctx));
        api.MapPost("/chat/messages", Ask).RequireRateLimiting("chat")
            .WithMetadata(new Microsoft.AspNetCore.Mvc.RequestSizeLimitAttribute(16384));

    }

    private static IResult Missing(HttpContext ctx) => Error(ctx, 404, "chat_missing", "Chat not found.");
    private static IResult Conflict(HttpContext ctx) => Error(ctx, 409, "chat_changed", "Reload the chat.");

    private static async Task<IResult> Ask(ChatQuestion question, HttpContext ctx, ChatStore store,
        WellnessClient client, CancellationToken ct)
    {
        if (question.Message is not { Length: > 0 and <= 1000 } text || string.IsNullOrWhiteSpace(text))
            return Error(ctx, 400, "invalid_message", "Enter a question of up to 1000 characters.");
        var user = ctx.User.UserId();
        var request = (question.RequestId ?? Guid.NewGuid()).ToString("N");
        var session = question.SessionId ?? Guid.NewGuid().ToString("N");
        var prior = await store.Find(user, request, ct);
        if (prior != null)
            return prior.Question == text.Trim() && (prior.ParentId == 0 ? null : prior.SessionId) == question.SessionId
                ? Results.Ok(new { prior.Reply, prior.SessionId, prior.Id }) : Conflict(ctx);

        List<ChatTurn> history = question.SessionId == null ? [] : await store.Read(user, session, 5, ct);
        if (question.SessionId != null && history.Count == 0) return Missing(ctx);
        var parent = history.LastOrDefault()?.Id ?? 0;
        if (question.LastId.HasValue && question.LastId != parent) return Conflict(ctx);
        if (!client.Configured)
            return Error(ctx, 503, "ai_not_configured", "The server needs an AI key.");
        try
        {
            var reply = await client.AskAsync(text.Trim(), ct, history);
            if (!string.IsNullOrWhiteSpace(reply))
            {
                var id = await store.Save(user, session, request, parent, text.Trim(), reply, ct);
                return id == null ? Conflict(ctx) : Results.Ok(new { reply, sessionId = session, id });
            }
        }
        catch (OperationCanceledException) when (!ct.IsCancellationRequested)
        {
            return Error(ctx, 504, "ai_timeout", "The assistant timed out.");
        }
        catch (HttpRequestException ex)
        {
            // A provider 401 must never sign the user out of DayWell.
            if (ex.StatusCode is System.Net.HttpStatusCode.Unauthorized or System.Net.HttpStatusCode.Forbidden)
                return Error(ctx, 503, "ai_access", "Check the server API key and model access.");
            if (ex.StatusCode == System.Net.HttpStatusCode.TooManyRequests)
                return Error(ctx, 503, "ai_limit", "Check provider quota or retry later.");
        }
        catch (System.Text.Json.JsonException) { /* Reject malformed provider responses. */ }
        return Error(ctx, 502, "ai_unavailable", "No answer available. Please retry.");
    }
}
