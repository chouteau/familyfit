using ChannelMediator;
using System.Security.Claims;
using HeavyFit.Contracts.Models;

namespace HeavyFit.Contracts.Models.Members;

public sealed record SaveMemberRequest(ClaimsPrincipal User, Guid? Id, MemberInput Input) : IRequest<Outcome<Member>>, IAuthorizedRequest, IChangesFamily { public bool AdminOnly => Id == null; }
