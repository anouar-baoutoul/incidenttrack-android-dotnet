// Projet : Gestion des incidents | IncidentRepository.cs | Stockage SQLite | Responsable : Talibi Adam
using Microsoft.Data.Sqlite;
using System.Security.Cryptography;

sealed class IncidentRepository
{
    private readonly string connexion;
    private const string Colonnes = "id, description, localisation, etat, categorie, urgence";

    public IncidentRepository(string fichier)
    {
        connexion = new SqliteConnectionStringBuilder { DataSource = fichier }.ToString();
        using var db = Ouvrir();
        using var commande = db.CreateCommand();
        commande.CommandText = """
            CREATE TABLE IF NOT EXISTS incidents (
                id TEXT PRIMARY KEY NOT NULL,
                description TEXT NOT NULL,
                localisation TEXT NOT NULL,
                etat TEXT NOT NULL,
                categorie TEXT,
                urgence TEXT
            )
            """;
        commande.ExecuteNonQuery();
    }

    private SqliteConnection Ouvrir()
    {
        var db = new SqliteConnection(connexion);
        db.Open();
        return db;
    }

    public async Task<List<Incident>> ListerAsync(CancellationToken ct)
    {
        using var db = Ouvrir();
        using var commande = db.CreateCommand();
        commande.CommandText = $"SELECT {Colonnes} FROM incidents ORDER BY rowid DESC LIMIT 100";
        using var lecteur = await commande.ExecuteReaderAsync(ct);
        var incidents = new List<Incident>();
        while (await lecteur.ReadAsync(ct)) incidents.Add(Convertir(lecteur));
        return incidents;
    }

    public async Task<Incident?> LireAsync(string id, CancellationToken ct)
    {
        using var db = Ouvrir();
        using var commande = db.CreateCommand();
        commande.CommandText = $"SELECT {Colonnes} FROM incidents WHERE id = $id";
        commande.Parameters.AddWithValue("$id", id);
        using var lecteur = await commande.ExecuteReaderAsync(ct);
        return await lecteur.ReadAsync(ct) ? Convertir(lecteur) : null;
    }

    public async Task<Incident> CreerAsync(string description, string localisation, string? categorie, string? urgence, CancellationToken ct)
    {
        var incident = new Incident(Convert.ToHexStringLower(RandomNumberGenerator.GetBytes(12)),
            description, localisation, "declare", categorie, urgence);
        using var db = Ouvrir();
        using var commande = db.CreateCommand();
        commande.CommandText = $"INSERT INTO incidents ({Colonnes}) VALUES ($id,$description,$lieu,$etat,$categorie,$urgence)";
        commande.Parameters.AddWithValue("$id", incident.Id);
        commande.Parameters.AddWithValue("$description", description);
        commande.Parameters.AddWithValue("$lieu", localisation);
        commande.Parameters.AddWithValue("$etat", incident.Etat);
        commande.Parameters.AddWithValue("$categorie", (object?)categorie ?? DBNull.Value);
        commande.Parameters.AddWithValue("$urgence", (object?)urgence ?? DBNull.Value);
        await commande.ExecuteNonQueryAsync(ct);
        return incident;
    }
public async Task<bool> ChangerEtatAsync(
    string id,
    string etat,
    CancellationToken ct)
{
    using var db = Ouvrir();
    using var commande = db.CreateCommand();

    commande.CommandText =
        "UPDATE incidents SET etat = $etat WHERE id = $id";

    commande.Parameters.AddWithValue("$etat", etat);
    commande.Parameters.AddWithValue("$id", id);

    return await commande.ExecuteNonQueryAsync(ct) > 0;
}

    private static Incident Convertir(SqliteDataReader lecteur) =>
        new(lecteur.GetString(0), lecteur.GetString(1), lecteur.GetString(2), lecteur.GetString(3),
            lecteur.IsDBNull(4) ? null : lecteur.GetString(4), lecteur.IsDBNull(5) ? null : lecteur.GetString(5));
}
