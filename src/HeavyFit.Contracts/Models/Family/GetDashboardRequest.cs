using ChannelMediator;
using System.Security.Claims;
using HeavyFit.Contracts.Models;

namespace HeavyFit.Contracts.Models.Family;

public sealed record GetDashboardRequest(ClaimsPrincipal User) : IRequest<Outcome<DashboardData>>, IAuthorizedRequest { public bool AdminOnly => false; }
