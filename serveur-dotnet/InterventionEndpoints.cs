// Projet : Gestion des incidents | Preuves d'intervention | Responsable : Mguadda Yassine
using System.Security.Claims;

internal static class InterventionEndpoints
{
    internal static bool IdValide(string id)
        => id.Length == 24 && id.All(Uri.IsHexDigit);

    internal static bool LirePhoto(string? base64, out byte[] photo)
    {
        photo = [];

        if (string.IsNullOrWhiteSpace(base64) || base64.Length > 1_400_000)
            return false;

        try
        {
            photo = Convert.FromBase64String(base64);
        }
        catch (FormatException)
        {
            return false;
        }

        // Le client encode les photos en JPEG. Taille limite : 1 Mo.
        return photo.Length >= 4
               && photo.Length <= 1_000_000
               && photo[0] == 0xff
               && photo[1] == 0xd8
               && photo[2] == 0xff
               && photo[^2] == 0xff
               && photo[^1] == 0xd9;
    }

    internal static void MapInterventionEndpoints(this RouteGroupBuilder g)
    {
        g.MapGet("/{id}/preuves", async (
            string id,
            ClaimsPrincipal u,
            IncidentRepository d,
            CancellationToken ct) =>
        {
            if (!IdValide(id))
                return Results.BadRequest();

            if (!await d.AccessibleAsync(id.ToLowerInvariant(), u.Id(), u.Role(), ct))
                return Results.NotFound();

            var p = await d.LirePreuvesAsync(id.ToLowerInvariant(), ct);
            return p is null
                ? Results.NotFound()
                : Results.Ok(u.IsInRole("citoyen")
                    ? new Preuves(p.PhotoCitoyen, null, null, null, null, null, null)
                    : p);
        });

        g.MapPut("/{id}/avant", async (
            string id,
            PhotoRequest req,
            ClaimsPrincipal u,
            IncidentRepository d,
            CancellationToken ct) =>
        {
            if (!IdValide(id) || !LirePhoto(req.Photo, out var photo))
                return Results.BadRequest(new
                {
                    erreur = "Photo JPEG valide requise (1 Mo maximum)."
                });

            if (!await d.AccessibleAsync(id.ToLowerInvariant(), u.Id(), u.Role(), ct))
                return Results.NotFound();

            return await d.EnregistrerAvantAsync(id.ToLowerInvariant(), photo, ct)
                ? Results.NoContent()
                : Results.Conflict(new
                {
                    erreur = "Incident non assigné ou non modifiable."
                });
        }).RequireAuthorization("tech");

        g.MapPut("/{id}/intervention", async (
            string id,
            InterventionRequest req,
            ClaimsPrincipal u,
            IncidentRepository d,
            CancellationToken ct) =>
        {
            var commentaire = req.Commentaire?.Trim();

            if (!IdValide(id)
                || !LirePhoto(req.PhotoApres, out var photo)
                || string.IsNullOrEmpty(commentaire)
                || commentaire.Length > 1000)
                return Results.BadRequest(new
                {
                    erreur = "Photo après et commentaire requis."
                });

            if (!await d.AccessibleAsync(id.ToLowerInvariant(), u.Id(), u.Role(), ct))
                return Results.NotFound();

            return await d.SoumettreAsync(id.ToLowerInvariant(), photo, commentaire, ct)
                ? Results.NoContent()
                : Results.Conflict(new
                {
                    erreur = "Intervention non démarrée ou photo avant manquante."
                });
        }).RequireAuthorization("tech");

        g.MapPut("/{id}/validation", async (
            string id,
            ValidationRequest req,
            ClaimsPrincipal u,
            IncidentRepository d,
            CancellationToken ct) =>
        {
            if (!IdValide(id) || req.Valide is null)
                return Results.BadRequest();

            if (!await d.AccessibleAsync(id.ToLowerInvariant(), u.Id(), u.Role(), ct))
                return Results.NotFound();

            return await d.ValiderAsync(id.ToLowerInvariant(), req.Valide.Value, ct)
                ? Results.NoContent()
                : Results.Conflict(new
                {
                    erreur = "Dossier non soumis ou déjà traité."
                });
        }).RequireAuthorization("admin");
    }
}

record PhotoRequest(string? Photo);
record InterventionRequest(string? PhotoApres, string? Commentaire);
record ValidationRequest(bool? Valide);