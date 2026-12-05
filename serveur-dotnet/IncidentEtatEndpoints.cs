/*
 * Projet : Gestion des incidents
 * Fichier : IncidentEtatEndpoints.cs
 * Description : Mise à jour de l'état d'un incident
 * Responsable : Yassine Mguadda
 */

using System;
using System.Linq;
using System.Threading;
using System.Threading.Tasks;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Routing;

internal static class IncidentEtatEndpoints
{
    private static readonly string[] EtatsAutorises =
    {
        "Validé",
        "Refusé",
        "Assigné",
        "En cours",
        "Résolu"
    };

    internal static RouteGroupBuilder MapIncidentEtatEndpoints(
        this RouteGroupBuilder incidents)
    {
        incidents.MapPut(
            "/{id}/etat",
            (string id, ChangementEtatRequest saisie,
                IncidentRepository depot, CancellationToken ct) =>
                ChangerEtatAsync(id, saisie, depot, ct));

        return incidents;
    }

    private static async Task<IResult> ChangerEtatAsync(
        string id,
        ChangementEtatRequest saisie,
        IncidentRepository depot,
        CancellationToken ct)
    {
        if (id.Length != 24 || !id.All(Uri.IsHexDigit))
        {
            return Results.BadRequest(new { erreur = "Identifiant invalide." });
        }

        string? etat = EtatsAutorises.FirstOrDefault(
            valeur => string.Equals(
                valeur,
                saisie.Etat?.Trim(),
                StringComparison.OrdinalIgnoreCase));

        if (etat is null)
        {
            return Results.BadRequest(new { erreur = "État invalide." });
        }

        bool modifie = await depot.ChangerEtatAsync(
            id.ToLowerInvariant(), etat, ct);

        if (!modifie)
        {
            return Results.NotFound();
        }

        return Results.NoContent();
    }
}

internal sealed record ChangementEtatRequest(string? Etat);