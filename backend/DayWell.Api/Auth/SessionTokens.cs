using System.Security.Claims;
using Microsoft.AspNetCore.Authentication.JwtBearer;
using Microsoft.IdentityModel.JsonWebTokens;
using Microsoft.IdentityModel.Tokens;

namespace DayWell.Auth;

// Author: A
internal sealed class SessionTokens(SymmetricSecurityKey key)
{
    private const string Issuer = "DayWell.Api";
    private const string Audience = "DayWell.Android";

    public string Issue(string session, long user, DateTime expires) =>
        new JsonWebTokenHandler().CreateToken(new SecurityTokenDescriptor
        {
            Issuer = Issuer,
            Audience = Audience,
            Expires = expires,
            Claims = new Dictionary<string, object>() { ["sub"] = user.ToString(), ["jti"] = session },
            SigningCredentials = new SigningCredentials(key, SecurityAlgorithms.HmacSha256)
        });

    public void Configure(JwtBearerOptions options)
    {
        options.MapInboundClaims = false;
        options.IncludeErrorDetails = false;
        options.TokenValidationParameters = new()
        {
            ValidIssuer = Issuer,
            ValidAudience = Audience,
            IssuerSigningKey = key,
            ValidateIssuerSigningKey = true,
            ValidAlgorithms = [SecurityAlgorithms.HmacSha256],
            ValidateLifetime = true,
            ClockSkew = TimeSpan.Zero
        };
        options.Events = new JwtBearerEvents
        {
            OnTokenValidated = async context =>
            {
                var store = context.HttpContext.RequestServices.GetRequiredService<AuthStore>();
                if (!long.TryParse(context.Principal?.FindFirstValue("sub"), out var user)
                    || context.Principal?.FindFirstValue("jti") is not string session
                    || !await store.IsActiveAsync(session, user, context.HttpContext.RequestAborted))
                    context.Fail("Inactive session");
            }
        };
    }
}

// Author: A. Use only inside routes protected by RequireAuthorization().
internal static class UserClaims
{
    public static long UserId(this ClaimsPrincipal principal) => long.Parse(principal.FindFirstValue("sub")!);
    public static string SessionId(this ClaimsPrincipal principal) => principal.FindFirstValue("jti")!;
}
