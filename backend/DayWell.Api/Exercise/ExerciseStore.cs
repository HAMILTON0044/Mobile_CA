using MySqlConnector;

namespace DayWell.Exercise;

// Author: C. Keep table setup on service startup, after the user schema exists.
internal sealed class ExerciseSchema(MySqlDataSource db) : IHostedService
{
    public async Task StartAsync(CancellationToken ct)
    {
        var sql = await File.ReadAllTextAsync(Path.Combine(AppContext.BaseDirectory, "Database", "records.sql"), ct);
        await using var command = db.CreateCommand(sql);
        await command.ExecuteNonQueryAsync(ct);
    }

    public Task StopAsync(CancellationToken ct) => Task.CompletedTask;
}

// Author: C. All operations are scoped to the signed-in user and exercise records.
internal sealed class ExerciseStore(MySqlDataSource db)
{
    private const string Select = """
        SELECT id, version, record_day, duration_min, activity, note
        FROM wellness_records
        WHERE user_id=@user AND kind='exercise' AND deleted_at IS NULL
        """;

    private static WellnessRecord Read(MySqlDataReader row) => new(
        row.GetInt64("id"), row.GetInt32("version"), "exercise",
        DateOnly.FromDateTime(row.GetDateTime("record_day")), row.GetInt32("duration_min"),
        row.GetString("activity"), row.IsDBNull(row.GetOrdinal("note")) ? null : row.GetString("note"));

    public async Task<WellnessRecord?> Get(long user, long id, CancellationToken ct)
    {
        await using var connection = await db.OpenConnectionAsync(ct);
        await using var command = new MySqlCommand(Select + " AND id=@id", connection);
        command.Parameters.AddWithValue("@user", user);
        command.Parameters.AddWithValue("@id", id);
        await using var reader = await command.ExecuteReaderAsync(ct);
        return await reader.ReadAsync(ct) ? Read(reader) : null;
    }

    public async Task<List<WellnessRecord>> List(long user, string? from, string? to,
        string? cursorDay, long cursorId, int limit, CancellationToken ct)
    {
        await using var connection = await db.OpenConnectionAsync(ct);
        await using var command = new MySqlCommand(Select + """

              AND (@from IS NULL OR record_day>=@from) AND (@to IS NULL OR record_day<=@to)
              AND (@day IS NULL OR record_day<@day OR (record_day=@day AND id<@id))
            ORDER BY record_day DESC, id DESC LIMIT @count
            """, connection);
        command.Parameters.AddWithValue("@user", user);
        command.Parameters.AddWithValue("@from", from);
        command.Parameters.AddWithValue("@to", to);
        command.Parameters.AddWithValue("@day", cursorDay);
        command.Parameters.AddWithValue("@id", cursorId);
        command.Parameters.AddWithValue("@count", limit + 1);
        await using var reader = await command.ExecuteReaderAsync(ct);
        var items = new List<WellnessRecord>();
        while (await reader.ReadAsync(ct)) items.Add(Read(reader));
        return items;
    }

    private static void Bind(MySqlCommand command, long user, ExerciseInput input)
    {
        command.Parameters.AddWithValue("@user", user);
        command.Parameters.AddWithValue("@day", input.RecordDay);
        command.Parameters.AddWithValue("@minutes", input.DurationMin);
        command.Parameters.AddWithValue("@activity", input.Activity!.Trim());
        command.Parameters.AddWithValue("@note", input.Note);
    }

    public async Task<(WellnessRecord? Record, bool Created)> Create(long user, ExerciseInput input, CancellationToken ct)
    {
        await using var connection = await db.OpenConnectionAsync(ct);
        await using var command = new MySqlCommand("""
            INSERT INTO wellness_records(user_id, kind, record_day, duration_min, activity, note, request_id)
            VALUES (@user, 'exercise', @day, @minutes, @activity, @note, @request)
            """, connection);
        Bind(command, user, input);
        command.Parameters.AddWithValue("@request", Guid.Parse(input.RequestId!).ToString("D"));
        try
        {
            await command.ExecuteNonQueryAsync(ct);
            return (AsRecord(command.LastInsertedId, 1, input), true);
        }
        catch (MySqlException e) when (e.Number == 1062)
        {
            // The unique key also serialises two simultaneous retries. Never resurrect a deletion.
            command.CommandText = Select + " AND request_id=@request";
            await using var reader = await command.ExecuteReaderAsync(ct);
            return (await reader.ReadAsync(ct) ? Read(reader) : null, false);
        }
    }

    private static WellnessRecord AsRecord(long id, int version, ExerciseInput input) =>
        new(id, version, "exercise", DateOnly.ParseExact(input.RecordDay!, "yyyy-MM-dd",
            System.Globalization.CultureInfo.InvariantCulture), input.DurationMin, input.Activity!.Trim(), input.Note);

    public async Task<WellnessRecord?> Update(long user, long id, ExerciseInput input, CancellationToken ct)
    {
        await using var connection = await db.OpenConnectionAsync(ct);
        await using var command = new MySqlCommand("""
            UPDATE wellness_records
            SET record_day=@day, duration_min=@minutes, activity=@activity, note=@note, version=version+1
            WHERE user_id=@user AND id=@id AND kind='exercise' AND version=@version AND deleted_at IS NULL
            """, connection);
        Bind(command, user, input);
        command.Parameters.AddWithValue("@id", id);
        command.Parameters.AddWithValue("@version", input.Version);
        return await command.ExecuteNonQueryAsync(ct) == 1 ? AsRecord(id, input.Version!.Value + 1, input) : null;
    }

    public async Task<bool> Delete(long user, long id, int version, CancellationToken ct)
    {
        await using var connection = await db.OpenConnectionAsync(ct);
        await using var command = new MySqlCommand("""
            UPDATE wellness_records SET deleted_at=UTC_TIMESTAMP(6), activity='Deleted', note=NULL,
                version=version+1
            WHERE user_id=@user AND id=@id AND kind='exercise' AND version=@version AND deleted_at IS NULL
            """, connection);
        command.Parameters.AddWithValue("@user", user);
        command.Parameters.AddWithValue("@id", id);
        command.Parameters.AddWithValue("@version", version);
        return await command.ExecuteNonQueryAsync(ct) == 1;
    }
}
