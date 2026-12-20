using ChannelMediator;
using System.Security.Claims;
using HeavyFit.Contracts.Models;

namespace HeavyFit.Contracts.Models.Workouts;

public sealed record GetSyncRequest(ClaimsPrincipal User) : IRequest<Outcome<SyncSnapshot>>, IAuthorizedRequest, IHumanOnlyRequest { public bool AdminOnly => false; }
