using System.Security.Claims;
using System.Text.Json.Serialization;
using DayWell.Auth;

namespace DayWell.Profile;

// Author: A. Complete replacements: an explicit null clears an optional field.
internal sealed record ProfileFields(
    [property: JsonRequired] string? DisplayName,
    [property: JsonRequired] string Avatar,
    [property: JsonRequired] int? BirthYear,
    [property: JsonRequired] int? HeightCm,
    [property: JsonRequired] decimal? WeightKg)
{
    public bool IsValid() =>
        DisplayName is not { Length: > 40 } && DisplayName?.Any(char.IsControl) != true
        && Avatar is "dawn" or "moon" or "peak" or "leaf"
        && BirthYear is not < 1900 && !(BirthYear > DateTime.UtcNow.AddHours(8).Year)
        && HeightCm is not (< 1 or > 300)
        && WeightKg is not (< 1 or > 999.9m)
        && (WeightKg is null || decimal.Round(WeightKg.Value, 1) == WeightKg);
}

// Author: A
internal sealed record Profile(string Email, ProfileFields Details, int OtherSessions);

// Author: A
internal sealed record Goals(
    [property: JsonRequired] int? SleepMin,
    [property: JsonRequired] int? ExerciseMin)
{
    public bool IsValid() => SleepMin is not (< 1 or > 1440) && ExerciseMin is not (< 1 or > 1440);
}

// Author: A. All endpoints inherit the API group's JWT/session policy.
internal static class ProfileEndpoints
{
    public static void MapProfileAndGoals(this RouteGroupBuilder api)
    {
        api.MapGet("/profile", (ClaimsPrincipal user, ProfileStore store, CancellationToken ct) =>
            store.ReadAsync(user.UserId(), user.SessionId(), ct));

        api.MapPut("/profile", async (ProfileFields body, ClaimsPrincipal user, ProfileStore store, CancellationToken ct) =>
        {
            var fields = body with { DisplayName = string.IsNullOrWhiteSpace(body.DisplayName) ? null : body.DisplayName.Trim() };
            if (!fields.IsValid()) return Results.BadRequest();
            await store.SaveAsync(user.UserId(), fields, ct);
            return Results.NoContent();
        });

        api.MapDelete("/profile/other-sessions", async (ClaimsPrincipal user, ProfileStore store, CancellationToken ct) =>
        {
            await store.SignOutOthersAsync(user.UserId(), user.SessionId(), ct);
            return Results.NoContent();
        });

        api.MapGet("/goals", (ClaimsPrincipal user, ProfileStore store, CancellationToken ct) =>
            store.ReadGoalsAsync(user.UserId(), ct));

        api.MapPut("/goals", async (Goals body, ClaimsPrincipal user, ProfileStore store, CancellationToken ct) =>
        {
            if (!body.IsValid()) return Results.BadRequest();
            await store.SaveGoalsAsync(user.UserId(), body, ct);
            return Results.NoContent();
        });
    }
}
