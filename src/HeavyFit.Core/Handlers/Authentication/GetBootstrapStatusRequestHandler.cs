using ChannelMediator;
using HeavyFit.Contracts;
using HeavyFit.Contracts.Models.Authentication;
using HeavyFit.Core.Services;
namespace HeavyFit.Core.Handlers.Authentication;
public sealed class GetBootstrapStatusRequestHandler(BootstrapService bootstrap) : IRequestHandler<GetBootstrapStatusRequest, Outcome<BootstrapStatus>>
{
    public Task<Outcome<BootstrapStatus>> Handle(GetBootstrapStatusRequest request, CancellationToken ct) =>
        Task.FromResult(Outcome<BootstrapStatus>.Ok(bootstrap.Status()));
}
