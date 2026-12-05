// Projet : Gestion des incidents | Responsable initial : Yassine Mguadda
internal static class IncidentEtatEndpoints
{
    internal static RouteGroupBuilder MapIncidentEtatEndpoints(this RouteGroupBuilder g)
    {
        g.MapPut("/{id}/etat",async (string id,ChangementEtatRequest req,IncidentRepository d,CancellationToken ct)=>{
            if(!InterventionEndpoints.IdValide(id))return Results.BadRequest(new {erreur="Identifiant invalide."});
            string? etat=new[]{"Validé","Refusé","Assigné","En cours"}.FirstOrDefault(e=>string.Equals(e,req.Etat?.Trim(),StringComparison.OrdinalIgnoreCase));
            if(etat is null)return Results.BadRequest(new {erreur="État invalide. Utilisez l'API de validation pour résoudre."});
            id=id.ToLowerInvariant();
            if(await d.ChangerEtatAsync(id,etat,ct))return Results.NoContent();
            if(await d.LireAsync(id,ct) is null)return Results.NotFound();
            return Results.Conflict(new {erreur="Transition interdite ou photo avant manquante."});
        });
        return g;
    }
}
record ChangementEtatRequest(string? Etat);
