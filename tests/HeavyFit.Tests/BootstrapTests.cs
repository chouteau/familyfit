using System.Net;
using System.Net.Http.Json;
using ChannelMediator;
using HeavyFit.Contracts;
using HeavyFit.Contracts.Models;
using HeavyFit.Contracts.Models.Authentication;
using HeavyFit.Core.Data;
using HeavyFit.Core.Services;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.DependencyInjection;
namespace HeavyFit.Tests;

public sealed class BootstrapTests
{
    private static string Configure(FamilyServer server)
    {
        var code = Guid.NewGuid().ToString("D");
        server.Services.GetRequiredService<IConfiguration>()["HEAVYFIT_BOOTSTRAP_CODE"] = code;
        return code;
    }
    [Fact] public async Task First_Code_Creates_Admin_And_Browser_Session_Without_A_Fake_Phone()
    {
        using var server = new FamilyServer(); var code = Configure(server); using var browser = server.Browser();
        Assert.Contains("Code de connexion", await browser.GetStringAsync("/login"));
        var response = await browser.PostAsJsonAsync("/api/v1/auth/bootstrap", new BootstrapInput(code, "Marc", 58, 68));
        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        var actor = (await browser.GetFromJsonAsync<Actor>("/api/v1/me"))!;
        Assert.True(actor.IsAdmin); Assert.Equal(Guid.Empty, actor.DeviceId); Assert.NotNull(actor.SessionId);
        Assert.Equal(HttpStatusCode.OK, (await browser.GetAsync("/api/v1/family")).StatusCode);
        Assert.Equal(HttpStatusCode.Unauthorized, (await browser.GetAsync("/api/v1/sync")).StatusCode);
        await using var scope = server.Services.CreateAsyncScope(); await using var db = await scope.ServiceProvider.GetRequiredService<IDbContextFactory<FamilyDb>>().CreateDbContextAsync();
        var admin = await db.Members.SingleAsync(); Assert.Equal("Marc", admin.Nickname); Assert.True(admin.IsAdmin);
        Assert.Empty(await db.Devices.ToListAsync()); Assert.Null((await db.BrowserSessions.SingleAsync()).DeviceId); Assert.Single(await db.AdminBootstraps.ToListAsync());
        var user = AuthService.BootstrapPrincipal(admin, actor.SessionId!.Value);
        var mediator = scope.ServiceProvider.GetRequiredService<IMediator>();
        Assert.True((await mediator.CreateInvitation(user, admin.Id)).Success);
        Assert.True((await mediator.CreateMemberLoginLink(user, admin.Id)).Success);
    }
    [Fact] public async Task Missing_Or_Invalid_Guid_Disables_Code_Login()
    {
        using var server = new FamilyServer(); using var browser = server.Browser();
        var config = server.Services.GetRequiredService<IConfiguration>();
        foreach(var value in new[] { "", "too-short", Guid.Empty.ToString(), AuthService.Secret() })
        {
            config["HEAVYFIT_BOOTSTRAP_CODE"] = value;
            Assert.DoesNotContain("admin-login", await browser.GetStringAsync("/login"));
            Assert.Equal(HttpStatusCode.Forbidden, (await browser.PostAsJsonAsync("/api/v1/auth/bootstrap", new BootstrapInput(value, "Marc"))).StatusCode);
        }
    }
    [Fact] public async Task Wrong_Code_And_Invalid_Profile_Do_Not_Consume_The_Initial_Code()
    {
        using var server = new FamilyServer(); var code = Configure(server); using var browser = server.Browser();
        Assert.Equal(HttpStatusCode.Forbidden, (await browser.PostAsJsonAsync("/api/v1/auth/bootstrap", new BootstrapInput(AuthService.Secret(), "Marc"))).StatusCode);
        Assert.Equal(HttpStatusCode.BadRequest, (await browser.PostAsJsonAsync("/api/v1/auth/bootstrap", new BootstrapInput(code, "M", 0, 0))).StatusCode);
        Assert.Equal(HttpStatusCode.OK, (await browser.PostAsJsonAsync("/api/v1/auth/bootstrap", new BootstrapInput(code, "Marc", 58, 68))).StatusCode);
    }
    [Fact] public async Task Code_Alone_Works_After_Logout_And_Only_The_Current_Guid_Is_Accepted()
    {
        using var server = new FamilyServer();
        var code = Configure(server);
        using var browser = server.Browser();
        var page = await browser.GetStringAsync("/login");
        Assert.Contains("admin-code", page);
        Assert.DoesNotContain("_error", page);
        Assert.DoesNotContain(code, page);
        Assert.DoesNotContain("Lien personnel", page);
        Assert.DoesNotContain("Ton pseudo", page);
        Assert.DoesNotContain("téléphone", page);

        const string endpoint = "/api/v1/auth/bootstrap";
        var login = await browser.PostAsJsonAsync(endpoint, new { code });
        Assert.Equal(HttpStatusCode.OK, login.StatusCode);
        Assert.DoesNotContain(code, await login.Content.ReadAsStringAsync());
        var first = (await browser.GetFromJsonAsync<Actor>("/api/v1/me"))!;
        Assert.True(first.IsAdmin);
        Assert.Equal(HttpStatusCode.OK, (await browser.PostAsync("/api/v1/auth/logout", null)).StatusCode);
        Assert.Equal(HttpStatusCode.Unauthorized, (await browser.GetAsync("/api/v1/me")).StatusCode);
        Assert.Contains("admin-code", await browser.GetStringAsync("/login"));
        Assert.Equal(HttpStatusCode.OK, (await browser.PostAsJsonAsync(endpoint, new { code = code.ToUpperInvariant() })).StatusCode);
        var second = (await browser.GetFromJsonAsync<Actor>("/api/v1/me"))!;
        Assert.Equal(first.MemberId, second.MemberId);
        Assert.NotEqual(first.SessionId, second.SessionId);
        await browser.PostAsync("/api/v1/auth/logout", null);

        var replacement = Configure(server);
        Assert.Equal(HttpStatusCode.Forbidden, (await browser.PostAsJsonAsync(endpoint, new { code })).StatusCode);
        Assert.Equal(HttpStatusCode.OK, (await browser.PostAsJsonAsync(endpoint, new { code = replacement })).StatusCode);
        Assert.Equal(first.MemberId, (await browser.GetFromJsonAsync<Actor>("/api/v1/me"))!.MemberId);
        await using var db = await server.Services.GetRequiredService<IDbContextFactory<FamilyDb>>().CreateDbContextAsync();
        Assert.Single(await db.AdminBootstraps.ToListAsync());
        Assert.Empty(await db.Weights.ToListAsync());
        Assert.Empty(await db.Devices.ToListAsync());
    }
    [Fact] public async Task Existing_Unconnected_Admin_Is_Reused_Without_Replacing_His_Profile()
    {
        using var server = new FamilyServer(); var member = await server.AddMember(true, "Déjà créé"); var code = Configure(server); using var browser = server.Browser();
        var html = await browser.GetStringAsync("/login"); Assert.Contains("Code de connexion", html); Assert.DoesNotContain("Ton pseudo", html);
        Assert.Equal(HttpStatusCode.OK, (await browser.PostAsJsonAsync("/api/v1/auth/bootstrap", new BootstrapInput(code, "Autre", 60, 100))).StatusCode);
        Assert.Equal(member.Id, (await browser.GetFromJsonAsync<Actor>("/api/v1/me"))!.MemberId);
    }
    [Fact] public async Task An_Existing_Mobile_Session_Does_Not_Block_Guid_Login()
    {
        using var server = new FamilyServer(); var admin = await server.AddMember(true); await server.ApprovedBrowserPrincipal(admin); var code = Configure(server); using var browser = server.Browser();
        Assert.Contains("admin-login", await browser.GetStringAsync("/login"));
        Assert.Equal(HttpStatusCode.OK, (await browser.PostAsJsonAsync("/api/v1/auth/bootstrap", new { code })).StatusCode);
        var actor = (await browser.GetFromJsonAsync<Actor>("/api/v1/me"))!;
        Assert.Equal(admin.Id, actor.MemberId);
        Assert.Equal(Guid.Empty, actor.DeviceId);
    }
    [Fact] public async Task Concurrent_Logins_Share_One_Administrator_But_Have_Independent_Sessions()
    {
        using var server = new FamilyServer(); var code = Configure(server); using var first = server.Browser(); using var second = server.Browser();
        var answers = await Task.WhenAll(first.PostAsJsonAsync("/api/v1/auth/bootstrap", new BootstrapInput(code, "Premier")), second.PostAsJsonAsync("/api/v1/auth/bootstrap", new BootstrapInput(code, "Deuxième")));
        Assert.All(answers, x => Assert.Equal(HttpStatusCode.OK, x.StatusCode));
        await using var scope = server.Services.CreateAsyncScope(); await using var db = await scope.ServiceProvider.GetRequiredService<IDbContextFactory<FamilyDb>>().CreateDbContextAsync();
        Assert.Equal(1, await db.Members.CountAsync()); Assert.Equal(2, await db.BrowserSessions.CountAsync()); Assert.Equal(1, await db.AdminBootstraps.CountAsync());
    }
    [Fact] public async Task Login_Rejects_Ambiguous_Administrator()
    {
        using var server = new FamilyServer();
        var code = Configure(server);
        await server.AddMember(true, "Alex");
        await server.AddMember(true, "Camille");
        using var browser = server.Browser();
        Assert.Equal(HttpStatusCode.Conflict, (await browser.PostAsJsonAsync("/api/v1/auth/bootstrap", new { code })).StatusCode);
        Assert.Equal(HttpStatusCode.Unauthorized, (await browser.GetAsync("/api/v1/me")).StatusCode);
    }
    [Fact] public async Task Setup_Rejects_Foreign_Origins_And_Rate_Limits_Wrong_Codes()
    {
        using var server = new FamilyServer(); var code = Configure(server); using var browser = server.Browser();
        browser.DefaultRequestHeaders.Add("Origin", "https://untrusted.example");
        Assert.Equal(HttpStatusCode.Forbidden, (await browser.PostAsJsonAsync("/api/v1/auth/bootstrap", new BootstrapInput(code, "Marc"))).StatusCode);
        browser.DefaultRequestHeaders.Remove("Origin");
        for(var i=0;i<4;i++) Assert.Equal(HttpStatusCode.Forbidden, (await browser.PostAsJsonAsync("/api/v1/auth/bootstrap", new BootstrapInput(AuthService.Secret(), "Marc"))).StatusCode);
        Assert.Equal(HttpStatusCode.TooManyRequests, (await browser.PostAsJsonAsync("/api/v1/auth/bootstrap", new BootstrapInput(code, "Marc"))).StatusCode);
    }
}
