using ChannelMediator;
using System.Security.Claims;
using HeavyFit.Contracts.Models;

namespace HeavyFit.Contracts.Models.Workouts;

public sealed record SubmitWorkoutRequest(ClaimsPrincipal User, WorkoutSubmission Input) : IRequest<Outcome<WorkoutResultView>>, IAuthorizedRequest, IChangesFamily { public bool AdminOnly => false; }
