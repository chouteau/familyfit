using ChannelMediator;
using HeavyFit.Contracts.Models.Family;
using HeavyFit.Core.Services;

namespace HeavyFit.Core.Handlers.Family;

public sealed class FamilyChangedNotificationHandler(FamilyUpdates updates) : INotificationHandler<FamilyChangedNotification>
{
    public Task Handle(FamilyChangedNotification notification, CancellationToken cancellationToken)
    {
        cancellationToken.ThrowIfCancellationRequested();
        updates.Notify();
        return Task.CompletedTask;
    }
}
