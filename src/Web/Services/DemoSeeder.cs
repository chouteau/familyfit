using HeavyFit.Contracts;
using HeavyFit.Contracts.Models;
using HeavyFit.Core.Data;
using HeavyFit.Core.Services;
using Microsoft.EntityFrameworkCore;

namespace HeavyFit.Web.Services;

public static class DemoSeeder
{
    public static async Task SeedAsync(FamilyDb db, TimeProvider clock)
    {
        if (await db.Members.AnyAsync()) return;
        var now = clock.GetUtcNow();
        var names = new[] { "Marc", "Léa", "Hugo", "Emma", "Noé" };
        var members = names.Select((name, i) => new Member { Nickname = name, Age = new[] { 58, 30, 27, 24, 22 }[i], WeightKg = new[] { 68d, 61, 76, 58, 72 }[i], Level = i == 0 ? "Avancé" : "Intermédiaire", IsAdmin = i == 0, AvatarColor = new[] { "green", "orange", "blue", "pink", "yellow" }[i], Goal = "Se renforcer et garder le rythme", SessionMinutes = 30 + i * 5, LastSyncUtc = now.AddMinutes(-i * 3) }).ToList();
        db.Members.AddRange(members); await db.SaveChangesAsync();
        var bodyExercises = await db.Exercises.Where(x => x.EquipmentId == "BODYWEIGHT").Take(5).ToListAsync();
        for (var i = 0; i < members.Count; i++)
        {
            var member = members[i];
            var location = new Location { MemberId = member.Id, Name = i is 1 or 2 ? "Basic-Fit" : "Salle maison", EquipmentIds = "BODYWEIGHT,MAT,DUMBBELLS,ELLIPTICAL,LAT_PULLDOWN,CHEST_PRESS,SEATED_ROW" };
            db.Locations.Add(location);
            db.Weights.Add(new WeightEntry { MemberId = member.Id, WeightKg = member.WeightKg, RecordedAtUtc = now });
            if (i == 4) continue;
            foreach (var hoursAgo in new[] { 1, 4, 51, 120, 171, 264, 340, 504, 768 }.Skip(i))
            {
                var end = now.AddHours(-hoursAgo - i);
                var partial = hoursAgo == 4;
                var exercises = bodyExercises.Take(partial ? 2 : 4).Select(e => e.TargetType == "time"
                    ? new ExercisePerformance(e.Id, 1, DurationSeconds: 45)
                    : new ExercisePerformance(e.Id, 2, Repetitions: 12)).ToList();
                db.Results.Add(new WorkoutResult
                {
                    Id = Guid.NewGuid(), MemberId = member.Id, Title = hoursAgo % 2 == 0 ? "Cardio & gainage" : "Renforcement",
                    DeviceName = i % 2 == 0 ? "Android" : "iPhone", StartedAtUtc = end.AddMinutes(partial ? -12 : -34),
                    FinishedAtUtc = end, ReceivedAtUtc = now, Status = partial ? "partial" : "completed",
                    PerformanceJson = JsonDefaults.Write(exercises), SnapshotJson = "{}", PayloadHash = "demo"
                });
            }
        }
        // This token is deliberately not usable: it exists only as a revocable browser-session parent in the isolated demonstration database.
        db.Devices.Add(new Device { MemberId = members[0].Id, Name = "Téléphone de démonstration", TokenHash = AuthService.Hash(AuthService.Secret()), CreatedAtUtc = now });
        await db.SaveChangesAsync();
    }
}
