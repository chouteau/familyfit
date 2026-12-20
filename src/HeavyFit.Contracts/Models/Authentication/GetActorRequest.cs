using ChannelMediator;
using System.Security.Claims;
using HeavyFit.Contracts.Models;

namespace HeavyFit.Contracts.Models.Authentication;

public sealed record GetActorRequest(ClaimsPrincipal User, bool AdminOnly = false) : IRequest<Outcome<Actor>>, IAuthorizedRequest;
