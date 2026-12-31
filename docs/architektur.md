# Architektur

## Idee

Wir bauen einen kleinen Online-Shop mit Microservices. Ein Kunde kann sich anmelden, Produkte im Katalog anschauen, sie in den Warenkorb legen und eine Bestellung auslösen. Der Lagerbestand wird dabei über Kafka reduziert, damit die Bestellung nicht direkt vom Lager-Service abhängig ist.

## Services

| Service | Port | Aufgabe | Datenbank | Wichtigste Endpunkte |
|---|---|---|---|---|
| discovery-service | 8761 | Eureka Server, alle Services melden sich hier an | – | Eureka Dashboard `/` |
| api-gateway | 8080 | Einziger Eingang für das Frontend, Routing zu den Services, prüft das JWT | – | `/api/**` |
| catalog-service | 8081 | Produkte verwalten und anzeigen | MongoDB | `GET /products`, `GET /products/{id}`, `POST /products` |
| cart-service | 8082 | Warenkorb pro Kunde, löst die Bestellung aus | Redis | `GET /cart`, `POST /cart/items`, `DELETE /cart/items/{productId}`, `POST /cart/checkout` |
| order-service | 8083 | Bestellungen anlegen und Status führen | PostgreSQL | `POST /orders`, `GET /orders`, `GET /orders/{id}` |
| inventory-service | 8084 | Lagerbestand führen und bei Bestellungen reduzieren | PostgreSQL | `GET /inventory/{productId}`, `PUT /inventory/{productId}` |
| customer-service | 8085 | Registrierung und Login, gibt das JWT aus | PostgreSQL | `POST /auth/register`, `POST /auth/login`, `GET /customers/me` |

## Architekturskizze

```mermaid
flowchart TB
    FE[Frontend] --> GW[API Gateway<br/>prüft JWT]
    EUR[Eureka<br/>discovery-service]

    subgraph S[Services]
        direction LR
        CUS[customer-service] --- PGC[(PostgreSQL)]
        CAT[catalog-service] --- MDB[(MongoDB)]
        CART[cart-service] --- RDS[(Redis)]
        ORD[order-service] --- PGO[(PostgreSQL)]
        INV[inventory-service] --- PGI[(PostgreSQL)]
    end

    subgraph K[Kafka]
        T1[/order-placed/]
        T2[/stock-result/]
    end

    GW --> S
    S -. melden sich an .-> EUR
    GW -. meldet sich an, sucht Services .-> EUR

    CART -- Feign + CB --> CAT
    CART -- Feign + CB --> ORD
    CAT -- Feign + CB --> INV

    ORD --> T1 --> INV
    INV --> T2
    T2 --> ORD
    T2 --> CART
```

Eine übersichtlichere Version der Skizze gibt es als draw.io: [architektur.drawio](architektur.drawio)

Feign-Aufrufe mit Circuit Breaker (CB):

- **cart → catalog:** Beim Hinzufügen holt der Warenkorb Name und Preis vom Produkt. Fallback: das Produkt kann gerade nicht hinzugefügt werden.
- **cart → order:** Beim Checkout wird die Bestellung angelegt. Fallback: Fehlermeldung, der Warenkorb bleibt wie er ist.
- **catalog → inventory:** Für die Anzeige vom Lagerbestand. Fallback: Bestand wird als "unbekannt" angezeigt.

## Bestelldurchlauf

Der Kunde meldet sich über das Gateway beim customer-service an und bekommt ein JWT. Danach legt er Produkte in den Warenkorb, der cart-service holt dafür den Preis über Feign beim catalog-service und speichert alles in Redis. Beim Checkout ruft der cart-service den order-service auf, der die Bestellung mit Status `PENDING` speichert und ein `order-placed` Event auf Kafka schickt. Der inventory-service hört darauf, prüft den Bestand und reduziert ihn, wenn genug da ist. Das Ergebnis schickt er als `stock-result` zurück. Der order-service setzt dann die Bestellung auf `CONFIRMED` oder `REJECTED` und der cart-service leert den Warenkorb, wenn es geklappt hat.

```mermaid
sequenceDiagram
    actor U as Kunde
    participant GW as API Gateway
    participant CUS as customer-service
    participant CART as cart-service
    participant CAT as catalog-service
    participant ORD as order-service
    participant K as Kafka
    participant INV as inventory-service

    U->>GW: POST /api/auth/login
    GW->>CUS: Login weiterleiten
    CUS-->>U: JWT

    U->>GW: POST /api/cart/items (mit JWT)
    GW->>CART: Produkt + Menge
    CART->>CAT: GET /products/{id} (Feign)
    CAT-->>CART: Name, Preis
    CART-->>U: Warenkorb

    U->>GW: POST /api/cart/checkout
    GW->>CART: Checkout
    CART->>ORD: POST /orders (Feign)
    ORD->>ORD: Bestellung speichern (PENDING)
    ORD->>K: order-placed
    ORD-->>CART: orderId
    CART-->>U: Bestellung ist PENDING

    K->>INV: order-placed
    INV->>INV: Bestand prüfen und reduzieren
    INV->>K: stock-result (ok / nicht genug)
    K->>ORD: stock-result
    ORD->>ORD: Status CONFIRMED oder REJECTED
    K->>CART: stock-result
    CART->>CART: Warenkorb leeren (nur wenn ok)
```

## Entscheidungen

### Datenbanken

- **MongoDB für den Katalog:** Produkte haben nicht alle die gleichen Eigenschaften (z.B. Grösse bei Kleidern, Speicher bei Handys). Mit Dokumenten müssen wir dafür nicht jedes Mal das Schema anpassen.
- **Redis für den Warenkorb:** Der Warenkorb wird oft gelesen und geändert und muss schnell sein. Die Daten sind nur kurz wichtig, darum passt ein Key-Value Store im Speicher gut.
- **PostgreSQL für Bestellung, Lager und Kunden:** Hier brauchen wir Transaktionen und die Daten müssen konsistent sein. Eine Bestellung oder ein Lagerbestand darf nicht halb gespeichert werden. Jeder Service hat seine eigene Datenbank, die Tabellen legen wir mit Flyway an.

### Kafka für den Lagerbestand

Der order-service ruft das Lager nicht direkt auf, sondern schickt ein Event. So kann eine Bestellung auch angenommen werden, wenn der inventory-service kurz nicht läuft, er arbeitet die Events dann später ab. Die Services sind dadurch weniger aneinander gekoppelt.

### Sicherheit

Die Passwörter werden im customer-service nur als Hash gespeichert. Beim Login bekommt der Kunde ein JWT. Das Gateway prüft das Token bei jeder Anfrage. Die Services selber sind von aussen nicht direkt erreichbar, nur über das Gateway. In der `docker-compose.yml` gibt darum von den Services nur das Gateway einen Port nach aussen frei.

Es gibt zwei Rollen, `CUSTOMER` und `ADMIN`. Die Rolle steht im JWT. Wer sich registriert, ist immer `CUSTOMER`.

- `POST /products` und `PUT /inventory/{productId}` sind nur für `ADMIN` erlaubt.
- `POST /orders` ist nicht über das Gateway erreichbar, sonst könnte man den Warenkorb umgehen. Nur der cart-service ruft es auf.
- Das Gateway schreibt die Kunden-ID aus dem JWT in den Header `X-Customer-Id`. Schickt der Client diesen Header selber mit, löscht ihn das Gateway vorher. So kann sich niemand als anderer Kunde ausgeben.
