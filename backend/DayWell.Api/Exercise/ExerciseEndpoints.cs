using DayWell.Auth;
using MySqlConnector;
using static DayWell.ApiResults;

namespace DayWell.Exercise;

// Authors: C, D. These routes inherit the host's JWT and active-session checks.
internal static class ExerciseEndpoints
{
    public static void MapExerciseRecords(this RouteGroupBuilder api)
    {
        api.MapGet("/records", List);
        api.MapGet("/records/{id:long}", Get);
        api.MapPost("/records", Create).AddEndpointFilter(SleepConflict);
        api.MapPut("/records/{id:long}", Update).AddEndpointFilter(SleepConflict);
        api.MapDelete("/records/{id:long}", Delete);
    }

    // The store resolves request ID retries before a daily sleep conflict reaches this filter.
    private static async ValueTask<object?> SleepConflict(EndpointFilterInvocationContext call, EndpointFilterDelegate next)
    {
        try { return await next(call); }
        catch (MySqlException e) when (e.Number == 1062 && e.Message.Contains("uq_active_sleep", StringComparison.Ordinal))
        {
            return Error(call.HttpContext, 409, "duplicate_sleep", "Sleep is already logged for this wake-up date.");
        }
    }

    private static IResult Missing(HttpContext ctx) => Error(ctx, 404, "not_found", "Record not found.");

    private static async Task<IResult> WriteFailure(HttpContext ctx, ExerciseStore store, long id) =>
        await store.Get(ctx.User.UserId(), id, ctx.RequestAborted) == null ? Missing(ctx) :
            Error(ctx, 409, "version_conflict", "This record has changed. Reload it before trying again.");

    private static async Task<IResult> Get(long id, HttpContext ctx, ExerciseStore store)
    {
        var record = await store.Get(ctx.User.UserId(), id, ctx.RequestAborted);
        return record == null ? Missing(ctx) : Results.Ok(record);
    }

    private static async Task<IResult> Create(ExerciseInput input, HttpContext ctx, ExerciseStore store)
    {
        if (input.Validate(true) is string error) return Error(ctx, 400, "invalid_input", error);
        var (record, created) = await store.Create(ctx.User.UserId(), input, ctx.RequestAborted);
        if (record == null) return Error(ctx, 409, "request_deleted", "This request was already deleted.");
        if (!created && (record.Kind != input.Kind || record.Activity != input.Activity?.Trim() || record.DurationMin != input.DurationMin ||
            record.Note != input.Note || record.RecordDay.ToString("yyyy-MM-dd", System.Globalization.CultureInfo.InvariantCulture) != input.RecordDay))
            return Error(ctx, 409, "request_conflict", "Request ID already used. Review your records.");
        return created ? Results.Created($"{ctx.Request.Path}/{record.Id}", record) : Results.Ok(record);
    }

    private static async Task<IResult> Update(long id, ExerciseInput input, HttpContext ctx, ExerciseStore store)
    {
        if (input.Validate(false) is string error) return Error(ctx, 400, "invalid_input", error);
        var record = await store.Update(ctx.User.UserId(), id, input, ctx.RequestAborted);
        return record == null ? await WriteFailure(ctx, store, id) : Results.Ok(record);
    }

    private static async Task<IResult> Delete(long id, int version, HttpContext ctx, ExerciseStore store)
    {
        if (version < 1) return Error(ctx, 400, "invalid_version", "A positive version is required.");
        return await store.Delete(ctx.User.UserId(), id, version, ctx.RequestAborted)
            ? Results.NoContent() : await WriteFailure(ctx, store, id);
    }

    private static async Task<IResult> List(HttpContext ctx, ExerciseStore store, string? from, string? to, string? kind,
        string? cursor, int limit = 20)
    {
        if (kind is not (null or "exercise" or "sleep") || limit is < 1 or > 100 ||
            (from != null && !ExerciseInput.ValidDay(from)) || (to != null && !ExerciseInput.ValidDay(to)) ||
            (from != null && to != null && string.CompareOrdinal(from, to) > 0))
            return Error(ctx, 400, "invalid_filter", "Check record type, dates and limit.");
        var parts = cursor?.Split(':');
        long id = 0;
        if (parts != null && (parts.Length != 2 || !ExerciseInput.ValidDay(parts[0]) ||
            !long.TryParse(parts[1], out id) || id <= 0))
            return Error(ctx, 400, "invalid_cursor", "Invalid page cursor.");
        var items = await store.List(ctx.User.UserId(), from, to, kind, parts?[0], id, limit, ctx.RequestAborted);
        string? nextCursor = null;
        if (items.Count > limit)
        {
            items.RemoveAt(limit);
            nextCursor = FormattableString.Invariant($"{items[^1].RecordDay:yyyy-MM-dd}:{items[^1].Id}");
        }
        return Results.Ok(new { items, nextCursor });
    }
}
