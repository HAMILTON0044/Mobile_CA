using MySqlConnector;

namespace DayWell.Chat;

// Author: lycalyc
internal record ChatSummary(string SessionId, string Title, long LastId);
internal record SavedChat(string SessionId, string Question, string Reply, long Id, long ParentId);

// Author: lycalyc
internal sealed class ChatStore(MySqlDataSource db) : IHostedService
{
    public async Task StartAsync(CancellationToken ct)
    {
        var path = Path.Combine(AppContext.BaseDirectory, "Database", "chat.sql");
        await using var connection = await db.OpenConnectionAsync(ct);
        await using var cmd = connection.CreateCommand();
        cmd.CommandText = await File.ReadAllTextAsync(path, ct);
        await cmd.ExecuteNonQueryAsync(ct);
    }

    public Task StopAsync(CancellationToken ct) => Task.CompletedTask;

    public async Task<List<ChatSummary>> Sessions(long user, CancellationToken ct)
    {
        await using var connection = await db.OpenConnectionAsync(ct);
        await using var cmd = connection.CreateCommand();
        cmd.CommandText = """
            SELECT t.session_key, LEFT(t.question, 60), s.last_id
            FROM (SELECT session_key, MIN(id) first_id, MAX(id) last_id FROM chat_turns
                  WHERE user_id=@user GROUP BY session_key) s
            JOIN chat_turns t ON t.id=s.first_id AND t.user_id=@user ORDER BY s.last_id DESC
            """;
        cmd.Parameters.AddWithValue("@user", user);
        await using var reader = await cmd.ExecuteReaderAsync(ct);
        var rows = new List<ChatSummary>();
        while (await reader.ReadAsync(ct)) rows.Add(new(reader.GetString(0), reader.GetString(1), reader.GetInt64(2)));
        return rows;
    }

    public async Task<List<ChatTurn>> Read(long user, string session, int limit, CancellationToken ct)
    {
        await using var connection = await db.OpenConnectionAsync(ct);
        await using var cmd = connection.CreateCommand();
        cmd.CommandText = """
            SELECT id, question, answer FROM chat_turns WHERE user_id=@user AND session_key=@session
            ORDER BY id DESC LIMIT @limit
            """;
        cmd.Parameters.AddWithValue("@user", user);
        cmd.Parameters.AddWithValue("@session", session);
        cmd.Parameters.AddWithValue("@limit", limit);
        await using var reader = await cmd.ExecuteReaderAsync(ct);
        var rows = new List<ChatTurn>();
        while (await reader.ReadAsync(ct)) rows.Add(new(reader.GetInt64(0), reader.GetString(1), reader.GetString(2)));
        rows.Reverse();
        return rows;
    }

    public async Task<SavedChat?> Find(long user, string request, CancellationToken ct)
    {
        await using var connection = await db.OpenConnectionAsync(ct);
        await using var cmd = connection.CreateCommand();
        cmd.CommandText = """
            SELECT session_key, question, answer, id, parent_id FROM chat_turns
            WHERE user_id=@user AND request_key=@request
            """;
        cmd.Parameters.AddWithValue("@user", user);
        cmd.Parameters.AddWithValue("@request", request);
        await using var reader = await cmd.ExecuteReaderAsync(ct);
        return await reader.ReadAsync(ct) ? new(reader.GetString(0), reader.GetString(1), reader.GetString(2),
            reader.GetInt64(3), reader.GetInt64(4)) : null;
    }

    // Insert only if the parent still exists. A concurrent delete must not resurrect the conversation.
    public async Task<long?> Save(long user, string session, string request, long parent,
        string question, string answer, CancellationToken ct)
    {
        await using var connection = await db.OpenConnectionAsync(ct);
        await using var cmd = connection.CreateCommand();
        cmd.CommandText = """
            INSERT INTO chat_turns(user_id,session_key,request_key,parent_id,question,answer)
            VALUES (@user,@session,@request,@parent,@question,@answer)
            """;
        cmd.Parameters.AddWithValue("@user", user);
        cmd.Parameters.AddWithValue("@session", session);
        cmd.Parameters.AddWithValue("@request", request);
        cmd.Parameters.AddWithValue("@parent", parent);
        cmd.Parameters.AddWithValue("@question", question);
        cmd.Parameters.AddWithValue("@answer", answer);
        await using var transaction = await connection.BeginTransactionAsync(ct);
        cmd.Transaction = transaction;
        if (parent != 0)
        {
            await using var check = new MySqlCommand("""
                SELECT id FROM chat_turns WHERE user_id=@user AND session_key=@session AND id=@parent FOR UPDATE
                """, connection, transaction);
            check.Parameters.AddWithValue("@user", user);
            check.Parameters.AddWithValue("@session", session);
            check.Parameters.AddWithValue("@parent", parent);
            if (await check.ExecuteScalarAsync(ct) == null) return null;
        }
        try
        {
            await cmd.ExecuteNonQueryAsync(ct);
            await transaction.CommitAsync(ct);
            return cmd.LastInsertedId;
        }
        catch (MySqlException ex) when (ex.Number == 1062) { return null; }
    }

    public async Task<bool> Delete(long user, string session, CancellationToken ct)
    {
        await using var connection = await db.OpenConnectionAsync(ct);
        await using var cmd = connection.CreateCommand();
        cmd.CommandText = "DELETE FROM chat_turns WHERE user_id=@user AND session_key=@session";
        cmd.Parameters.AddWithValue("@user", user);
        cmd.Parameters.AddWithValue("@session", session);
        return await cmd.ExecuteNonQueryAsync(ct) > 0;
    }
}
