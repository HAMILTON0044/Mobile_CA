using System.Security.Claims;
using System.Text.RegularExpressions;
using static DayWell.ApiResults;

namespace DayWell.Auth;

// Author: A
internal static class AuthEndpoints
{
    public static void MapAuth(this RouteGroupBuilder api, SessionTokens tokens, IConfiguration config)
    {
        api.MapPost("/auth/login", (LoginRequest request, AuthStore store, HttpContext ctx, CancellationToken ct) =>
            Authenticate(request, store, ctx, ct, tokens, config, register: false)).AllowAnonymous().RequireRateLimiting("login");
        api.MapPost("/auth/register", (LoginRequest request, AuthStore store, HttpContext ctx, CancellationToken ct) =>
            Authenticate(request, store, ctx, ct, tokens, config, register: true)).AllowAnonymous().RequireRateLimiting("login");
        api.MapGet("/auth/me", (ClaimsPrincipal user) => Results.Ok(new { userId = user.UserId() }));
        api.MapPost("/auth/logout", async (ClaimsPrincipal user, AuthStore store, CancellationToken ct) =>
        {
            await store.RevokeAsync(user.SessionId(), user.UserId(), ct);
            return Results.NoContent();
        });
    }

    private static async Task<IResult> Authenticate(LoginRequest request, AuthStore store, HttpContext ctx,
        CancellationToken ct, SessionTokens tokens, IConfiguration config, bool register)
    {
        var address = request.Email?.Trim();
        if (address is not { Length: > 0 and <= 254 } || address.IndexOf('@') is < 1 or > 64
            || !Regex.IsMatch(address, @"\A[A-Za-z0-9_+%-]+(?:\.[A-Za-z0-9_+%-]+)*@(?:[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?\.)+[A-Za-z]{2,63}\z", RegexOptions.NonBacktracking))
            return Error(ctx, 400, "invalid_email", "Enter an email like name@example.com.");
        var email = address.ToLowerInvariant();
        if (request.Password is not { Length: > 0 and <= 256 } || request.Password.IndexOfAny(['\r', '\n', '\t']) >= 0)
            return Error(ctx, 400, "invalid_password", "Enter a single-line password of up to 256 characters.");

        if (register && (request.Password.Length < 8 || string.IsNullOrWhiteSpace(request.Password)))
            return Error(ctx, 400, "invalid_password", "Use at least 8 characters.");
        long? id;
        if (register)
            id = await store.RegisterAsync(email, request.Password, ct);
        else
        {
            var result = await store.VerifyAsync(email, request.Password, ct);
            id = result.UserId;
            if (id is null && config.GetValue<bool>("Auth:DetailedErrors"))
                return result.KnownEmail
                    ? Error(ctx, 401, "wrong_password", "Incorrect password.")
                    : Error(ctx, 401, "unknown_email", "Email not registered.");
        }
        if (register && id is null)
            return Error(ctx, 409, "email_taken", "Email already registered.");
        if (id is null)
            return Error(ctx, 401, "invalid_credentials", "Incorrect email or password.");

        var session = Guid.NewGuid().ToString("N");
        var expiresAt = DateTimeOffset.FromUnixTimeSeconds(DateTimeOffset.UtcNow.AddHours(2).ToUnixTimeSeconds()).UtcDateTime;
        var accessToken = tokens.Issue(session, id.Value, expiresAt);
        await store.CreateSessionAsync(session, id.Value, expiresAt, ct);
        return Results.Ok(new { accessToken, expiresAt });
    }
}

internal sealed class LoginRequest
{
    public string? Email { get; init; }
    public string? Password { get; init; }
}
