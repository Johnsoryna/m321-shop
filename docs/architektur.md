# Architektur

## Idee

Wir bauen einen kleinen Online-Shop mit Microservices. Ein Kunde kann sich anmelden, Produkte im Katalog anschauen, sie in den Warenkorb legen und eine Bestellung auslösen. Das Lager wird dabei über Kafka reserviert, damit die Bestellung nicht direkt vom Lager-Service abhängig ist.

## Services

| Service | Port | Aufgabe | Datenbank | Wichtigste Endpunkte |
|---|---|---|---|---|
| discovery-service | 8761 | Eureka Server, alle Services melden sich hier an | – | Eureka Dashboard `/` |
| api-gateway | 8080 | Einziger Eingang für das Frontend, Routing zu den Services, prüft das JWT | – | `/api/**` |
| catalog-service | 8081 | Produkte verwalten und anzeigen | MongoDB | `GET /products`, `GET /products/{id}`, `POST /products` |
| cart-service | 8082 | Warenkorb pro Kunde, löst die Bestellung aus | Redis | `GET /cart`, `POST /cart/items`, `DELETE /cart/items/{productId}`, `POST /cart/checkout` |
| order-service | 8083 | Bestellungen anlegen und Status führen | PostgreSQL | `POST /orders`, `GET /orders`, `GET /orders/{id}` |
| inventory-service | 8084 | Lagerbestand führen und reservieren | PostgreSQL | `GET /inventory/{productId}`, `PUT /inventory/{productId}` |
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
    GW -. sucht Services .-> EUR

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

## Events

Über Kafka laufen zwei Topics. Die Nachrichten sind JSON und der Key ist immer die `orderId`, damit alle Nachrichten zu einer Bestellung in der richtigen Reihenfolge ankommen.

| Topic | Sender | Empfänger (Consumer-Gruppe) | Wann |
|---|---|---|---|
| `order-placed` | order-service | inventory-service (`inventory-service`) | Eine Bestellung wurde mit Status `PENDING` gespeichert |
| `stock-result` | inventory-service | order-service (`order-service`), cart-service (`cart-service`) | Das Lager hat die Bestellung geprüft |

### order-placed

```json
{
  "orderId": "8e745cd4-d54b-4c98-9b7f-a354302f7757",
  "customerId": "2fd174c4-51c3-43cb-beaf-760dab2e2953",
  "items": [
    { "productId": "p-1001", "quantity": 2 },
    { "productId": "p-1003", "quantity": 1 }
  ]
}
```

### stock-result

```json
{
  "orderId": "8e745cd4-d54b-4c98-9b7f-a354302f7757",
  "customerId": "2fd174c4-51c3-43cb-beaf-760dab2e2953",
  "status": "OK",
  "items": [
    { "productId": "p-1001", "quantity": 2 },
    { "productId": "p-1003", "quantity": 1 }
  ]
}
```

| Feld | Typ | Bedeutung |
|---|---|---|
| `orderId` | UUID | ID der Bestellung im order-service |
| `customerId` | UUID | ID vom Kunden. Der cart-service findet damit den richtigen Warenkorb |
| `items[].productId` | String | ID vom Produkt im Katalog |
| `items[].quantity` | Zahl, mindestens 1 | Bestellte Menge |
| `status` | `OK` oder `INSUFFICIENT_STOCK` | Nur in `stock-result`. Bei `OK` wurde der Bestand von allen Produkten reduziert, bei `INSUFFICIENT_STOCK` von keinem |

Regeln:

- Jeder Service hat seine eigenen Klassen für die Events, es gibt kein gemeinsames Modul. Darum schicken wir keinen Java-Typ im Header mit, der Empfänger legt selber fest, in welche Klasse er die Nachricht liest.
- Der Sender legt sein Topic beim Start selber an (`NewTopic`), wir verlassen uns nicht auf das automatische Anlegen.
- Kafka kann eine Nachricht mehr als einmal liefern. Jeder Empfänger muss damit umgehen können, dass die gleiche `orderId` zweimal kommt.
- `items` steht auch in `stock-result`, damit der cart-service nur die bestellten Mengen aus dem Warenkorb entfernt und nicht alles, was in der Zwischenzeit dazugekommen ist.

## Entscheidungen

### Datenbanken

- **MongoDB für den Katalog:** Produkte haben nicht alle die gleichen Eigenschaften (z.B. Grösse bei Kleidern, Speicher bei Handys). Mit Dokumenten müssen wir dafür nicht jedes Mal das Schema anpassen.
- **Redis für den Warenkorb:** Der Warenkorb wird oft gelesen und geändert und muss schnell sein. Die Daten sind nur kurz wichtig, darum passt ein Key-Value Store im Speicher gut.
- **PostgreSQL für Bestellung, Lager und Kunden:** Hier brauchen wir Transaktionen und die Daten müssen konsistent sein. Eine Bestellung oder ein Lagerbestand darf nicht halb gespeichert werden. Jeder Service hat seine eigene Datenbank, die Tabellen legen wir mit Flyway an.

### Kafka für die Lagerreservation

Der order-service ruft das Lager nicht direkt auf, sondern schickt ein Event. So kann eine Bestellung auch angenommen werden, wenn der inventory-service kurz nicht läuft, er arbeitet die Events dann später ab. Die Services sind dadurch weniger aneinander gekoppelt.

### Sicherheit

Die Passwörter werden im customer-service nur als Hash gespeichert. Beim Login bekommt der Kunde ein JWT. Das Gateway prüft das Token bei jeder Anfrage. Die Services selber sind von aussen nicht direkt erreichbar, nur über das Gateway.
