// Projet : Gestion des incidents | Program.cs | Routes de l'API | Responsable : Baoutoul Anouar

var builder = WebApplication.CreateBuilder(args);
builder.Services.AddEndpointsApiExplorer();
builder.Services.AddSwaggerGen();

var dossier = Path.Combine(builder.Environment.ContentRootPath, "App_Data");
Directory.CreateDirectory(dossier);

builder.Services.AddSingleton(
    new IncidentRepository(Path.Combine(dossier, "incidents.db")));

var app = builder.Build();

if (app.Environment.IsDevelopment())
{
    app.UseSwagger();
    app.UseSwaggerUI();
}

app.MapGet("/", () => Results.Redirect("/api/incidents"));

var incidents = app.MapGroup("/api/incidents");

// Active la route de modification de l'état créée par Yassine
incidents.MapIncidentEtatEndpoints();

incidents.MapGet(
    "/",
    (IncidentRepository depot, CancellationToken ct) =>
        depot.ListerAsync(ct));

incidents.MapGet(
    "/{id}",
    async (string id, IncidentRepository depot, CancellationToken ct) =>
    {
        if (id.Length != 24 || !id.All(Uri.IsHexDigit))
        {
            return Results.BadRequest(
                new { erreur = "Identifiant invalide." });
        }

        var incident = await depot.LireAsync(
            id.ToLowerInvariant(), ct);

        return incident is null
            ? Results.NotFound()
            : Results.Ok(incident);
    });

incidents.MapPost(
    "/",
    async (NouveauIncident saisie, IncidentRepository depot, CancellationToken ct) =>
    {
        var description = saisie.Description?.Trim();
        var localisation = saisie.Localisation?.Trim();

        if (string.IsNullOrEmpty(description) ||
            description.Length > 1000 ||
            string.IsNullOrEmpty(localisation) ||
            localisation.Length > 200)
        {
            return Results.BadRequest(new
            {
                erreur = "Renseigne une description (1000 caractères max.) et un lieu (200 max.)."
            });
        }

        if (saisie.Categorie?.Length > 80 ||
            saisie.Urgence?.Length > 40)
        {
            return Results.BadRequest();
        }

        var incident = await depot.CreerAsync(
            description,
            localisation,
            saisie.Categorie?.Trim(),
            saisie.Urgence?.Trim(),
            ct);

        return Results.Created(
            $"/api/incidents/{incident.Id}",
            incident);
    });

app.Run();

record NouveauIncident(
    string? Description,
    string? Localisation,
    string? Categorie = null,
    string? Urgence = null);

record Incident(
    string Id,
    string Description,
    string Localisation,
    string Etat,
    string? Categorie,
    string? Urgence);