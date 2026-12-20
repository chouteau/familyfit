using System.ComponentModel.DataAnnotations;
using HeavyFit.Contracts;
using HeavyFit.Contracts.Models;

namespace HeavyFit.Web.Services;

public sealed class MemberForm
{
    public Guid? Id { get; set; }
    [Required(ErrorMessage = "Choisis un pseudo."), StringLength(40, MinimumLength = 2, ErrorMessage = "Le pseudo doit contenir entre 2 et 40 caractères.")] public string Nickname { get; set; } = "";
    [Range(1, 120, ErrorMessage = "Indique un âge entre 1 et 120 ans.")] public int Age { get; set; } = 18;
    [Range(10, 500, ErrorMessage = "Indique un poids entre 10 et 500 kg.")] public double WeightKg { get; set; } = 70;
    [Required, StringLength(500)] public string Goal { get; set; } = "Retrouver la forme";
    public string Level { get; set; } = "Débutant";
    [Range(5, 180, ErrorMessage = "Choisis une durée entre 5 et 180 minutes.")] public int SessionMinutes { get; set; } = 30;
    public HashSet<int> Days { get; set; } = [];
    public HashSet<string> Exclusions { get; set; } = [];
    public long Revision { get; set; } = 1;
    public static MemberForm From(Member m) => new() { Id = m.Id, Nickname = m.Nickname, Age = m.Age, WeightKg = m.WeightKg, Goal = m.Goal, Level = m.Level, SessionMinutes = m.SessionMinutes, Days = FamilyCalendar.Split(m.TrainingDays).Select(int.Parse).ToHashSet(), Exclusions = FamilyCalendar.Split(m.ExcludedExerciseIds).ToHashSet(), Revision = m.Revision };
    public MemberInput Input() => new(Nickname, Age, WeightKg, Goal, Level, SessionMinutes, string.Join(',', Days.Order()), string.Join(',', Exclusions.Order()), Revision);
}
public sealed class LocationForm
{
    public Guid? Id { get; set; }
    public Guid MemberId { get; set; }
    [Required(ErrorMessage = "Donne un nom au lieu."), StringLength(80)] public string Name { get; set; } = "";
    public HashSet<string> Equipment { get; set; } = ["BODYWEIGHT"];
    public long Revision { get; set; } = 1;
    public static LocationForm From(Location x) => new() { Id = x.Id, MemberId = x.MemberId, Name = x.Name, Equipment = FamilyCalendar.Split(x.EquipmentIds).ToHashSet(), Revision = x.Revision };
}
