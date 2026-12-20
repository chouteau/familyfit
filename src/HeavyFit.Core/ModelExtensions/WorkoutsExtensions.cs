using ChannelMediator;
using System.Security.Claims;
using HeavyFit.Contracts;
using HeavyFit.Contracts.Models;

namespace HeavyFit.Contracts.Models.Workouts;

public static class WorkoutsExtensions
{
    public static Task<Outcome<WorkoutResultView>> SubmitWorkout(this IMediator mediator, ClaimsPrincipal User, WorkoutSubmission Input, CancellationToken cancellationToken = default) => mediator.Send(new SubmitWorkoutRequest(User, Input), cancellationToken);
    public static Task<Outcome<SyncSnapshot>> GetSync(this IMediator mediator, ClaimsPrincipal User, CancellationToken cancellationToken = default) => mediator.Send(new GetSyncRequest(User), cancellationToken);
}
