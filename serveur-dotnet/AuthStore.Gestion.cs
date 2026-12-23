// Projet : Gestion des incidents | Gestion des comptes et sessions | Responsable : Baoutoul Anouar
using Microsoft.Data.Sqlite;
using System.Security.Cryptography;

sealed partial class AuthStore
{
    private static void InitialiserGestion(SqliteConnection db)
    {
        var cols = new HashSet<string>();

        using (var c = db.CreateCommand())
        {
            c.CommandText = "PRAGMA table_info(utilisateurs)";
            using var r = c.ExecuteReader();
            while (r.Read())
                cols.Add(r.GetString(1));
        }

        using var cmd = db.CreateCommand();

        if (!cols.Contains("actif"))
        {
            cmd.CommandText =
                "ALTER TABLE utilisateurs ADD COLUMN actif INTEGER NOT NULL DEFAULT 1 CHECK(actif IN (0,1))";
            cmd.ExecuteNonQuery();
        }

        if (!cols.Contains("version"))
        {
            cmd.CommandText =
                "ALTER TABLE utilisateurs ADD COLUMN version INTEGER NOT NULL DEFAULT 0";
            cmd.ExecuteNonQuery();
        }
    }

    public bool SessionValide(string? id, string? role, string? version)
    {
        if (id is null || role is null || !long.TryParse(version, out var v))
            return false;

        using var db = Ouvrir();
        using var c = db.CreateCommand();
        c.CommandText =
            "SELECT 1 FROM utilisateurs " +
            "WHERE id=$id AND role=$role AND actif=1 AND version=$version";
        c.Parameters.AddWithValue("$id", id);
        c.Parameters.AddWithValue("$role", role);
        c.Parameters.AddWithValue("$version", v);

        return c.ExecuteScalar() is not null;
    }

    public List<Utilisateur> TousTechniciens()
    {
        using var db = Ouvrir();
        using var c = db.CreateCommand();
        c.CommandText =
            "SELECT id,email,role,actif,version FROM utilisateurs " +
            "WHERE role='tech' ORDER BY email";

        using var r = c.ExecuteReader();
        var list = new List<Utilisateur>();
        while (r.Read())
            list.Add(new(
                r.GetString(0),
                r.GetString(1),
                r.GetString(2),
                r.GetInt64(3) == 1,
                r.GetInt64(4)));

        return list;
    }

    public bool ActiverTechnicien(string id, bool actif)
    {
        using var db = Ouvrir();
        using var c = db.CreateCommand();
        c.CommandText = """
            UPDATE utilisateurs SET actif=$actif, version=version+1
            WHERE id=$id AND role='tech'
              AND ($actif=1 OR NOT EXISTS(
                SELECT 1 FROM incident_acces a
                JOIN incidents i ON i.id=a.incident_id
                WHERE a.technicien_id=$id
                  AND i.etat IN ('Assigné','En cours','À valider')))
            """;
        c.Parameters.AddWithValue("$id", id);
        c.Parameters.AddWithValue("$actif", actif ? 1 : 0);

        return c.ExecuteNonQuery() == 1;
    }

    public bool ReinitialiserTechnicien(string id, string password)
    {
        var salt = RandomNumberGenerator.GetBytes(16);
        var hash = Hash(password, salt);

        using var db = Ouvrir();
        using var c = db.CreateCommand();
        c.CommandText =
            "UPDATE utilisateurs SET salt=$salt, hash=$hash, version=version+1 " +
            "WHERE id=$id AND role='tech'";
        c.Parameters.AddWithValue("$id", id);
        c.Parameters.AddWithValue("$salt", salt);
        c.Parameters.AddWithValue("$hash", hash);

        return c.ExecuteNonQuery() == 1;
    }
}