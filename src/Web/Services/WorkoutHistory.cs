using HeavyFit.Contracts;
using HeavyFit.Contracts.Models;

namespace HeavyFit.Web.Services;

public sealed record RecordedSession(WorkoutResultView Result, DateTimeOffset Start, List<ExercisePerformance> Exercises)
{
    public DateOnly Date => DateOnly.FromDateTime(Start.DateTime);
    public string Title => string.IsNullOrWhiteSpace(Result.Title) ? "Séance" : Result.Title;
    public int Sets => Exercises.Sum(e => e.CompletedSets);
    public static string Url(Guid memberId, DateOnly date) => $"calendrier/{memberId}?date={date:yyyy-MM-dd}";
}

public sealed class WorkoutHistory
{
    public ILookup<Guid, RecordedSession> ByMember { get; }
    public ILookup<DateOnly, RecordedSession> ByDate { get; }

    public WorkoutHistory(IEnumerable<WorkoutResultView> results, DateTimeOffset now)
    {
        // Older phones can mark an exercise skipped after completing some of its sets.
        var sessions = results.Where(r => r.FinishedAtUtc <= now && r.Status is "completed" or "partial")
            .Select(r => new RecordedSession(r, TimeZoneInfo.ConvertTime(r.StartedAtUtc, FamilyCalendar.Paris),
                r.Exercises.Where(e => e.CompletedSets > 0).ToList()))
            .Where(s => s.Exercises.Count > 0)
            .OrderByDescending(s => s.Start).ToList();
        ByMember = sessions.ToLookup(s => s.Result.MemberId);
        ByDate = sessions.ToLookup(s => s.Date);
    }
}
