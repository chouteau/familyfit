using ChannelMediator;
using HeavyFit.Contracts;
using HeavyFit.Contracts.Models.Devices;
using HeavyFit.Core.Services;

namespace HeavyFit.Core.Handlers.Devices;

public sealed class RevokeDeviceRequestHandler(AuthService auth, IMediator mediator)
    : AuthorizedHandler<RevokeDeviceRequest, bool>(auth, mediator)
{
    protected override async Task<Outcome<bool>> Execute(RevokeDeviceRequest request, Actor actor, CancellationToken ct)
    {
        await Auth.RevokeAsync(actor, request.Id, ct);
        return Outcome<bool>.Ok(true);
    }
}
