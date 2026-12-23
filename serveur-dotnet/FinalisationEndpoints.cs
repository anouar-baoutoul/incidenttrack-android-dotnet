D'accord Anouar, même chose pour FinalisationEndpoints.cs : code complet, bien structuré, bien espacé, même logique. Copie tout le bloc, puis Ctrl+A, Ctrl+V, Ctrl+S :

csharp
using System.Security.Claims;

internal static class FinalisationEndpoints
{
    internal static void MapFinalisation(this WebApplication app)
    {
        var g = app.MapGroup("/api/gestion/techniciens")
                   .RequireAuthorization("admin");

        g.MapGet("/", (AuthStore s) => s.TousTechniciens());

        g.MapPut("/{id}/actif", (string id, ActivationTechnicien req, AuthStore s) =>
        {
            if (req.Actif is null)
                return Results.BadRequest();

            return s.ActiverTechnicien(id, req.Actif.Value)
                ? Results.NoContent()
                : Results.Conflict(new
                {
                    erreur = "Compte introuvable ou interventions actives."
                });
        });

        g.MapPut("/{id}/mot-de-passe", (string id, ResetTechnicien req, AuthStore s) =>
        {
            if (!AuthStore.MotValide(req.Password))
                return Results.BadRequest(new
                {
                    erreur = "Mot de passe de 12 à 128 caractères requis."
                });

            return s.ReinitialiserTechnicien(id, req.Password!)
                ? Results.NoContent()
                : Results.NotFound();
        }).RequireRateLimiting("auth");

        app.MapGet("/api/statistiques",
                (IncidentRepository d, CancellationToken ct) => d.StatistiquesAsync(ct))
            .RequireAuthorization("admin");
    }
}

record ActivationTechnicien(bool? Actif);
record ResetTechnicien(string? Password);


Rien n'a changé, Anouar : gestion des techniciens et statistiques réservées à l'admin, activation/désactivation et réinitialisation du mot de passe d'un technicien.