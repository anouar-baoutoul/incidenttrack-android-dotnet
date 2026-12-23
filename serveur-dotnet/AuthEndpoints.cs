// Projet : Gestion des incidents | Authentification JWT | Responsable : Baoutoul Anouar
using System.IdentityModel.Tokens.Jwt;
using System.Security.Claims;
using Microsoft.IdentityModel.Tokens;

sealed class Jetons(SymmetricSecurityKey key)
{
    public const string Issuer = "IncidentTrack";

    public object Creer(Utilisateur u)
    {
        var now = DateTime.UtcNow;
        var expiration = now.AddHours(2);

        var token = new JwtSecurityToken(
            Issuer,
            Issuer,
            new[]
            {
                new Claim("sub", u.Id),
                new Claim("role", u.Role),
                new Claim("email", u.Email),
                new Claim("ver", u.Version.ToString(
                    System.Globalization.CultureInfo.InvariantCulture))
            },
            now,
            expiration,
            new SigningCredentials(key, SecurityAlgorithms.HmacSha256));

        return new
        {
            token = new JwtSecurityTokenHandler().WriteToken(token),
            role = u.Role,
            email = u.Email,
            expiresAt = expiration
        };
    }
}

internal static class AuthEndpoints
{
    public static string Id(this ClaimsPrincipal u)
        => u.FindFirstValue("sub")
           ?? throw new InvalidOperationException("Identité manquante.");

    public static string Role(this ClaimsPrincipal u)
        => u.FindFirstValue("role") ?? "";

    public static void MapAuth(this WebApplication app)
    {
        var g = app.MapGroup("/api/auth");

        g.MapPost("/register", (Identifiants req, AuthStore store) =>
        {
            var e = AuthStore.EmailValide(req.Email);
            if (e is null || !AuthStore.MotValide(req.Password))
                return Results.BadRequest(new
                {
                    erreur = "Email valide et mot de passe de 12 à 128 caractères requis."
                });

            return store.Creer(e, req.Password!, "citoyen") is null
                ? Results.Conflict(new { erreur = "Compte indisponible." })
                : Results.StatusCode(201);
        }).RequireRateLimiting("auth");

        g.MapPost("/login", (Identifiants req, AuthStore store, Jetons jwt) =>
        {
            var e = AuthStore.EmailValide(req.Email);
            if (e is null || !AuthStore.MotValide(req.Password))
                return Results.Unauthorized();

            var u = store.Connecter(e, req.Password!);
            return u is null
                ? Results.Unauthorized()
                : Results.Ok(jwt.Creer(u));
        }).RequireRateLimiting("auth");

        g.MapGet("/techniciens", (AuthStore store) => store.Techniciens())
            .RequireAuthorization("admin");

        g.MapPost("/techniciens", (NouveauTechnicien req, AuthStore store) =>
        {
            var e = AuthStore.EmailValide(req.Email);
            if (e is null || !AuthStore.MotValide(req.Password))
                return Results.BadRequest(new
                {
                    erreur = "Email valide et mot de passe de 12 à 128 caractères requis."
                });

            var u = store.Creer(e, req.Password!, "tech");
            return u is null
                ? Results.Conflict()
                : Results.Ok(u);
        }).RequireAuthorization("admin").RequireRateLimiting("auth");
    }
}