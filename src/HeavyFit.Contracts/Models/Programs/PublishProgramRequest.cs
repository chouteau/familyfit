using ChannelMediator;
using System.Security.Claims;
using HeavyFit.Contracts.Models;

namespace HeavyFit.Contracts.Models.Programs;

public sealed record PublishProgramRequest(ClaimsPrincipal User, Guid Id) : IRequest<Outcome<WorkoutProgram>>, IAuthorizedRequest, IChangesFamily { public bool AdminOnly => true; }
