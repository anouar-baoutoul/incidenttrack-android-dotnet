// Projet : Gestion des incidents | Statistiques SQLite | Responsable : Talibi Adam
using Microsoft.Data.Sqlite;

record Effectif(string Nom, long Nombre);

record Bilan(
    long Total,
    long Resolus,
    List<Effectif> Etats,
    List<Effectif> Categories,
    List<Effectif> Urgences,
    List<Effectif> Techniciens);

sealed partial class IncidentRepository
{
    public async Task<Bilan> StatistiquesAsync(CancellationToken ct)
    {
        using var db = Ouvrir();
        using var tx = db.BeginTransaction();

        async Task<List<Effectif>> Lire(string sql)
        {
            using var c = db.CreateCommand();
            c.Transaction = tx;
            c.CommandText = sql;

            using var r = await c.ExecuteReaderAsync(ct);
            var list = new List<Effectif>();
            while (await r.ReadAsync(ct))
                list.Add(new(r.GetString(0), r.GetInt64(1)));

            return list;
        }

        var etats = await Lire(
            "SELECT CASE WHEN etat='declare' THEN 'Signalé' ELSE etat END, COUNT(*) " +
            "FROM incidents GROUP BY etat ORDER BY etat");

        var categories = await Lire(
            "SELECT COALESCE(NULLIF(categorie,''),'Non renseigné'), COUNT(*) " +
            "FROM incidents " +
            "GROUP BY COALESCE(NULLIF(categorie,''),'Non renseigné') " +
            "ORDER BY COUNT(*) DESC");

        var urgences = await Lire(
            "SELECT COALESCE(NULLIF(urgence,''),'Non renseigné'), COUNT(*) " +
            "FROM incidents " +
            "GROUP BY COALESCE(NULLIF(urgence,''),'Non renseigné') " +
            "ORDER BY COUNT(*) DESC");

        var tech = await Lire(
            "SELECT u.email, COUNT(a.incident_id) " +
            "FROM utilisateurs u " +
            "LEFT JOIN incident_acces a ON a.technicien_id = u.id " +
            "WHERE u.role='tech' " +
            "GROUP BY u.id, u.email " +
            "ORDER BY COUNT(a.incident_id) DESC, u.email");

        tx.Commit();

        return new(
            etats.Sum(e => e.Nombre),
            etats.Where(e => e.Nom == "Résolu").Sum(e => e.Nombre),
            etats,
            categories,
            urgences,
            tech);
    }
}