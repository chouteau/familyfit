using ChannelMediator;
using HeavyFit.Contracts;
using HeavyFit.Contracts.Models.Authentication;
using HeavyFit.Core.Services;

namespace HeavyFit.Core.Handlers.Authentication;

public sealed class GetActorRequestHandler(AuthService auth, IMediator mediator)
    : AuthorizedHandler<GetActorRequest, Actor>(auth, mediator)
{
    protected override Task<Outcome<Actor>> Execute(GetActorRequest request, Actor actor, CancellationToken ct) => Task.FromResult(Outcome<Actor>.Ok(actor));
}
