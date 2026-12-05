// Preuves d'intervention : API de démonstration locale, sans authentification.
internal static class InterventionEndpoints
{
    internal static bool IdValide(string id)=>id.Length==24 && id.All(Uri.IsHexDigit);
    internal static bool LirePhoto(string? base64,out byte[] photo)
    {
        photo=[];
        if(string.IsNullOrWhiteSpace(base64)||base64.Length>1_400_000) return false;
        try { photo=Convert.FromBase64String(base64); }
        catch(FormatException){return false;}
        // Le client encode les photos en JPEG. Taille limite : 1 Mo.
        return photo.Length>=4 && photo.Length<=1_000_000 && photo[0]==0xff && photo[1]==0xd8 && photo[2]==0xff && photo[^2]==0xff && photo[^1]==0xd9;
    }
    internal static void MapInterventionEndpoints(this RouteGroupBuilder g)
    {
        g.MapGet("/{id}/preuves",async (string id,IncidentRepository d,CancellationToken ct)=>{
            if(!IdValide(id))return Results.BadRequest();
            var p=await d.LirePreuvesAsync(id.ToLowerInvariant(),ct);
            return p is null?Results.NotFound():Results.Ok(p);
        });
        g.MapPut("/{id}/avant",async (string id,PhotoRequest req,IncidentRepository d,CancellationToken ct)=>{
            if(!IdValide(id)||!LirePhoto(req.Photo,out var photo))return Results.BadRequest(new {erreur="Photo JPEG valide requise (1 Mo maximum)."});
            return await d.EnregistrerAvantAsync(id.ToLowerInvariant(),photo,ct)?Results.NoContent():Results.Conflict(new {erreur="Incident non assigné ou non modifiable."});
        });
        g.MapPut("/{id}/intervention",async (string id,InterventionRequest req,IncidentRepository d,CancellationToken ct)=>{
            var commentaire=req.Commentaire?.Trim();
            if(!IdValide(id)||!LirePhoto(req.PhotoApres,out var photo)||string.IsNullOrEmpty(commentaire)||commentaire.Length>1000)return Results.BadRequest(new {erreur="Photo après et commentaire requis."});
            return await d.SoumettreAsync(id.ToLowerInvariant(),photo,commentaire,ct)?Results.NoContent():Results.Conflict(new {erreur="Intervention non démarrée ou photo avant manquante."});
        });
        g.MapPut("/{id}/validation",async (string id,ValidationRequest req,IncidentRepository d,CancellationToken ct)=>{
            if(!IdValide(id)||req.Valide is null)return Results.BadRequest();
            return await d.ValiderAsync(id.ToLowerInvariant(),req.Valide.Value,ct)?Results.NoContent():Results.Conflict(new {erreur="Dossier non soumis ou déjà traité."});
        });
    }
}
record PhotoRequest(string? Photo);
record InterventionRequest(string? PhotoApres,string? Commentaire);
record ValidationRequest(bool? Valide);
