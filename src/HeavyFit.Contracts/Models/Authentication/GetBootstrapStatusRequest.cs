using ChannelMediator;
namespace HeavyFit.Contracts.Models.Authentication;
public sealed record GetBootstrapStatusRequest : IRequest<Outcome<BootstrapStatus>>;
