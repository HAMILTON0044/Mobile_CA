using System.ComponentModel.DataAnnotations;
using System.Security.Claims;
using System.Threading.RateLimiting;
using DayWell.Auth;
using DayWell.Profile;
using Microsoft.AspNetCore.Authentication.JwtBearer;
using Microsoft.AspNetCore.Identity;
using Microsoft.AspNetCore.RateLimiting;
using Microsoft.IdentityModel.Tokens;
using MySqlConnector;

// Author: A
var builder = WebApplication.CreateBuilder(args);
var connection = builder.Configuration.GetConnectionString("DayWell")
    ?? throw new InvalidOperationException("Set ConnectionStrings__DayWell.");
builder.Services.AddSingleton(_ => new MySqlDataSourceBuilder(connection).Build());
builder.Services.AddSingleton<IPasswordHasher<string>, PasswordHasher<string>>();
builder.Services.Configure<PasswordHasherOptions>(options => options.IterationCount = 220_000);
builder.Services.AddSingleton<AuthStore>();
builder.Services.AddSingleton<ProfileStore>();

if (args.Contains("--init"))
{
    await using var setup = builder.Build();
    await setup.Services.GetRequiredService<AuthStore>().InitializeAsync(builder.Configuration);
    await setup.Services.GetRequiredService<ProfileStore>().InitializeAsync();
    Console.WriteLine("DayWell auth, profile and goals schemas are ready.");
    return;
}

var key = Convert.FromBase64String(builder.Configuration["Jwt:Key"] ?? "");
if (key.Length < 32) throw new InvalidOperationException("Set Jwt__Key to at least 32 random bytes in Base64.");
var tokens = new SessionTokens(new SymmetricSecurityKey(key));
builder.Services.AddAuthentication(JwtBearerDefaults.AuthenticationScheme).AddJwtBearer(tokens.Configure);
builder.Services.AddAuthorization();
builder.Services.AddRateLimiter(options =>
{
    options.RejectionStatusCode = 429;
    options.AddPolicy("login", context => RateLimitPartition.GetFixedWindowLimiter(
        context.Connection.RemoteIpAddress?.ToString() ?? "local",
        _ => new FixedWindowRateLimiterOptions { PermitLimit = 20, Window = TimeSpan.FromMinutes(1) }));
});

var app = builder.Build();
app.Use(async (context, next) =>
{
    context.Response.Headers.CacheControl = "no-store";
    try
    {
        await next();
    }
    catch (MySqlException ex) when (!context.Response.HasStarted)
    {
        app.Logger.LogError("Database error {Number} for {TraceId}", ex.Number, context.TraceIdentifier);
        await Error(context, 503, "database_unavailable", "Try again later.").ExecuteAsync(context);
    }
});
app.UseStatusCodePages(status =>
{
    var ctx = status.HttpContext;
    var (code, detail) = ctx.Response.StatusCode switch
    {
        400 => ("invalid_request", "Check the request body."),
        401 => ("session_invalid", "Sign in again."),
        429 => ("rate_limited", "Too many requests. Try again later."),
        _ => ("request_failed", "Request failed.")
    };
    return Error(ctx, ctx.Response.StatusCode, code, detail).ExecuteAsync(ctx);
});
app.UseRateLimiter();
app.UseAuthentication();
app.UseAuthorization();

var api = app.MapGroup("/api/v1").RequireAuthorization();
api.MapProfileAndGoals();
api.MapPost("/auth/login", (LoginRequest request, AuthStore store, HttpContext ctx, CancellationToken ct) =>
    Authenticate(request, store, ctx, ct, false)).AllowAnonymous().RequireRateLimiting("login");
api.MapPost("/auth/register", (LoginRequest request, AuthStore store, HttpContext ctx, CancellationToken ct) =>
    Authenticate(request, store, ctx, ct, true)).AllowAnonymous().RequireRateLimiting("login");

// Author: A
async Task<IResult> Authenticate(LoginRequest request, AuthStore store, HttpContext ctx, CancellationToken ct, bool register)
{
    var email = request.Email?.Trim().ToLowerInvariant();
    if (email is not { Length: > 0 and <= 254 } || !new EmailAddressAttribute().IsValid(email)
        || request.Password is not { Length: > 0 and <= 256 })
        return Error(ctx, 400, "invalid_input", "Enter your email and password.");

    if (register && (request.Password.Length < 8 || string.IsNullOrWhiteSpace(request.Password)))
        return Error(ctx, 400, "invalid_password", "Use at least 8 characters.");
    var id = register ? await store.RegisterAsync(email, request.Password, ct)
                      : await store.VerifyAsync(email, request.Password, ct);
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

api.MapGet("/auth/me", (ClaimsPrincipal user) => Results.Ok(new { userId = user.UserId() }));
api.MapPost("/auth/logout", async (ClaimsPrincipal user, AuthStore store, CancellationToken ct) =>
{
    await store.RevokeAsync(user.SessionId(), user.UserId(), ct);
    return Results.NoContent();
});

app.Run();

// Author: A
static IResult Error(HttpContext context, int status, string code, string detail) =>
    Results.Json(new { code, detail, traceId = context.TraceIdentifier }, statusCode: status);

// Author: A
internal sealed class LoginRequest
{
    public string? Email { get; init; }
    public string? Password { get; init; }
}
