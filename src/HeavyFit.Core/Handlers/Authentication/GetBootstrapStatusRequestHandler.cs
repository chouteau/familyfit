using ChannelMediator;
using HeavyFit.Contracts;
using HeavyFit.Contracts.Models.Authentication;
using HeavyFit.Core.Services;
namespace HeavyFit.Core.Handlers.Authentication;
public sealed class GetBootstrapStatusRequestHandler(BootstrapService bootstrap) : IRequestHandler<GetBootstrapStatusRequest, Outcome<BootstrapStatus>>
{
    public async Task<Outcome<BootstrapStatus>> Handle(GetBootstrapStatusRequest request, CancellationToken ct) => Outcome<BootstrapStatus>.Ok(await bootstrap.StatusAsync(ct));
}
