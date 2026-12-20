using ChannelMediator;
using System.Security.Claims;
using HeavyFit.Contracts.Models;

namespace HeavyFit.Contracts.Models.Authentication;

public sealed record ConsumeBrowserChallengeRequest(Guid Id, string BrowserSecret) : IRequest<Outcome<BrowserLoginResult>>;
