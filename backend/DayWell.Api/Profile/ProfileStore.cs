using MySqlConnector;

namespace DayWell.Profile;

// Author: A
internal sealed class ProfileStore(MySqlDataSource db)
{
    public async Task InitializeAsync()
    {
        var sql = await File.ReadAllTextAsync(Path.Combine(AppContext.BaseDirectory, "Database", "profile.sql"));
        await using var command = db.CreateCommand(sql);
        await command.ExecuteNonQueryAsync();
    }

    public async Task<Profile> ReadAsync(long user, string session, CancellationToken ct)
    {
        await using var connection = await db.OpenConnectionAsync(ct);
        await using var command = new MySqlCommand("""
            SELECT u.email, p.display_name, COALESCE(p.avatar, 'dawn'), p.birth_year, p.height_cm, p.weight_kg,
                   (SELECT COUNT(*) FROM sessions s WHERE s.user_id=u.id AND s.id<>@session
                    AND s.revoked_at IS NULL AND s.expires_at > UTC_TIMESTAMP(6))
            FROM users u LEFT JOIN user_profiles p ON p.user_id=u.id WHERE u.id=@user
            """, connection);
        command.Parameters.AddWithValue("@user", user);
        command.Parameters.AddWithValue("@session", session);
        await using var reader = await command.ExecuteReaderAsync(ct);
        if (!await reader.ReadAsync(ct)) throw new InvalidOperationException("Account unavailable.");
        return new Profile(reader.GetString(0), new ProfileFields(
            reader.IsDBNull(1) ? null : reader.GetString(1), reader.GetString(2),
            reader.IsDBNull(3) ? null : reader.GetInt32(3),
            reader.IsDBNull(4) ? null : reader.GetInt32(4),
            reader.IsDBNull(5) ? null : reader.GetDecimal(5)
        ), reader.GetInt32(6));
    }

    public async Task SaveAsync(long user, ProfileFields fields, CancellationToken ct)
    {
        await using var connection = await db.OpenConnectionAsync(ct);
        await using var command = new MySqlCommand("""
            INSERT INTO user_profiles (user_id, display_name, avatar, birth_year, height_cm, weight_kg)
            VALUES (@user, @name, @avatar, @year, @height, @weight)
            ON DUPLICATE KEY UPDATE display_name=@name, avatar=@avatar, birth_year=@year,
                                    height_cm=@height, weight_kg=@weight
            """, connection);
        command.Parameters.AddWithValue("@user", user);
        command.Parameters.AddWithValue("@name", fields.DisplayName);
        command.Parameters.AddWithValue("@avatar", fields.Avatar);
        command.Parameters.AddWithValue("@year", fields.BirthYear);
        command.Parameters.AddWithValue("@height", fields.HeightCm);
        command.Parameters.AddWithValue("@weight", fields.WeightKg);
        await command.ExecuteNonQueryAsync(ct);
    }

    public async Task SignOutOthersAsync(long user, string session, CancellationToken ct)
    {
        await using var connection = await db.OpenConnectionAsync(ct);
        await using var command = new MySqlCommand("""
            UPDATE sessions SET revoked_at=UTC_TIMESTAMP(6) WHERE user_id=@user AND id<>@session
            AND revoked_at IS NULL AND expires_at > UTC_TIMESTAMP(6)
            """, connection);
        command.Parameters.AddWithValue("@user", user);
        command.Parameters.AddWithValue("@session", session);
        await command.ExecuteNonQueryAsync(ct);
    }

    public async Task<Goals> ReadGoalsAsync(long user, CancellationToken ct)
    {
        await using var connection = await db.OpenConnectionAsync(ct);
        await using var command = new MySqlCommand(
            "SELECT sleep_min, exercise_min FROM wellness_goals WHERE user_id=@user", connection);
        command.Parameters.AddWithValue("@user", user);
        await using var reader = await command.ExecuteReaderAsync(ct);
        if (!await reader.ReadAsync(ct)) return new Goals(null, null);
        return new Goals(reader.IsDBNull(0) ? null : reader.GetInt32(0),
                         reader.IsDBNull(1) ? null : reader.GetInt32(1));
    }

    public async Task SaveGoalsAsync(long user, Goals goals, CancellationToken ct)
    {
        await using var connection = await db.OpenConnectionAsync(ct);
        await using var command = new MySqlCommand("""
            INSERT INTO wellness_goals (user_id, sleep_min, exercise_min)
            VALUES (@user, @sleep, @exercise)
            ON DUPLICATE KEY UPDATE sleep_min=@sleep, exercise_min=@exercise
            """, connection);
        command.Parameters.AddWithValue("@user", user);
        command.Parameters.AddWithValue("@sleep", goals.SleepMin);
        command.Parameters.AddWithValue("@exercise", goals.ExerciseMin);
        await command.ExecuteNonQueryAsync(ct);
    }
}
