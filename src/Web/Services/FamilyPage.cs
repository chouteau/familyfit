using System.Security.Claims;
using System.Globalization;
using ChannelMediator;
using HeavyFit.Contracts;
using HeavyFit.Contracts.Models;
using HeavyFit.Contracts.Models.Authentication;
using HeavyFit.Contracts.Models.Family;
using HeavyFit.Core.Services;
using Microsoft.AspNetCore.Components;
using Microsoft.AspNetCore.Components.Authorization;

namespace HeavyFit.Web.Services;

public abstract class FamilyPage : ComponentBase, IDisposable
{
    [Inject] protected IMediator Mediator { get; set; } = default!;
    [Inject] protected AuthenticationStateProvider Authentication { get; set; } = default!;
    [Inject] protected FamilyUpdates Updates { get; set; } = default!;
    [Inject] protected NavigationManager Navigation { get; set; } = default!;
    [Inject] protected TimeProvider Clock { get; set; } = default!;
    protected ClaimsPrincipal User = new();
    protected Actor Actor = default!;
    protected DashboardData Data = new([], [], [], [], [], []);
    protected string? Error;
    protected string? Message;
    protected bool Loading = true;
    protected bool Busy;
    protected DateOnly Today => FamilyCalendar.Today(Clock);
    protected WorkoutHistory History = new([], DateTimeOffset.MinValue);
    protected static readonly CultureInfo French = CultureInfo.GetCultureInfo("fr-FR");
    private readonly CancellationTokenSource _lifetime = new();
    protected CancellationToken Cancellation => _lifetime.Token;

    protected override async Task OnInitializedAsync()
    {
        User = (await Authentication.GetAuthenticationStateAsync()).User;
        var actor = await Mediator.GetActor(User, cancellationToken: Cancellation);
        if (!actor.Success) { Navigation.NavigateTo("/login", true); return; }
        Actor = actor.Value!;
        await Reload();
        Updates.Changed += OnChanged;
        _ = RefreshPeriodically();
    }
    private async Task RefreshPeriodically()
    {
        try { using var timer = new PeriodicTimer(TimeSpan.FromSeconds(30)); while (await timer.WaitForNextTickAsync(Cancellation)) await InvokeAsync(async () => { await Reload(); StateHasChanged(); }); }
        catch (OperationCanceledException) { }
    }
    private void OnChanged() { if (!_lifetime.IsCancellationRequested) _ = InvokeAsync(async () => { await Reload(); StateHasChanged(); }); }
    protected async Task Reload()
    {
        var result = await Mediator.GetDashboard(User, Cancellation);
        if (result.Success)
        {
            Data = result.Value!;
            History = new(Data.Results, Clock.GetUtcNow());
        }
        else if (result.Status == 401) Navigation.NavigateTo("/login", true);
        else Error = result.Error;
        Loading = false;
    }
    protected async Task<bool> Accept<T>(Outcome<T> outcome, string success)
    {
        Error = outcome.Error; Message = outcome.Success ? success : null;
        if (outcome.Success) await Reload();
        return outcome.Success;
    }
    public virtual void Dispose() { Updates.Changed -= OnChanged; _lifetime.Cancel(); _lifetime.Dispose(); }
}
