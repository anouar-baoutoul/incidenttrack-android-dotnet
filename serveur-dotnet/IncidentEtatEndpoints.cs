D'accord Anouar, même chose pour IncidentEtatEndpoints.cs : code complet, bien structuré, bien espacé, même logique. Copie tout le bloc, puis Ctrl+A, Ctrl+V, Ctrl+S :

csharp
using System.Security.Claims;

// Projet : Gestion des incidents | Responsable initial : Yassine Mguadda
internal static class IncidentEtatEndpoints
{
    internal static RouteGroupBuilder MapIncidentEtatEndpoints(this RouteGroupBuilder g)
    {
        g.MapPut("/{id}/etat", async (
            string id,
            ChangementEtatRequest req,
            ClaimsPrincipal u,
            IncidentRepository d,
            CancellationToken ct) =>
        {
            if (!InterventionEndpoints.IdValide(id))
                return Results.BadRequest(new { erreur = "Identifiant invalide." });

            string? etat = new[] { "Validé", "Refusé", "En cours" }
                .FirstOrDefault(e => string.Equals(
                    e,
                    req.Etat?.Trim(),
                    StringComparison.OrdinalIgnoreCase));

            if (etat is null)
                return Results.BadRequest(new
                {
                    erreur = "État invalide. Utilisez l'API de validation pour résoudre."
                });

            if (etat == "En cours" ? !u.IsInRole("tech") : !u.IsInRole("admin"))
                return Results.Forbid();

            id = id.ToLowerInvariant();

            if (!await d.AccessibleAsync(id, u.Id(), u.Role(), ct))
                return Results.NotFound();

            if (await d.ChangerEtatAsync(id, etat, ct))
                return Results.NoContent();

            if (await d.LireAsync(id, ct) is null)
                return Results.NotFound();

            return Results.Conflict(new
            {
                erreur = "Transition interdite ou photo avant manquante."
            });
        });

        return g;
    }
}

record ChangementEtatRequest(string? Etat);


Rien n'a changé, Anouar : changement d'état Validé / Refusé par l'admin, En cours par le technicien, et résolution seulement par l'API de validation avec photo.