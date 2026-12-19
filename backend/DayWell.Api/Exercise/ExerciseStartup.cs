using DayWell.Exercise;

[assembly: HostingStartup(typeof(ExerciseStartup))]

namespace DayWell.Exercise;

// Author: C. ASP.NET Core discovers this in the host assembly.
// Keep registration inside Exercise until the team centralises the record routes.
public sealed class ExerciseStartup : IHostingStartup
{
    public void Configure(IWebHostBuilder builder)
    {
        builder.ConfigureServices(services =>
        {
            services.AddSingleton<ExerciseStore>();
            services.AddHostedService<ExerciseSchema>();
            services.AddTransient<IStartupFilter, ExerciseRoutes>();
        });
    }
}

internal sealed class ExerciseSchema(ExerciseStore store, IWebHostEnvironment host) : IHostedService
{
    public Task StartAsync(CancellationToken ct) => store.InitializeAsync(host.ContentRootPath, ct);
    public Task StopAsync(CancellationToken ct) => Task.CompletedTask;
}

internal sealed class ExerciseRoutes : IStartupFilter
{
    public Action<IApplicationBuilder> Configure(Action<IApplicationBuilder> next) => app =>
    {
        next(app);
        app.UseEndpoints(routes =>
            routes.MapGroup("/api/v1").RequireAuthorization().MapExerciseRecords());
    };
}
