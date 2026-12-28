using DayWell.Exercise;
using Microsoft.AspNetCore.Identity;
using MySqlConnector;

// Author: D. Invoked only by the local CLI, never from an HTTP endpoint.
internal static class LocalDemo
{
    private const string Email = "demo@daywell.com";

    public static async Task RunAsync(IServiceProvider services, bool reset)
    {
        var config = services.GetRequiredService<IConfiguration>();
        var target = new MySqlConnectionStringBuilder(config.GetConnectionString("DayWell")
            ?? throw new InvalidOperationException("Missing DayWell database configuration."));
        if (target.Server != "127.0.0.1" || target.Port != 13306 ||
            target.Database != "daywell" || target.UserID != "daywell")
            throw new InvalidOperationException("Demo data requires the dedicated local DayWell database.");

        var db = services.GetRequiredService<MySqlDataSource>();
        if (!reset)
        {
            // The records schema normally runs later, when the web host starts.
            await new ExerciseSchema(db).StartAsync(CancellationToken.None);
            await using var schema = db.CreateCommand("""
                CREATE TABLE IF NOT EXISTS local_demo_users (
                    user_id BIGINT PRIMARY KEY,
                    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
                ) ENGINE=InnoDB
                """);
            await schema.ExecuteNonQueryAsync();
        }

        await using var connection = await db.OpenConnectionAsync();
        await using var transaction = await connection.BeginTransactionAsync();
        await using var cmd = new MySqlCommand("", connection, transaction);
        cmd.Parameters.AddWithValue("@email", Email);
        // Never adopt an account just because someone registered the same email.
        cmd.CommandText = """
            SELECT COALESCE(d.user_id, 0) FROM users u
            LEFT JOIN local_demo_users d ON d.user_id=u.id
            WHERE u.email=@email FOR UPDATE
            """;
        var existing = await cmd.ExecuteScalarAsync();
        long user;
        if (reset)
        {
            user = Convert.ToInt64(existing);
            if (user <= 0) throw new InvalidOperationException("No managed demo account. Nothing was reset.");
            cmd.Parameters.AddWithValue("@user", user);
            cmd.CommandText = """
                DELETE FROM wellness_records WHERE user_id=@user;
                DELETE FROM wellness_goals WHERE user_id=@user;
                DELETE FROM user_profiles WHERE user_id=@user;
                """;
            await cmd.ExecuteNonQueryAsync();
        }
        else
        {
            if (existing != null)
            {
                Console.WriteLine(Convert.ToInt64(existing) == 0
                    ? "Demo email already in use by an unmanaged account. Skipping sample data."
                    : "Local demo already exists. Keeping current data.");
                return;
            }
            var password = config["Demo:localPassword"];
            if (password is not { Length: >= 12 and <= 256 })
                throw new InvalidOperationException("Missing or invalid local demo password.");
            var hasher = services.GetRequiredService<IPasswordHasher<string>>();
            cmd.CommandText = "INSERT INTO users(email,password_hash) VALUES (@email,@hash)";
            cmd.Parameters.AddWithValue("@hash", hasher.HashPassword(Email, password));
            await cmd.ExecuteNonQueryAsync();
            user = cmd.LastInsertedId;
            cmd.Parameters.AddWithValue("@user", user);
            cmd.CommandText = "INSERT INTO local_demo_users(user_id) VALUES (@user)";
            await cmd.ExecuteNonQueryAsync();
        }

        cmd.CommandText = """
            INSERT INTO user_profiles(user_id,display_name,avatar) VALUES (@user,'Alex','dawn');
            INSERT INTO wellness_goals(user_id,sleep_min,exercise_min) VALUES (@user,480,60);
            """;
        await cmd.ExecuteNonQueryAsync();
        var today = DateTimeOffset.UtcNow.ToOffset(TimeSpan.FromHours(8)).Date;
        await InsertRecordsAsync(cmd, today);
        await transaction.CommitAsync();
        Console.WriteLine($"Local demo ready: {Email}, {today.AddDays(-29):yyyy-MM-dd} to {today:yyyy-MM-dd}.");
    }

    // Day zero is today in Singapore. Four rest days balance four two-workout days.
    private static async Task InsertRecordsAsync(MySqlCommand cmd, DateTime today)
    {
        int[] sleep = [
            450, 495, 390, 465, 540, 485, 510, 435, 420, 380,
            405, 500, 480, 525, 490, 470, 455, 435, 505, 515,
            495, 465, 485, 420, 460, 490, 510, 450, 475, 500
        ];
        (string Activity, int Minutes)[] workouts = [
            ("Running", 30), ("Swimming", 60), ("Cycling", 45), ("Walking", 30),
            ("Running", 50), ("Cycling", 75), ("Walking", 40), ("Swimming", 45)
        ];
        cmd.CommandText = """
            INSERT INTO wellness_records(user_id,kind,record_day,duration_min,activity,note,request_id)
            VALUES (@user,@kind,@day,@minutes,@activity,@note,@request)
            """;
        foreach (var name in new[] { "@kind", "@day", "@minutes", "@activity", "@note", "@request" })
            cmd.Parameters.AddWithValue(name, DBNull.Value);

        async Task Add(int minutes, string? activity, string note)
        {
            cmd.Parameters["@kind"].Value = activity == null ? "sleep" : "exercise";
            cmd.Parameters["@minutes"].Value = minutes;
            cmd.Parameters["@activity"].Value = (object?)activity ?? DBNull.Value;
            cmd.Parameters["@note"].Value = note;
            cmd.Parameters["@request"].Value = Guid.NewGuid().ToString("D");
            await cmd.ExecuteNonQueryAsync();
        }

        for (int i = sleep.Length - 1; i >= 0; i--)
        {
            cmd.Parameters["@day"].Value = today.AddDays(-i);
            await Add(sleep[i], null, i switch {
                0 => "Went to bed a little late", 1 => "Slept well", 2 => "Busy studying",
                3 => "Feeling refreshed", 4 => "Slept in",
                _ when sleep[i] < 430 => "Late study session",
                _ when sleep[i] >= 480 => "Woke up rested",
                _ => "Early start today"
            });
            if (i % 7 == 5) continue;
            var (activity, minutes) = workouts[i % workouts.Length];
            await Add(minutes, activity, activity switch {
                "Running" => "Morning run in the park", "Swimming" => "Laps at the pool",
                "Cycling" => "Riverside ride", _ => "Walk after lunch"
            });
            if (i is 0 or 7 or 14 or 21) await Add(15, "Walking", "Evening stroll");
        }
    }
}
