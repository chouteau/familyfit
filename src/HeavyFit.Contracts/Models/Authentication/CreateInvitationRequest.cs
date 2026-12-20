using ChannelMediator;
using System.Security.Claims;
using HeavyFit.Contracts.Models;

namespace HeavyFit.Contracts.Models.Authentication;

public sealed record CreateInvitationRequest(ClaimsPrincipal User, Guid MemberId) : IRequest<Outcome<InvitationGrant>>, IAuthorizedRequest, IHumanOnlyRequest { public bool AdminOnly => true; }
