using ChannelMediator;
using System.Security.Claims;
using HeavyFit.Contracts.Models;

namespace HeavyFit.Contracts.Models.Authentication;

public sealed record ApproveBrowserLoginRequest(ClaimsPrincipal User, string Code) : IRequest<Outcome<bool>>, IAuthorizedRequest, IHumanOnlyRequest { public bool AdminOnly => false; }
