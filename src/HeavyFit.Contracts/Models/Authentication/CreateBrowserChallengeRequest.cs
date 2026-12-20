using ChannelMediator;
using System.Security.Claims;
using HeavyFit.Contracts.Models;

namespace HeavyFit.Contracts.Models.Authentication;

public sealed record CreateBrowserChallengeRequest(string LinkSecret, string? BrowserSecret = null) : IRequest<Outcome<BrowserChallengeWithSecret>>;
