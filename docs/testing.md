# Testing

## Teststrategie

| Testart | Wo | Was wird getestet | Werkzeuge |
|---|---|---|---|
| Unit-Tests | In jedem Service | Logik ohne Spring und ohne Datenbank, z.B. Preis berechnen, Status wechseln, Bestand reduzieren | JUnit 5, Mockito |
| Integrationstests | catalog, cart, order, inventory, customer | Controller, Repository und Kafka zusammen mit einer echten Datenbank | Spring Boot Test, Testcontainers (MongoDB, Redis, PostgreSQL, Kafka) |
| Fallback-Tests | cart, catalog (überall wo Feign benutzt wird) | Was passiert, wenn der andere Service nicht antwortet. Der Circuit Breaker muss den Fallback aufrufen | Spring Boot Test, gemockter Feign Client / WireMock |
| E2E-Tests | Ganzes System mit docker compose | Der ganze Bestelldurchlauf über das Gateway, so wie ihn ein Kunde macht | HTTP-Aufrufe (z.B. REST Assured oder Postman) |

Alle Tests laufen mit `./mvnw verify`. Für die Integrationstests muss Docker laufen, weil Testcontainers die Datenbanken startet.

## Testfall: Bestelldurchlauf

**Vorbedingungen**

- Alle Services laufen (docker compose)
- Es gibt einen Kunden `test@shop.ch` mit Passwort
- Im Katalog gibt es ein Produkt, im Lager hat es einen Bestand von 10
- Der Warenkorb vom Kunden ist leer

**Schritte**

| Nr. | Schritt | Erwartet |
|---|---|---|
| 1 | `POST /api/auth/login` mit E-Mail und Passwort | 200, die Antwort enthält ein JWT |
| 2 | `POST /api/cart/items` mit der Produkt-ID und Menge 2 (mit JWT) | 200, das Produkt ist mit Menge 2 im Warenkorb |
| 3 | `POST /api/cart/checkout` (mit JWT) | 200/201, die Antwort enthält eine orderId |
| 4 | Kurz warten, weil Kafka asynchron ist | – |
| 5 | `GET /api/orders/{orderId}` | Status ist `CONFIRMED` |
| 6 | `GET /api/inventory/{productId}` | Bestand ist 8 (um 2 reduziert) |
| 7 | `GET /api/cart` | Warenkorb ist leer |

## Fehlerfall: zu wenig an Lager

**Vorbedingungen** wie oben, aber im Lager hat das Produkt nur einen Bestand von 1.

| Nr. | Schritt | Erwartet |
|---|---|---|
| 1 | Login wie oben | JWT |
| 2 | `POST /api/cart/items` mit Menge 2 | Produkt ist im Warenkorb |
| 3 | `POST /api/cart/checkout` | Antwort enthält eine orderId |
| 4 | Kurz warten | – |
| 5 | `GET /api/orders/{orderId}` | Status ist `REJECTED` |
| 6 | `GET /api/inventory/{productId}` | Bestand ist immer noch 1 |
| 7 | `GET /api/cart` | Das Produkt ist noch im Warenkorb, damit der Kunde die Menge ändern kann |

## Testabdeckung (JaCoCo)

Kommt später.

## KI

Kommt später.
