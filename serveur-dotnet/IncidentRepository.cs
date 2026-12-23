// Projet : Gestion des incidents | Stockage SQLite | Responsable initial : Talibi Adam
using Microsoft.Data.Sqlite;
using System.Security.Cryptography;

sealed partial class IncidentRepository
{
    private readonly string connexion;
    private const string Colonnes =
        "id, description, localisation, etat, categorie, urgence";

    public IncidentRepository(string fichier)
    {
        connexion = new SqliteConnectionStringBuilder
        {
            DataSource = fichier,
            ForeignKeys = true
        }.ToString();

        using var db = Ouvrir();
        using var cmd = db.CreateCommand();
        cmd.CommandText = """
            CREATE TABLE IF NOT EXISTS incidents (
                id TEXT PRIMARY KEY NOT NULL,
                description TEXT NOT NULL,
                localisation TEXT NOT NULL,
                etat TEXT NOT NULL,
                categorie TEXT,
                urgence TEXT
            );

            CREATE TABLE IF NOT EXISTS interventions (
                incident_id TEXT PRIMARY KEY NOT NULL REFERENCES incidents(id),
                photo_avant BLOB NOT NULL,
                photo_apres BLOB NOT NULL,
                commentaire TEXT NOT NULL,
                date_envoi TEXT NOT NULL,
                date_validation TEXT,
                validation_admin INTEGER NOT NULL DEFAULT 0
            );

            CREATE TABLE IF NOT EXISTS incident_photos (
                incident_id TEXT NOT NULL REFERENCES incidents(id),
                type TEXT NOT NULL CHECK(type IN ('citoyen','avant')),
                image BLOB NOT NULL,
                PRIMARY KEY(incident_id, type)
            );
            """;
        cmd.ExecuteNonQuery();

        InitialiserAcces(db);
    }

    private SqliteConnection Ouvrir()
    {
        var db = new SqliteConnection(connexion);
        db.Open();
        return db;
    }

    private static Incident Convertir(SqliteDataReader r) => new(
        r.GetString(0),
        r.GetString(1),
        r.GetString(2),
        r.GetString(3),
        r.IsDBNull(4) ? null : r.GetString(4),
        r.IsDBNull(5) ? null : r.GetString(5),
        r.GetInt64(6) != 0);

    public async Task<List<Incident>> ListerAsync(
        string user, string role, CancellationToken ct)
    {
        using var db = Ouvrir();
        using var cmd = db.CreateCommand();
        cmd.CommandText =
            $"SELECT {Colonnes}, EXISTS(" +
            "SELECT 1 FROM incident_acces " +
            "WHERE incident_id=incidents.id AND technicien_id IS NOT NULL) " +
            $"FROM incidents WHERE {FiltreAcces} ORDER BY rowid DESC LIMIT 100";
        ParamAcces(cmd, user, role);

        using var r = await cmd.ExecuteReaderAsync(ct);
        var result = new List<Incident>();
        while (await r.ReadAsync(ct))
            result.Add(Convertir(r));

        return result;
    }

    public async Task<Incident?> LireAsync(string id, CancellationToken ct)
    {
        using var db = Ouvrir();
        using var cmd = db.CreateCommand();
        cmd.CommandText =
            $"SELECT {Colonnes}, EXISTS(" +
            "SELECT 1 FROM incident_acces " +
            "WHERE incident_id=incidents.id AND technicien_id IS NOT NULL) " +
            "FROM incidents WHERE id=$id";
        cmd.Parameters.AddWithValue("$id", id);

        using var r = await cmd.ExecuteReaderAsync(ct);
        return await r.ReadAsync(ct) ? Convertir(r) : null;
    }

    public async Task<Incident> CreerAsync(
        string description,
        string localisation,
        string? categorie,
        string? urgence,
        CancellationToken ct,
        string user,
        byte[]? photo = null)
    {
        var incident = new Incident(
            Convert.ToHexStringLower(RandomNumberGenerator.GetBytes(12)),
            description,
            localisation,
            "declare",
            categorie,
            urgence);

        using var db = Ouvrir();
        using var tx = db.BeginTransaction();
        using var cmd = db.CreateCommand();
        cmd.Transaction = tx;

        cmd.CommandText =
            $"INSERT INTO incidents ({Colonnes}) " +
            "VALUES ($id,$description,$lieu,$etat,$categorie,$urgence)";
        cmd.Parameters.AddWithValue("$id", incident.Id);
        cmd.Parameters.AddWithValue("$description", description);
        cmd.Parameters.AddWithValue("$lieu", localisation);
        cmd.Parameters.AddWithValue("$etat", incident.Etat);
        cmd.Parameters.AddWithValue("$categorie", (object?)categorie ?? DBNull.Value);
        cmd.Parameters.AddWithValue("$urgence", (object?)urgence ?? DBNull.Value);
        await cmd.ExecuteNonQueryAsync(ct);

        using (var a = db.CreateCommand())
        {
            a.Transaction = tx;
            a.CommandText =
                "INSERT INTO incident_acces(incident_id,citoyen_id) VALUES($id,$user)";
            a.Parameters.AddWithValue("$id", incident.Id);
            a.Parameters.AddWithValue("$user", user);
            await a.ExecuteNonQueryAsync(ct);
        }

        if (photo != null)
        {
            using var p = db.CreateCommand();
            p.Transaction = tx;
            p.CommandText =
                "INSERT INTO incident_photos VALUES ($id,'citoyen',$photo)";
            p.Parameters.AddWithValue("$id", incident.Id);
            p.Parameters.AddWithValue("$photo", photo);
            await p.ExecuteNonQueryAsync(ct);
        }

        tx.Commit();
        return incident;
    }

    // Transitions atomiques : impossible de contourner la validation par le PUT historique.
    public async Task<bool> ChangerEtatAsync(
        string id, string etat, CancellationToken ct)
    {
        using var db = Ouvrir();
        using var cmd = db.CreateCommand();
        cmd.CommandText = """
            UPDATE incidents SET etat=$etat WHERE id=$id AND (
              (etat='declare' AND $etat IN ('Validé','Refusé')) OR
              (etat='Assigné' AND $etat='En cours' AND EXISTS(
                 SELECT 1 FROM incident_photos
                 WHERE incident_id=$id AND type='avant'))
            )
            """;
        cmd.Parameters.AddWithValue("$id", id);
        cmd.Parameters.AddWithValue("$etat", etat);

        return await cmd.ExecuteNonQueryAsync(ct) > 0;
    }

    public async Task<bool> EnregistrerAvantAsync(
        string id, byte[] photo, CancellationToken ct)
    {
        using var db = Ouvrir();
        using var cmd = db.CreateCommand();
        cmd.CommandText = """
            INSERT INTO incident_photos(incident_id, type, image)
            SELECT id, 'avant', $photo FROM incidents
            WHERE id=$id AND (
              etat='Assigné' OR
              (etat='En cours' AND NOT EXISTS(
                SELECT 1 FROM incident_photos
                WHERE incident_id=$id AND type='avant')))
            ON CONFLICT(incident_id, type) DO UPDATE SET image=excluded.image
            """;
        cmd.Parameters.AddWithValue("$id", id);
        cmd.Parameters.AddWithValue("$photo", photo);

        return await cmd.ExecuteNonQueryAsync(ct) > 0;
    }

    public async Task<bool> SoumettreAsync(
        string id, byte[] apres, string commentaire, CancellationToken ct)
    {
        using var db = Ouvrir();
        using var tx = db.BeginTransaction();
        using var cmd = db.CreateCommand();
        cmd.Transaction = tx;

        cmd.CommandText = """
            UPDATE incidents SET etat='À valider'
            WHERE id=$id AND etat='En cours' AND EXISTS(
              SELECT 1 FROM incident_photos
              WHERE incident_id=$id AND type='avant')
            """;
        cmd.Parameters.AddWithValue("$id", id);
        if (await cmd.ExecuteNonQueryAsync(ct) == 0)
            return false;

        cmd.CommandText = """
            INSERT INTO interventions(
              incident_id, photo_avant, photo_apres, commentaire,
              date_envoi, date_validation, validation_admin)
            SELECT incident_id, image, $apres, $commentaire, $date, NULL, 0
            FROM incident_photos
            WHERE incident_id=$id AND type='avant'
            ON CONFLICT(incident_id) DO UPDATE SET
              photo_avant=excluded.photo_avant,
              photo_apres=excluded.photo_apres,
              commentaire=excluded.commentaire,
              date_envoi=excluded.date_envoi,
              date_validation=NULL,
              validation_admin=0
            """;
        cmd.Parameters.AddWithValue("$apres", apres);
        cmd.Parameters.AddWithValue("$commentaire", commentaire);
        cmd.Parameters.AddWithValue("$date", DateTimeOffset.UtcNow.ToString("O"));

        if (await cmd.ExecuteNonQueryAsync(ct) == 0)
            return false;

        tx.Commit();
        return true;
    }

    public async Task<bool> ValiderAsync(
        string id, bool valide, CancellationToken ct)
    {
        using var db = Ouvrir();
        using var tx = db.BeginTransaction();
        using var cmd = db.CreateCommand();
        cmd.Transaction = tx;

        cmd.CommandText =
            "UPDATE incidents SET etat=$etat " +
            "WHERE id=$id AND etat='À valider' AND EXISTS(" +
            "SELECT 1 FROM interventions " +
            "WHERE incident_id=$id AND validation_admin=0)";
        cmd.Parameters.AddWithValue("$id", id);
        cmd.Parameters.AddWithValue("$etat", valide ? "Résolu" : "En cours");
        if (await cmd.ExecuteNonQueryAsync(ct) == 0)
            return false;

        cmd.CommandText =
            "UPDATE interventions SET validation_admin=$validation, date_validation=$date " +
            "WHERE incident_id=$id";
        cmd.Parameters.AddWithValue("$validation", valide ? 1 : -1);
        cmd.Parameters.AddWithValue("$date", DateTimeOffset.UtcNow.ToString("O"));

        if (await cmd.ExecuteNonQueryAsync(ct) == 0)
            return false;

        tx.Commit();
        return true;
    }

    public async Task<Preuves?> LirePreuvesAsync(string id, CancellationToken ct)
    {
        using var db = Ouvrir();
        using var cmd = db.CreateCommand();
        cmd.CommandText = """
            SELECT c.image, a.image, p.photo_apres, p.commentaire,
                   p.date_envoi, p.date_validation, p.validation_admin
            FROM incidents i
            LEFT JOIN incident_photos c
              ON c.incident_id=i.id AND c.type='citoyen'
            LEFT JOIN incident_photos a
              ON a.incident_id=i.id AND a.type='avant'
            LEFT JOIN interventions p
              ON p.incident_id=i.id
            WHERE i.id=$id
            """;
        cmd.Parameters.AddWithValue("$id", id);

        using var r = await cmd.ExecuteReaderAsync(ct);
        if (!await r.ReadAsync(ct))
            return null;

        string? Photo(int n)
            => r.IsDBNull(n) ? null : Convert.ToBase64String((byte[])r.GetValue(n));
        string? Texte(int n)
            => r.IsDBNull(n) ? null : r.GetString(n);

        return new Preuves(
            Photo(0), Photo(1), Photo(2),
            Texte(3), Texte(4), Texte(5),
            r.IsDBNull(6) ? null : r.GetInt32(6));
    }
}

record Preuves(
    string? PhotoCitoyen,
    string? PhotoAvant,
    string? PhotoApres,
    string? Commentaire,
    string? DateEnvoi,
    string? DateValidation,
    int? ValidationAdmin);