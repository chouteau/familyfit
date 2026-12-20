using ChannelMediator;
namespace HeavyFit.Contracts.Models.Authentication;
public sealed record PreviewInvitationRequest(string Code) : IRequest<Outcome<InvitationPreview>>;
