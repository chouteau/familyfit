using ChannelMediator;
using HeavyFit.Contracts;
using HeavyFit.Contracts.Models.Authentication;
using HeavyFit.Core.Services;

namespace HeavyFit.Core.Handlers.Authentication;

public sealed class ApproveBrowserLoginRequestHandler(AuthService auth, IMediator mediator)
    : AuthorizedHandler<ApproveBrowserLoginRequest, bool>(auth, mediator)
{
    protected override async Task<Outcome<bool>> Execute(ApproveBrowserLoginRequest request, Actor actor, CancellationToken ct)
    {
        await Auth.ApproveAsync(actor, request.Code, ct);
        return Outcome<bool>.Ok(true);
    }
}
