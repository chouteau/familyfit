using ChannelMediator;

namespace HeavyFit.Contracts.Models.Authentication;

public sealed record PreviewMemberLoginLinkRequest(string? LinkSecret, string? BrowserSecret) : IRequest<Outcome<MemberLoginPreview?>>;
