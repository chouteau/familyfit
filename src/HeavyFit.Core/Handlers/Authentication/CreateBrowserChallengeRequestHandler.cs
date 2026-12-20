using ChannelMediator;
using HeavyFit.Contracts;
using HeavyFit.Contracts.Models.Authentication;
using HeavyFit.Core.Services;

namespace HeavyFit.Core.Handlers.Authentication;

public sealed class CreateBrowserChallengeRequestHandler(AuthService auth) : IRequestHandler<CreateBrowserChallengeRequest, Outcome<BrowserChallengeWithSecret>>
{
    public async Task<Outcome<BrowserChallengeWithSecret>> Handle(CreateBrowserChallengeRequest request, CancellationToken ct)
    {
        try
        {
            var (grant, secret) = await auth.CreateChallengeAsync(request.LinkSecret, request.BrowserSecret, ct);
            return Outcome<BrowserChallengeWithSecret>.Ok(new(grant, secret));
        }
        catch (DomainException error) { return Outcome<BrowserChallengeWithSecret>.Fail(error.Message, error.Status); }
    }
}
