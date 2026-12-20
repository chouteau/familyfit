using ChannelMediator;
using HeavyFit.Contracts;
using HeavyFit.Contracts.Models.Authentication;
using HeavyFit.Core.Services;

namespace HeavyFit.Core.Handlers.Authentication;

public sealed class PreviewMemberLoginLinkRequestHandler(AuthService auth) : IRequestHandler<PreviewMemberLoginLinkRequest, Outcome<MemberLoginPreview?>>
{
    public async Task<Outcome<MemberLoginPreview?>> Handle(PreviewMemberLoginLinkRequest request, CancellationToken ct)
        => Outcome<MemberLoginPreview?>.Ok(await auth.PreviewMemberLoginLinkAsync(request.LinkSecret, request.BrowserSecret, ct));
}
