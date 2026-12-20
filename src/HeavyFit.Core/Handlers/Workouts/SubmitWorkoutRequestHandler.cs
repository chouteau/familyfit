using ChannelMediator;
using HeavyFit.Contracts;
using HeavyFit.Contracts.Models;
using HeavyFit.Contracts.Models.Workouts;
using HeavyFit.Core.Data;
using HeavyFit.Core.Services;
using Microsoft.EntityFrameworkCore;

namespace HeavyFit.Core.Handlers.Workouts;

public sealed class SubmitWorkoutRequestHandler(IDbContextFactory<FamilyDb> factory, AuthService auth, IMediator mediator, TimeProvider clock)
    : AuthorizedHandler<SubmitWorkoutRequest, WorkoutResultView>(auth, mediator)
{
    protected override async Task<Outcome<WorkoutResultView>> Execute(SubmitWorkoutRequest request, Actor actor, CancellationToken ct)
    {
        var input = request.Input;
        if (input == null || input.Id == Guid.Empty || input.ProgramDayId == Guid.Empty ||
            input.Exercises == null || input.Exercises.Count > (input.ProgramDayId.HasValue ? 20 : 100) ||
            input.Exercises.Any(x => x == null || string.IsNullOrWhiteSpace(x.ExerciseId) ||
                x.ExerciseId.Length > 120 || x.Name?.Length > 160) || input.Title?.Length > 160)
            return Outcome<WorkoutResultView>.Fail("Résultat de séance invalide.");
        if (input.StartedAtUtc == default || input.FinishedAtUtc < input.StartedAtUtc || input.FinishedAtUtc > clock.GetUtcNow().AddMinutes(5)) return Outcome<WorkoutResultView>.Fail("Les horaires de la séance sont incohérents. Vérifie l’heure du téléphone.");
        // Keep the original canonical form for retrying pending results from older phones.
        var normalized = input with
        {
            StartedAtUtc = input.StartedAtUtc.ToUniversalTime(),
            FinishedAtUtc = input.FinishedAtUtc.ToUniversalTime(),
            Exercises = input.ProgramDayId == null ? input.Exercises : input.Exercises.OrderBy(x => x.ExerciseId).ToList()
        };
        var hash = AuthService.Hash(JsonDefaults.Write(normalized));
        await using var db = await factory.CreateDbContextAsync(ct);
        await using var tx = await db.Database.BeginTransactionAsync(System.Data.IsolationLevel.Serializable, ct);
        var existing = await db.Results.AsNoTracking().SingleOrDefaultAsync(x => x.Id == input.Id, ct);
        if (existing != null)
        {
            if (existing.MemberId != actor.MemberId || existing.PayloadHash != hash) return Outcome<WorkoutResultView>.Fail("Cet identifiant correspond déjà à un autre résultat.", 409);
            return Outcome<WorkoutResultView>.Ok(ReadModels.Result(existing));
        }
        var status = "completed";
        var snapshot = "{}";
        foreach (var performance in input.Exercises)
        {
            if (performance.CompletedSets < 0 || performance.Repetitions is < 0 or > 2000 ||
                performance.DurationSeconds is < 0 or > 43200 || performance.WeightKg is < 0 or > 1000 ||
                (performance.WeightKg != null && !double.IsFinite(performance.WeightKg.Value)))
                return Outcome<WorkoutResultView>.Fail("Le détail d’un exercice est invalide.");
        }

        if (input.ProgramDayId is { } dayId)
        {
            var day = await db.Days.AsNoTracking().SingleOrDefaultAsync(x => x.Id == dayId, ct);
            if (day == null || day.IsRest) return Outcome<WorkoutResultView>.Fail("Cette séance n’existe pas ou correspond à un jour de repos.", 404);
            var program = await db.Programs.AsNoTracking().SingleAsync(x => x.Id == day.ProgramId, ct);
            if (program.MemberId != actor.MemberId || program.State == "draft") return Outcome<WorkoutResultView>.Fail("Cette séance ne fait pas partie de ton programme validé.", 403);
            var prescribed = day.Exercises;
            if (input.Exercises.Select(x => x.ExerciseId).Distinct().Count() != input.Exercises.Count)
                return Outcome<WorkoutResultView>.Fail("Un exercice apparaît plusieurs fois dans le résultat.");
            if (input.Exercises.Any(x => !prescribed.Any(p => p.ExerciseId == x.ExerciseId && x.CompletedSets <= p.Sets)))
                return Outcome<WorkoutResultView>.Fail("Le détail d’un exercice est invalide.");
            var completed = prescribed.All(p => input.Exercises.Any(x => x.ExerciseId == p.ExerciseId && !x.Skipped && x.CompletedSets == p.Sets));
            status = completed ? "completed" : input.Exercises.Any(x => x.CompletedSets > 0) ? "partial" : "abandoned";
            snapshot = JsonDefaults.Write(ReadModels.Day(day, await db.Exercises.AsNoTracking().ToListAsync(ct), await db.Locations.AsNoTracking().ToListAsync(ct)));
        }
        else
        {
            if (actor.AgentId != null || actor.SessionId != null || actor.DeviceId == Guid.Empty)
                return Outcome<WorkoutResultView>.Fail("Seul un appareil associé peut transmettre une séance libre.", 403);
            if (input.Exercises.Count == 0 || input.Exercises.Any(x => x.Skipped || x.CompletedSets is < 1 or > 100))
                return Outcome<WorkoutResultView>.Fail("Indique uniquement les séries réalisées.");
            status = input.Partial ? "partial" : "completed";
        }
        var deviceName = actor.AgentId == null
            ? await db.Devices.Where(d => d.Id == actor.DeviceId && d.MemberId == actor.MemberId).Select(d => d.Name).SingleOrDefaultAsync(ct)
            : null;
        var result = new WorkoutResult
        {
            Id = input.Id, MemberId = actor.MemberId, ProgramDayId = input.ProgramDayId, Title = input.Title?.Trim(),
            DeviceName = deviceName, FromAgent = actor.AgentId != null, Status = status,
            StartedAtUtc = normalized.StartedAtUtc, FinishedAtUtc = normalized.FinishedAtUtc, ReceivedAtUtc = clock.GetUtcNow(),
            PerformanceJson = JsonDefaults.Write(input.Exercises), SnapshotJson = snapshot, PayloadHash = hash
        };
        db.Results.Add(result);
        await db.SaveChangesAsync(ct); await tx.CommitAsync(ct);
        return Outcome<WorkoutResultView>.Ok(ReadModels.Result(result));
    }
}
