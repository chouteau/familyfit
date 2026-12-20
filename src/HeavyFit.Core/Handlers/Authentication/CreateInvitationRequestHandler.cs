using ChannelMediator;
using HeavyFit.Contracts;
using HeavyFit.Contracts.Models.Authentication;
using HeavyFit.Core.Services;

namespace HeavyFit.Core.Handlers.Authentication;

public sealed class CreateInvitationRequestHandler(AuthService auth, IMediator mediator)
    : AuthorizedHandler<CreateInvitationRequest, InvitationGrant>(auth, mediator)
{
    protected override async Task<Outcome<InvitationGrant>> Execute(CreateInvitationRequest request, Actor actor, CancellationToken ct) => Outcome<InvitationGrant>.Ok(await Auth.CreateInvitationAsync(request.MemberId, ct));
}
