using ChannelMediator;
using System.Security.Claims;
using HeavyFit.Contracts.Models;

namespace HeavyFit.Contracts.Models.Devices;

public sealed record GetDevicesRequest(ClaimsPrincipal User) : IRequest<Outcome<List<DeviceView>>>, IAuthorizedRequest, IHumanOnlyRequest { public bool AdminOnly => false; }
