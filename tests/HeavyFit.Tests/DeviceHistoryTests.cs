using System.Net;
using System.Net.Http.Json;
using ChannelMediator;
using HeavyFit.Contracts;
using HeavyFit.Contracts.Models;
using HeavyFit.Contracts.Models.Family;
using HeavyFit.Web.Services;
using HeavyFit.Core.Data;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.DependencyInjection;

namespace HeavyFit.Tests;

public sealed class DeviceHistoryTests
{
    [Fact]
    public async Task FreeSessionsAreBoundToTheDeviceAndRetriedOnlyOnce()
    {
        await using var server = new FamilyServer();
        var member = await server.AddMember(true);
        var (phone, _) = await server.Phone(member);
        var (other, _) = await server.Phone(await server.AddMember(name: "Alex"));
        var browser = await server.ApprovedBrowserPrincipal(member);
        var now = server.Clock.Now;
        var workout = new
        {
            id = Guid.NewGuid(), title = "Basic-Fit", partial = true,
            startedAtUtc = now.AddMinutes(-14), finishedAtUtc = now,
            exercises = new[] { new { exerciseId = "press", name = "Presse", completedSets = 1, repetitions = 12 } }
        };
        const string url = "/api/v1/workouts";
        Assert.Equal(HttpStatusCode.Unauthorized, (await server.Browser().PostAsJsonAsync(url, workout)).StatusCode);
        for (int i = 0; i < 2; i++)
            Assert.True((await phone.PostAsJsonAsync(url, workout)).IsSuccessStatusCode);
        Assert.Equal(HttpStatusCode.Conflict, (await other.PostAsJsonAsync(url, workout)).StatusCode);
        Assert.Equal(HttpStatusCode.Conflict, (await phone.PostAsJsonAsync(url, workout with { title = "Autre" })).StatusCode);
        Assert.Equal(HttpStatusCode.BadRequest, (await phone.PostAsJsonAsync(url, workout with { id = Guid.NewGuid(), exercises = [] })).StatusCode);
        Assert.Equal(HttpStatusCode.BadRequest, (await phone.PostAsJsonAsync(url, workout with { id = Guid.NewGuid(), exercises = [workout.exercises[0] with { completedSets = 0 }] })).StatusCode);
        await server.Plan(phone, member);
        await using var scope = server.Services.CreateAsyncScope();
        var data = (await scope.ServiceProvider.GetRequiredService<IMediator>().GetDashboard(browser)).Value!;
        Assert.Empty(data.Programs);
        var saved = Assert.Single(data.Results);
        Assert.Null(saved.ProgramDayId);
        Assert.Equal(member.Id, saved.MemberId);
        Assert.Equal("Téléphone de test", saved.DeviceName);
        Assert.Equal("partial", saved.Status);
        Assert.Equal("Presse", Assert.Single(saved.Exercises).Name);
    }

    [Fact]
    public async Task MigrationPreservesEarlierDeviceSessionsAndRetryIdentity()
    {
        await using var server = new FamilyServer();
        var member = await server.AddMember(true);
        var (phone, _) = await server.Phone(member);
        var (_, program) = await server.Plan(phone, member);
        var result = server.Submission(program);
        const string url = "/api/v1/workouts";
        Assert.True((await phone.PostAsJsonAsync(url, result)).IsSuccessStatusCode);
        await using var scope = server.Services.CreateAsyncScope();
        await using var db = await scope.ServiceProvider.GetRequiredService<IDbContextFactory<FamilyDb>>().CreateDbContextAsync();
        await db.Database.MigrateAsync("20261108170554_EquipmentCatalogue");
        await db.Database.MigrateAsync();
        Assert.True((await phone.PostAsJsonAsync(url, result)).IsSuccessStatusCode);
        var saved = await db.Results.SingleAsync();
        Assert.Equal(result.ProgramDayId, saved.ProgramDayId);
        Assert.Equal(result.Id, saved.Id);
        Assert.False(saved.FromAgent);
        Assert.Null(saved.DeviceName);

        var free = result with { Id = Guid.NewGuid(), ProgramDayId = null };
        Assert.True((await phone.PostAsJsonAsync(url, free)).IsSuccessStatusCode);
        var error = await Assert.ThrowsAsync<Microsoft.Data.Sqlite.SqliteException>(() =>
            db.Database.MigrateAsync("20261108170554_EquipmentCatalogue"));
        Assert.Contains("cannot_downgrade_with_free_sessions", error.Message);
        Assert.Equal(2, await db.Results.CountAsync());
    }

    [Fact]
    public void HistoryUsesParisStartDayAndOnlyPerformedSets()
    {
        var start = DateTimeOffset.Parse("2026-07-01T22:15:00Z");
        var first = new WorkoutResultView(Guid.NewGuid(), Guid.NewGuid(), null, start, start.AddMinutes(10), "partial",
            [new("a", 0, Skipped: true), new("b", 2, Skipped: true)]);
        var second = first with { Id = Guid.NewGuid(), StartedAtUtc = start.AddMinutes(11), FinishedAtUtc = start.AddMinutes(15) };
        var history = new WorkoutHistory([first, second, first with { Status = "abandoned" },
            first with { Exercises = [new("c", 0)] }, first with { FinishedAtUtc = start.AddHours(1) }], start.AddMinutes(30));
        var entries = history.ByDate[new(2026, 7, 2)].ToList();
        Assert.Equal(2, entries.Count);
        Assert.Equal(second.Id, entries[0].Result.Id);
        Assert.Equal("b", Assert.Single(entries[1].Exercises).ExerciseId);
        Assert.Equal(4, history.ByMember[first.MemberId].Sum(s => s.Sets));
    }
}
