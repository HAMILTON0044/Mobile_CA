using Microsoft.AspNetCore.Identity;
using MySqlConnector;

namespace DayWell.Auth;

// Author: A
internal sealed class AuthStore(MySqlDataSource db, IPasswordHasher<string> hasher)
{
    // Verify a real hash even when the account is unknown.
    private readonly string dummyHash = hasher.HashPassword("", Guid.NewGuid().ToString());

    public async Task InitializeAsync(IConfiguration config)
    {
        var sql = await File.ReadAllTextAsync(Path.Combine(AppContext.BaseDirectory, "Database", "auth.sql"));
        await using var connection = await db.OpenConnectionAsync();
        await using var schema = new MySqlCommand(sql, connection);
        await schema.ExecuteNonQueryAsync();

        foreach (var name in new[] { "alice", "bob" })
        {
            var password = config[$"Demo:{name}"];
            if (string.IsNullOrEmpty(password)) continue;
            if (password.Length is < 12 or > 256)
                throw new InvalidOperationException("Use 12–256 characters for demo passwords.");
            var email = $"{name}@example.com";
            await using var insert = new MySqlCommand("""
                INSERT INTO users(email,password_hash) VALUES (@email,@hash)
                ON DUPLICATE KEY UPDATE id=id
                """, connection);
            insert.Parameters.AddWithValue("@email", email);
            insert.Parameters.AddWithValue("@hash", hasher.HashPassword(email, password));
            await insert.ExecuteNonQueryAsync();
        }
    }

    public async Task<long?> RegisterAsync(string email, string password, CancellationToken ct)
    {
        var hash = hasher.HashPassword(email, password);
        await using var connection = await db.OpenConnectionAsync(ct);
        await using var insert = new MySqlCommand(
            "INSERT INTO users(email,password_hash) VALUES (@email,@hash)", connection);
        insert.Parameters.AddWithValue("@email", email);
        insert.Parameters.AddWithValue("@hash", hash);
        try
        {
            await insert.ExecuteNonQueryAsync(ct);
            return insert.LastInsertedId;
        }
        catch (MySqlException e) when (e.Number == 1062) { return null; }
    }

    public async Task<(long? UserId, bool KnownEmail)> VerifyAsync(string email, string password, CancellationToken ct)
    {
        long? id = null;
        var hash = dummyHash;
        await using (var connection = await db.OpenConnectionAsync(ct))
        await using (var query = new MySqlCommand("SELECT id, password_hash FROM users WHERE email=@email", connection))
        {
            query.Parameters.AddWithValue("@email", email);
            await using var reader = await query.ExecuteReaderAsync(ct);
            if (await reader.ReadAsync(ct))
            {
                id = reader.GetInt64(0);
                hash = reader.GetString(1);
            }
        }
        var result = hasher.VerifyHashedPassword(email, hash, password);
        return (result == PasswordVerificationResult.Failed ? null : id, id.HasValue);
    }

    public async Task CreateSessionAsync(string session, long user, DateTime expires, CancellationToken ct)
    {
        await using var connection = await db.OpenConnectionAsync(ct);
        await using var insert = new MySqlCommand("""
            INSERT INTO sessions(id,user_id,expires_at) VALUES (@id,@user,@expires)
            """, connection);
        insert.Parameters.AddWithValue("@id", session);
        insert.Parameters.AddWithValue("@user", user);
        insert.Parameters.AddWithValue("@expires", expires);
        await insert.ExecuteNonQueryAsync(ct);
    }

    public async Task<bool> IsActiveAsync(string session, long user, CancellationToken ct)
    {
        await using var connection = await db.OpenConnectionAsync(ct);
        await using var query = new MySqlCommand("""
            SELECT 1 FROM sessions WHERE id=@id AND user_id=@user
              AND revoked_at IS NULL AND expires_at > UTC_TIMESTAMP(6)
            """, connection);
        query.Parameters.AddWithValue("@id", session);
        query.Parameters.AddWithValue("@user", user);
        return await query.ExecuteScalarAsync(ct) != null;
    }

    public async Task RevokeAsync(string session, long user, CancellationToken ct)
    {
        await using var connection = await db.OpenConnectionAsync(ct);
        await using var update = new MySqlCommand("""
            UPDATE sessions SET revoked_at=UTC_TIMESTAMP(6)
            WHERE id=@id AND user_id=@user AND revoked_at IS NULL
            """, connection);
        update.Parameters.AddWithValue("@id", session);
        update.Parameters.AddWithValue("@user", user);
        await update.ExecuteNonQueryAsync(ct);
    }
}
