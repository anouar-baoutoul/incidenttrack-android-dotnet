// Projet : Gestion des incidents | Accès et historique SQLite | Responsable : Talibi Adam
using Microsoft.Data.Sqlite;

record AffectationRequest(string? TechnicienId);
record Evenement(string IncidentId, string Description, string Etat, string Date);

sealed partial class IncidentRepository
{
    void InitialiserAcces(SqliteConnection db)
    {
        using var c = db.CreateCommand();
        c.CommandText = """
            CREATE TABLE IF NOT EXISTS incident_acces(
               incident_id TEXT PRIMARY KEY REFERENCES incidents(id),
               citoyen_id TEXT REFERENCES utilisateurs(id),
               technicien_id TEXT REFERENCES utilisateurs(id));

            CREATE TABLE IF NOT EXISTS incident_historique(
               seq INTEGER PRIMARY KEY AUTOINCREMENT,
               incident_id TEXT NOT NULL REFERENCES incidents(id),
               etat TEXT NOT NULL,
               date TEXT NOT NULL);

            CREATE INDEX IF NOT EXISTS idx_historique_incident
              ON incident_historique(incident_id, seq);

            CREATE TRIGGER IF NOT EXISTS it_historique_insert
            AFTER INSERT ON incidents
            BEGIN
              INSERT INTO incident_historique(incident_id, etat, date)
              VALUES(NEW.id, NEW.etat, strftime('%Y-%m-%dT%H:%M:%fZ','now'));
            END;

            CREATE TRIGGER IF NOT EXISTS it_historique_update
            AFTER UPDATE OF etat ON incidents
            WHEN OLD.etat <> NEW.etat
            BEGIN
              INSERT INTO incident_historique(incident_id, etat, date)
              VALUES(NEW.id, NEW.etat, strftime('%Y-%m-%dT%H:%M:%fZ','now'));
            END;
            """;
        c.ExecuteNonQuery();
    }

    const string FiltreAcces =
        "($role='admin' OR EXISTS(" +
        "SELECT 1 FROM incident_acces a " +
        "WHERE a.incident_id=incidents.id " +
        "AND (($role='citoyen' AND a.citoyen_id=$user) " +
        "OR ($role='tech' AND a.technicien_id=$user))))";

    static void ParamAcces(SqliteCommand c, string user, string role)
    {
        c.Parameters.AddWithValue("$user", user);
        c.Parameters.AddWithValue("$role", role);
    }

    public async Task<bool> AccessibleAsync(
        string id, string user, string role, CancellationToken ct)
    {
        using var db = Ouvrir();
        using var c = db.CreateCommand();
        c.CommandText = $"SELECT 1 FROM incidents WHERE id=$id AND {FiltreAcces}";
        c.Parameters.AddWithValue("$id", id);
        ParamAcces(c, user, role);

        return await c.ExecuteScalarAsync(ct) is not null;
    }

    public async Task<bool> AffecterAsync(
        string id, string technicien, CancellationToken ct)
    {
        using var db = Ouvrir();
        using var tx = db.BeginTransaction();
        using var c = db.CreateCommand();
        c.Transaction = tx;

        c.CommandText = """
            INSERT INTO incident_acces(incident_id, technicien_id)
            SELECT id, $tech FROM incidents
            WHERE id=$id AND etat IN ('Validé','Assigné','En cours')
              AND EXISTS(SELECT 1 FROM utilisateurs
                         WHERE id=$tech AND role='tech' AND actif=1)
            ON CONFLICT(incident_id) DO UPDATE
              SET technicien_id=excluded.technicien_id
              WHERE incident_acces.technicien_id IS NULL
            """;
        c.Parameters.AddWithValue("$id", id);
        c.Parameters.AddWithValue("$tech", technicien);

        if (await c.ExecuteNonQueryAsync(ct) != 1)
            return false;

        c.CommandText =
            "UPDATE incidents SET etat='Assigné' WHERE id=$id AND etat='Validé'";
        await c.ExecuteNonQueryAsync(ct);

        tx.Commit();
        return true;
    }

    public async Task<List<Evenement>> HistoriqueAsync(
        string user, string role, string? id, CancellationToken ct)
    {
        using var db = Ouvrir();
        using var c = db.CreateCommand();
        c.CommandText = $"""
            SELECT h.incident_id, incidents.description, h.etat, h.date
            FROM incident_historique h
            JOIN incidents ON incidents.id = h.incident_id
            WHERE {FiltreAcces}
              AND ($id IS NULL OR h.incident_id = $id)
            ORDER BY h.seq DESC LIMIT 100
            """;
        ParamAcces(c, user, role);
        c.Parameters.AddWithValue("$id", (object?)id ?? DBNull.Value);

        using var r = await c.ExecuteReaderAsync(ct);
        var list = new List<Evenement>();
        while (await r.ReadAsync(ct))
            list.Add(new(
                r.GetString(0),
                r.GetString(1),
                r.GetString(2),
                r.GetString(3)));

        return list;
    }
}