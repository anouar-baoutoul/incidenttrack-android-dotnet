// Projet : Gestion des incidents | Comptes et mots de passe | Responsable : Baoutoul Anouar
using Microsoft.Data.Sqlite;
using System.Security.Cryptography;
using System.Net.Mail;
using System.Text;

record Utilisateur(string Id, string Email, string Role, bool Actif = true, long Version = 0);
record Identifiants(string? Email, string? Password);
record NouveauTechnicien(string? Email, string? Password);

sealed partial class AuthStore
{
    readonly string connexion;
    const int Iterations = 600_000;

    public AuthStore(string fichier)
    {
        connexion = new SqliteConnectionStringBuilder
        {
            DataSource = fichier,
            ForeignKeys = true
        }.ToString();

        using var db = Ouvrir();
        using var cmd = db.CreateCommand();
        cmd.CommandText = """
            CREATE TABLE IF NOT EXISTS utilisateurs(
              id TEXT PRIMARY KEY,
              email TEXT NOT NULL UNIQUE,
              role TEXT NOT NULL CHECK(role IN ('admin','tech','citoyen')),
              salt BLOB NOT NULL,
              hash BLOB NOT NULL);
            """;
        cmd.ExecuteNonQuery();

        InitialiserGestion(db);
    }

    SqliteConnection Ouvrir()
    {
        var db = new SqliteConnection(connexion);
        db.Open();
        return db;
    }

    public static string? EmailValide(string? email)
    {
        var e = email?.Trim().ToLowerInvariant();
        return e is { Length: > 0 and <= 254 }
               && MailAddress.TryCreate(e, out var m)
               && m.Address == e
            ? e
            : null;
    }

    public static bool MotValide(string? p)
        => p is { Length: >= 12 and <= 128 };

    static byte[] Hash(string p, byte[] salt)
        => Rfc2898DeriveBytes.Pbkdf2(
            Encoding.UTF8.GetBytes(p),
            salt,
            Iterations,
            HashAlgorithmName.SHA256,
            32);

    public Utilisateur? Creer(string email, string password, string role)
    {
        var u = new Utilisateur(
            Convert.ToHexStringLower(RandomNumberGenerator.GetBytes(16)),
            email,
            role);

        var salt = RandomNumberGenerator.GetBytes(16);
        var hash = Hash(password, salt);

        using var db = Ouvrir();
        using var cmd = db.CreateCommand();
        cmd.CommandText =
            "INSERT INTO utilisateurs(id,email,role,salt,hash) " +
            "VALUES($id,$email,$role,$salt,$hash) " +
            "ON CONFLICT(email) DO NOTHING";
        cmd.Parameters.AddWithValue("$id", u.Id);
        cmd.Parameters.AddWithValue("$email", email);
        cmd.Parameters.AddWithValue("$role", role);
        cmd.Parameters.AddWithValue("$salt", salt);
        cmd.Parameters.AddWithValue("$hash", hash);

        return cmd.ExecuteNonQuery() == 1 ? u : null;
    }

    public Utilisateur? Connecter(string email, string password)
    {
        using var db = Ouvrir();
        using var cmd = db.CreateCommand();
        cmd.CommandText =
            "SELECT id,email,role,salt,hash,version FROM utilisateurs " +
            "WHERE email=$email AND actif=1";
        cmd.Parameters.AddWithValue("$email", email);

        using var r = cmd.ExecuteReader();
        if (!r.Read())
        {
            Hash(password, new byte[16]);
            return null;
        }

        return CryptographicOperations.FixedTimeEquals(
                Hash(password, (byte[])r.GetValue(3)),
                (byte[])r.GetValue(4))
            ? new(r.GetString(0), r.GetString(1), r.GetString(2), true, r.GetInt64(5))
            : null;
    }

    public List<Utilisateur> Techniciens()
    {
        using var db = Ouvrir();
        using var cmd = db.CreateCommand();
        cmd.CommandText =
            "SELECT id,email,role FROM utilisateurs " +
            "WHERE role='tech' AND actif=1 ORDER BY email";

        using var r = cmd.ExecuteReader();
        var list = new List<Utilisateur>();
        while (r.Read())
            list.Add(new(r.GetString(0), r.GetString(1), r.GetString(2)));

        return list;
    }

    public void InitialiserAdmin(IConfiguration c)
    {
        using var db = Ouvrir();
        using var cmd = db.CreateCommand();
        cmd.CommandText = "SELECT COUNT(*) FROM utilisateurs WHERE role='admin'";
        if (Convert.ToInt64(cmd.ExecuteScalar()) > 0)
            return;

        var email = EmailValide(c["IT_ADMIN_EMAIL"]);
        var p = c["IT_ADMIN_PASSWORD"];
        if (email is null || !MotValide(p))
            throw new InvalidOperationException(
                "Premier lancement : définir IT_ADMIN_EMAIL et IT_ADMIN_PASSWORD (12 caractères minimum).");

        if (Creer(email, p!, "admin") is null)
            throw new InvalidOperationException("Adresse administrateur déjà utilisée.");
    }
}