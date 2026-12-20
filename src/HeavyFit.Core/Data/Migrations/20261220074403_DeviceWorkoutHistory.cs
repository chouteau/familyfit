using System;
using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace HeavyFit.Core.Data.Migrations
{
    /// <inheritdoc />
    public partial class DeviceWorkoutHistory : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.AlterColumn<Guid>(
                name: "ProgramDayId",
                table: "Results",
                type: "TEXT",
                nullable: true,
                oldClrType: typeof(Guid),
                oldType: "TEXT");

            migrationBuilder.AddColumn<string>(
                name: "DeviceName",
                table: "Results",
                type: "TEXT",
                nullable: true);

            migrationBuilder.AddColumn<bool>(
                name: "FromAgent",
                table: "Results",
                type: "INTEGER",
                nullable: false,
                defaultValue: false);

            migrationBuilder.AddColumn<string>(
                name: "Title",
                table: "Results",
                type: "TEXT",
                nullable: true);
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            // The former schema cannot represent sessions without a prescribed day.
            // Abort before SQLite rebuilds Results with an invalid all-zero foreign key.
            migrationBuilder.Sql("""
                CREATE TEMP TABLE check_workout_downgrade (
                    free_sessions INTEGER CONSTRAINT cannot_downgrade_with_free_sessions CHECK (free_sessions = 0)
                );
                INSERT INTO check_workout_downgrade SELECT EXISTS(SELECT 1 FROM Results WHERE ProgramDayId IS NULL);
                DROP TABLE check_workout_downgrade;
                """);

            migrationBuilder.DropColumn(
                name: "DeviceName",
                table: "Results");

            migrationBuilder.DropColumn(
                name: "FromAgent",
                table: "Results");

            migrationBuilder.DropColumn(
                name: "Title",
                table: "Results");

            migrationBuilder.AlterColumn<Guid>(
                name: "ProgramDayId",
                table: "Results",
                type: "TEXT",
                nullable: false,
                defaultValue: new Guid("00000000-0000-0000-0000-000000000000"),
                oldClrType: typeof(Guid),
                oldType: "TEXT",
                oldNullable: true);
        }
    }
}
