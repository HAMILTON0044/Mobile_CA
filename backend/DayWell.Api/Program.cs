using static DayWell.ApiResults;
using DayWell.Chat;
using DayWell.Exercise;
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
builder.Services.AddSingleton<ExerciseStore>();
builder.Services.AddHostedService<ExerciseSchema>();
builder.Services.AddSingleton<ChatStore>();
builder.Services.AddHostedService(sp => sp.GetRequiredService<ChatStore>());

if (args.Contains("--init"))
{
    await using var setup = builder.Build();
    if (args.Contains("--reset-local-demo"))
    {
        await LocalDemo.RunAsync(setup.Services, reset: true);
        return;
    }
    await setup.Services.GetRequiredService<AuthStore>().InitializeAsync(builder.Configuration);
    await setup.Services.GetRequiredService<ProfileStore>().InitializeAsync();
    if (args.Contains("--seed-local-demo"))
        await LocalDemo.RunAsync(setup.Services, reset: false);
    Console.WriteLine("DayWell auth, profile and goals schemas are ready.");
    return;
}

var key = Convert.FromBase64String(builder.Configuration["Jwt:Key"] ?? "");
if (key.Length < 32) throw new InvalidOperationException("Set Jwt__Key to at least 32 random bytes in Base64.");
var tokens = new SessionTokens(new SymmetricSecurityKey(key));
builder.Services.AddAuthentication(JwtBearerDefaults.AuthenticationScheme).AddJwtBearer(tokens.Configure);
builder.Services.AddAuthorization();
builder.Services.AddHttpClient<WellnessClient>(client => client.Timeout = TimeSpan.FromSeconds(35))
    .ConfigurePrimaryHttpMessageHandler(() => new HttpClientHandler { AllowAutoRedirect = false, UseCookies = false });
builder.Services.AddRateLimiter(options =>
{
    options.RejectionStatusCode = 429;
    options.AddPolicy("chat", context => RateLimitPartition.GetFixedWindowLimiter(
        context.User.FindFirst("sub")?.Value ?? "anonymous",
        _ => new FixedWindowRateLimiterOptions { PermitLimit = 10, Window = TimeSpan.FromMinutes(1) }));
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
// Rate-limit chat by the verified user ID.
app.UseAuthentication();
app.UseRateLimiter();
app.UseAuthorization();

var api = app.MapGroup("/api/v1").RequireAuthorization();
api.MapAuth(tokens, app.Configuration);
api.MapProfileAndGoals();
api.MapExerciseRecords();
api.MapChat();

app.Run();
