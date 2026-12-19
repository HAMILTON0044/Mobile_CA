using System.Globalization;
using System.Text;

namespace DayWell.Exercise;

// Author: C
internal sealed record WellnessRecord(long Id, int Version, string Kind, DateOnly RecordDay,
    int DurationMin, string Activity, string? Note);

// Author: C. User identity is taken from the authenticated principal, never from JSON.
internal sealed record ExerciseInput(string? Kind, string? RecordDay, int DurationMin, string? Activity,
    string? Note, string? RequestId, int? Version)
{
    public static bool ValidDay(string? value) =>
        DateOnly.TryParseExact(value, "yyyy-MM-dd", CultureInfo.InvariantCulture,
            DateTimeStyles.None, out var day) && day.Year >= 1000;

    public string? Validate(bool creating)
    {
        if (Kind != "exercise") return "Expected an exercise record.";
        if (!ValidDay(RecordDay)) return "Use a valid date (yyyy-MM-dd).";
        if (string.IsNullOrWhiteSpace(Activity) || Activity.Trim().EnumerateRunes().Count() > 60)
            return "Enter an activity of 1 to 60 characters.";
        if (DurationMin is < 1 or > 1440) return "Enter 1 to 1440 whole minutes.";
        if (Note?.EnumerateRunes().Count() > 300) return "Notes can contain up to 300 characters.";
        if (creating && !Guid.TryParseExact(RequestId, "D", out _)) return "A request UUID is required.";
        if (!creating && Version is not > 0) return "A positive version is required.";
        return null;
    }
}
