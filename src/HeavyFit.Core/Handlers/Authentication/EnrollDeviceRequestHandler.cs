using ChannelMediator;
using HeavyFit.Contracts;
using HeavyFit.Contracts.Models.Authentication;
using HeavyFit.Core.Services;

namespace HeavyFit.Core.Handlers.Authentication;

public sealed class EnrollDeviceRequestHandler(AuthService auth) : IRequestHandler<EnrollDeviceRequest, Outcome<DeviceGrant>>
{
    public async Task<Outcome<DeviceGrant>> Handle(EnrollDeviceRequest request, CancellationToken ct)
    {
        try { return Outcome<DeviceGrant>.Ok(await auth.EnrollAsync(request.Input, ct)); }
        catch (DomainException ex) { return Outcome<DeviceGrant>.Fail(ex.Message, ex.Status); }
    }
}
