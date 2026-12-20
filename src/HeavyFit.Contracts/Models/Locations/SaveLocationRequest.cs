using ChannelMediator;
using System.Security.Claims;
using HeavyFit.Contracts.Models;

namespace HeavyFit.Contracts.Models.Locations;

public sealed record SaveLocationRequest(ClaimsPrincipal User, Guid? Id, LocationInput Input) : IRequest<Outcome<Location>>, IAuthorizedRequest, IChangesFamily { public bool AdminOnly => false; }
