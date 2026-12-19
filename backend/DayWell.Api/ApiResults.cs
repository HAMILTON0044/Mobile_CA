namespace DayWell;

internal static class ApiResults
{
    public static IResult Error(HttpContext context, int status, string code, string detail) =>
        Results.Json(new { code, detail, traceId = context.TraceIdentifier }, statusCode: status);
}
