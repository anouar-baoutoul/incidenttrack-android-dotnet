// Projet : Gestion des incidents | Démarrage du serveur .NET | Responsable : Baoutoul Anouar
using Microsoft.AspNetCore.Authentication.JwtBearer;
using Microsoft.OpenApi;
using Microsoft.IdentityModel.Tokens;
using System.Security.Claims;
using System.Security.Cryptography;
using System.Threading.RateLimiting;
using Microsoft.AspNetCore.RateLimiting;

var builder = WebApplication.CreateBuilder(args);

builder.Services.AddEndpointsApiExplorer();
builder.Services.AddSwaggerGen(o =>
{
    o.SwaggerDoc("v1", new OpenApiInfo
    {
        Title = "IncidentTrack API",
        Version = "v3"
    });
    o.AddSecurityDefinition("Bearer", new OpenApiSecurityScheme
    {
        Type = SecuritySchemeType.Http,
        Scheme = "bearer",
        BearerFormat = "JWT",
        Description = "Jeton de connexion JWT (sans le préfixe Bearer)."
    });
    o.AddSecurityRequirement(doc => new OpenApiSecurityRequirement
    {
        [new OpenApiSecuritySchemeReference("Bearer", doc)] = []
    });
});

var dossier = Path.Combine(builder.Environment.ContentRootPath, "App_Data");
Directory.CreateDirectory(dossier);
var fichier = Path.Combine(dossier, "incidents.db");

var comptes = new AuthStore(fichier);
comptes.InitialiserAdmin(builder.Configuration);
builder.Services.AddSingleton(comptes);
builder.Services.AddSingleton(new IncidentRepository(fichier));

// Clé éphémère : un redémarrage invalide les sessions existantes.
var cle = new SymmetricSecurityKey(RandomNumberGenerator.GetBytes(32));
builder.Services.AddSingleton(new Jetons(cle));

builder.Services
    .AddAuthentication(JwtBearerDefaults.AuthenticationScheme)
    .AddJwtBearer(o =>
    {
        o.MapInboundClaims = false;
        o.Events = new JwtBearerEvents
        {
            OnTokenValidated = ctx =>
            {
                var u = ctx.Principal;
                if (u is null
                    || !comptes.SessionValide(
                        u.FindFirstValue("sub"),
                        u.FindFirstValue("role"),
                        u.FindFirstValue("ver")))
                    ctx.Fail("Session révoquée.");
                return Task.CompletedTask;
            }
        };
        o.TokenValidationParameters = new TokenValidationParameters
        {
            ValidateIssuer = true,
            ValidIssuer = Jetons.Issuer,
            ValidateAudience = true,
            ValidAudience = Jetons.Issuer,
            ValidateIssuerSigningKey = true,
            IssuerSigningKey = cle,
            ValidateLifetime = true,
            RequireExpirationTime = true,
            ClockSkew = TimeSpan.FromSeconds(15),
            RoleClaimType = "role",
            NameClaimType = "sub",
            ValidAlgorithms = new[] { SecurityAlgorithms.HmacSha256 }
        };
    });

builder.Services.AddAuthorization(o =>
{
    foreach (var r in new[] { "admin", "tech", "citoyen" })
        o.AddPolicy(r, p => p.RequireRole(r));
});

builder.Services.AddRateLimiter(o =>
{
    o.RejectionStatusCode = 429;
    o.AddPolicy("auth", ctx => RateLimitPartition.GetFixedWindowLimiter(
        ctx.Connection.RemoteIpAddress?.ToString() ?? "local",
        _ => new FixedWindowRateLimiterOptions
        {
            PermitLimit = 12,
            Window = TimeSpan.FromMinutes(1),
            QueueLimit = 0
        }));
});

var app = builder.Build();

if (app.Environment.IsDevelopment())
{
    app.UseSwagger();
    app.UseSwaggerUI();
}

app.UseRateLimiter();
app.UseAuthentication();
app.UseAuthorization();

app.MapGet("/", () => Results.Redirect("/health"));
app.MapGet("/health", () => Results.Ok(new { status = "ok" }));

app.MapAuth();
app.MapFinalisation();

var incidents = app.MapGroup("/api/incidents").RequireAuthorization();

app.MapGet("/api/notifications",
        (ClaimsPrincipal u, IncidentRepository d, CancellationToken ct) =>
            d.HistoriqueAsync(u.Id(), u.Role(), null, ct))
    .RequireAuthorization();

incidents.MapGet("/{id}/historique", async (
    string id,
    ClaimsPrincipal u,
    IncidentRepository d,
    CancellationToken ct) =>
{
    if (!InterventionEndpoints.IdValide(id))
        return Results.BadRequest();

    id = id.ToLowerInvariant();

    if (!await d.AccessibleAsync(id, u.Id(), u.Role(), ct))
        return Results.NotFound();

    return Results.Ok(await d.HistoriqueAsync(u.Id(), u.Role(), id, ct));
});

incidents.MapPut("/{id}/affectation", async (
    string id,
    AffectationRequest req,
    IncidentRepository d,
    CancellationToken ct) =>
{
    if (!InterventionEndpoints.IdValide(id)
        || string.IsNullOrWhiteSpace(req.TechnicienId))
        return Results.BadRequest();

    return await d.AffecterAsync(id.ToLowerInvariant(), req.TechnicienId, ct)
        ? Results.NoContent()
        : Results.Conflict(new { erreur = "Affectation impossible." });
}).RequireAuthorization("admin");

incidents.MapIncidentEtatEndpoints();
incidents.MapInterventionEndpoints();

incidents.MapGet("/",
    (ClaimsPrincipal u, IncidentRepository depot, CancellationToken ct) =>
        depot.ListerAsync(u.Id(), u.Role(), ct));

incidents.MapGet("/{id}", async (
    string id,
    ClaimsPrincipal u,
    IncidentRepository depot,
    CancellationToken ct) =>
{
    if (!InterventionEndpoints.IdValide(id))
        return Results.BadRequest(new { erreur = "Identifiant invalide." });

    if (!await depot.AccessibleAsync(id.ToLowerInvariant(), u.Id(), u.Role(), ct))
        return Results.NotFound();

    var incident = await depot.LireAsync(id.ToLowerInvariant(), ct);
    return incident is null ? Results.NotFound() : Results.Ok(incident);
});

incidents.MapPost("/", async (
    NouveauIncident saisie,
    ClaimsPrincipal u,
    IncidentRepository depot,
    CancellationToken ct) =>
{
    var description = saisie.Description?.Trim();
    var localisation = saisie.Localisation?.Trim();

    if (string.IsNullOrEmpty(description)
        || description.Length > 1000
        || string.IsNullOrEmpty(localisation)
        || localisation.Length > 200)
        return Results.BadRequest(new
        {
            erreur = "Description et lieu obligatoires."
        });

    if (saisie.Categorie?.Length > 80 || saisie.Urgence?.Length > 40)
        return Results.BadRequest();

    byte[]? photo = null;
    if (saisie.Photo is not null)
    {
        if (!InterventionEndpoints.LirePhoto(saisie.Photo, out var image))
            return Results.BadRequest(new
            {
                erreur = "Photo JPEG invalide (1 Mo maximum)."
            });
        photo = image;
    }

    var incident = await depot.CreerAsync(
        description,
        localisation,
        saisie.Categorie?.Trim(),
        saisie.Urgence?.Trim(),
        ct,
        u.Id(),
        photo);

    return Results.Created($"/api/incidents/{incident.Id}", incident);
}).RequireAuthorization("citoyen");

app.Run();

record NouveauIncident(
    string? Description,
    string? Localisation,
    string? Categorie = null,
    string? Urgence = null,
    string? Photo = null);

record Incident(
    string Id,
    string Description,
    string Localisation,
    string Etat,
    string? Categorie,
    string? Urgence,
    bool Affecte = false);