using ChannelMediator;
using HeavyFit.Contracts;
using HeavyFit.Contracts.Models.Equipment;
using HeavyFit.Core.Data;
using HeavyFit.Core.Services;
using Microsoft.EntityFrameworkCore;

namespace HeavyFit.Core.Handlers.Equipment;

public sealed class GetEquipmentCatalogueRequestHandler(IDbContextFactory<FamilyDb> factory, AuthService auth, IMediator mediator)
    : AuthorizedHandler<GetEquipmentCatalogueRequest, List<EquipmentDefinition>>(auth, mediator)
{
    protected override async Task<Outcome<List<EquipmentDefinition>>> Execute(GetEquipmentCatalogueRequest request, Actor actor, CancellationToken ct)
    {
        await using var db = await factory.CreateDbContextAsync(ct);
        return Outcome<List<EquipmentDefinition>>.Ok(await db.Equipment.AsNoTracking().OrderBy(x => x.Name).ThenBy(x => x.Id).ToListAsync(ct));
    }
}
