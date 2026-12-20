using System.Data;
using System.Security.Cryptography;
using HeavyFit.Contracts;
using HeavyFit.Contracts.Models;
using HeavyFit.Contracts.Models.Authentication;
using HeavyFit.Core.Data;
using HeavyFit.Core.Validators;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Configuration;

namespace HeavyFit.Core.Services;

public sealed class BootstrapService(IDbContextFactory<FamilyDb> factory, IConfiguration configuration, TimeProvider clock)
{
    private static bool TryCode(string? value, out Guid code) =>
        (Guid.TryParseExact(value, "D", out code) || Guid.TryParseExact(value, "N", out code)) && code != Guid.Empty;

    public BootstrapStatus Status() => new(TryCode(configuration["HEAVYFIT_BOOTSTRAP_CODE"], out _));

    public async Task<BootstrapGrant> CompleteAsync(BootstrapInput input, CancellationToken ct)
    {
        if (!TryCode(configuration["HEAVYFIT_BOOTSTRAP_CODE"], out var expected) ||
            input == null || !TryCode(input.Code, out var supplied) ||
            !CryptographicOperations.FixedTimeEquals(supplied.ToByteArray(), expected.ToByteArray()))
            throw new DomainException("Code de connexion incorrect ou indisponible.", 403);

        await using var db = await factory.CreateDbContextAsync(ct);
        await using var transaction = await db.Database.BeginTransactionAsync(IsolationLevel.Serializable, ct);
        var now = clock.GetUtcNow();
        var binding = await db.AdminBootstraps.AsNoTracking().SingleOrDefaultAsync(ct);
        Member member;
        if (binding != null)
        {
            // A code must never silently switch to another account after a role change.
            member = await db.Members.SingleOrDefaultAsync(x => x.Id == binding.MemberId && x.IsAdmin, ct)
                ?? throw new DomainException("Le profil administrateur associé est indisponible.", 403);
        }
        else
        {
            var admins = await db.Members.Where(x => x.IsAdmin).Take(2).ToListAsync(ct);
            if (admins.Count > 1)
                throw new DomainException("L’administrateur ne peut pas être identifié.", 409);

            if (admins.Count == 1) member = admins[0];
            else
            {
                if (await db.Members.AnyAsync(ct))
                    throw new DomainException("Aucun profil administrateur disponible.", 409);
                member = new Member { Nickname = "Administrateur", IsAdmin = true };
                if (input.Nickname != null)
                {
                    var profile = new MemberInput(input.Nickname, input.Age, input.WeightKg, "Retrouver la forme", "Débutant", 30, "", "");
                    var error = MemberValidator.Validate(profile);
                    if (error != null) throw new DomainException(error);
                    member.Nickname = profile.Nickname.Trim();
                    member.Age = profile.Age;
                    member.WeightKg = profile.WeightKg;
                    db.Weights.Add(new WeightEntry { MemberId = member.Id, WeightKg = member.WeightKg, RecordedAtUtc = now });
                }
                db.Members.Add(member);
            }
            db.AdminBootstraps.Add(new AdminBootstrap { MemberId = member.Id, CompletedAtUtc = now });
        }

        var session = new BrowserSession { MemberId = member.Id, DeviceId = null, ExpiresAtUtc = now.AddHours(12) };
        db.BrowserSessions.Add(session);
        await db.SaveChangesAsync(ct);
        await transaction.CommitAsync(ct);
        return new(member, session);
    }
}
