# M321 Shop

Online-Shop mit Microservices für das Modul 321.

## Team

- John Leonhardt
- Milo Ruf

## Build und Tests

```
./mvnw verify
```

Für die Tests muss Docker laufen (Testcontainers).

## Admin-Zugang

Nur für lokal: `admin@shop.ch` / `admin1234`

Der customer-service braucht die Umgebungsvariable `JWT_SECRET` (mindestens 32 Zeichen).

## Dokumentation

- [Architektur](docs/architektur.md)
- [Testing](docs/testing.md)
- [Arbeitsweise](docs/arbeitsweise.md)
