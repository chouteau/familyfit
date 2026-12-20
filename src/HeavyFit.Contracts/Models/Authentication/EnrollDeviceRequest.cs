using ChannelMediator;
using System.Security.Claims;
using HeavyFit.Contracts.Models;

namespace HeavyFit.Contracts.Models.Authentication;

public sealed record EnrollDeviceRequest(EnrollRequest Input) : IRequest<Outcome<DeviceGrant>>;
