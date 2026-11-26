# DSY – Slagteri-sporbarhedssystem

Kursusprojekt i Distribuerede systemer (DSY), VIA University College.
Systemet simulerer et slagteri med tre stationer og gør det muligt at spore,
hvilke dyr der indgår i hvilke produkter, så produkter kan kaldes tilbage (recall).

## Indhold

| Del | Hvad | Hvor |
|---|---|---|
| Part 1 | Domænemodel og C1 (System Context) | `docs/diagrams/` |
| Part 2 | gRPC-service: dyr i et produkt og produkter for et dyr | `src/main/proto`, `org.example.traceability` |
| Part 3 | REST-service til registrering af dyr | `org.example.animal` |
| Part 3.5 | Hele systemet med de tre stationer, JPA-repositories og et servicelag | `org.example.animal`, `org.example.cutting`, `org.example.packing` |
| Part 4 | Stationerne kommunikerer med backend gennem RabbitMQ | `station-app/`, `org.example.messaging` |
| C4 | C1, C2 og C3 for backend og station (PlantUML-kilde og SVG) | `docs/diagrams/` |

## Arkitektur

```
Station 1 (8091)  ──animal.registered──────────────┐
Station 2 (8092)  ──tray.created, part.registered──┼──►  RabbitMQ: exchange "slaughterhouse"
Station 3 (8093)  ──product.packed─────────────────┘         │
                                                             ▼  køerne backend.animals, .trays, .parts, .products
                                                     Backend (8081)  ──►  H2-database
                                                             ▲
                                     Myndighed  ──gRPC 9090──┘  (recall)
```

- **Stationerne** (`station-app`) tager imod registreringer med REST, validerer dem og sender dem som JSON-beskeder til RabbitMQ. De svarer `202 Accepted`, fordi backend gemmer registreringen senere.
- **Kan stationen ikke nå RabbitMQ**, lægges beskeden i en lokal outbox, og stationen arbejder videre. Outboxen prøves igen hvert 5. sekund i samme rækkefølge. Det opfylder kravet "work shouldn't stop at a station just because the network is down".
- **Backend** henter beskederne fra sine køer (`RegistrationListener`) og gemmer dem med de samme services, som REST-controllerne bruger. Mens backend er nede, venter beskederne i køerne.
- **En besked, der fejler**, fx en del, hvis dyr ikke er registreret endnu, prøves igen efter 2, 4, 8 og 16 sekunder. Fejler den stadig, havner den i køen `backend.rejected`.
- **Recall** er stadig direkte og synkron med gRPC, fordi myndigheden skal have svaret med det samme.

## Teknologi

- Java 25 (LTS), Spring Boot 3.5, Maven
- Spring Data JPA og H2 (fil-database i `data/`, oprettes automatisk)
- gRPC og Protocol Buffers
- RabbitMQ 4 og Spring AMQP
- springdoc OpenAPI (Swagger UI)
- JUnit 5, MockMvc og Mockito

## Kør hele systemet

**1. Start RabbitMQ.** Installér det efter kursets vejledning (øvelse 8.2), eller brug Docker:

```bash
docker compose up -d
```

Web-konsollen ligger på http://localhost:15672 (bruger `guest`, kode `guest`).

**2. Start backend.** Kør `Main` i IntelliJ, eller brug:

```bash
mvn spring-boot:run
```

Start backend før stationerne første gang. Det er backend, der opretter køerne, og en besked til exchangen går tabt, hvis der ikke er nogen kø at lægge den i.

**3. Start de tre stationer**, hver i sin terminal:

```bash
cd station-app
mvn spring-boot:run -Dspring-boot.run.profiles=station1
mvn spring-boot:run -Dspring-boot.run.profiles=station2
mvn spring-boot:run -Dspring-boot.run.profiles=station3
```

I IntelliJ: lav tre run-konfigurationer af `StationApplication` med *Active profiles* `station1`, `station2` og `station3`.

| Service | Adresse |
|---|---|
| Station 1 | http://localhost:8091 |
| Station 2 | http://localhost:8092 |
| Station 3 | http://localhost:8093 |
| Backend REST | http://localhost:8081 |
| Swagger UI | http://localhost:8081/swagger-ui.html |
| H2-konsol | http://localhost:8081/h2-console (JDBC URL: `jdbc:h2:file:./data/slaughterhouse`, bruger `sa`) |
| gRPC | `localhost:9090` (kontrakt: `src/main/proto/traceability.proto`) |
| RabbitMQ | `localhost:5672`, web-konsol http://localhost:15672 |

Har du en gammel database fra før Part 3.5, så slet `data/slaughterhouse.mv.db`. Bakkerne har fået et bakkenummer, og `DataLoader` opretter testdata igen ved næste start.

## Et dyr gennem systemet (Part 4)

Send med Postman, i denne rækkefølge:

| Station | Request | Body |
|---|---|---|
| 1 | `POST localhost:8091/animals` | `{"registrationNumber":"DK-100","arrivalDate":"2026-11-26","weight":112.5,"origin":"Hansens Gård"}` |
| 2 | `POST localhost:8092/trays` | `{"trayNumber":"B-10","partType":"skinke","maxWeight":20}` |
| 2 | `POST localhost:8092/trays` | `{"trayNumber":"B-11","partType":"ribben","maxWeight":15}` |
| 2 | `POST localhost:8092/parts` | `{"animalRegistrationNumber":"DK-100","partType":"skinke","weight":8.2,"trayNumber":"B-10"}` |
| 2 | `POST localhost:8092/parts` | `{"animalRegistrationNumber":"DK-100","partType":"ribben","weight":4.1,"trayNumber":"B-11"}` |
| 3 | `POST localhost:8093/products` | `{"productType":"HALF_ANIMAL","trayNumbers":["B-10","B-11"]}` |

Hver station svarer `{"status":"SENT","pendingInOutbox":0}`. Tjek derefter i backend, at det er gemt, fx `GET localhost:8081/trays/B-10`, og lav recall med gRPC: `GetProductsForAnimal {"registration_number":"DK-100"}`.

**Prøv, at stationen virker uden netværk:** stop RabbitMQ (`docker compose stop`), og send en registrering. Stationen svarer `QUEUED_LOCALLY`, og `GET /outbox` viser, hvor mange der venter. Start RabbitMQ igen (`docker compose start`), og outboxen bliver tømt.

**Prøv time uncoupling:** stop backend, og send registreringer. De venter i køerne (se web-konsollen), og backend gemmer dem, når den starter igen.

## Backend REST API (Part 3 og 3.5)

Registreringerne kan også sendes direkte til backend. Det er Part 3.5-versionen uden RabbitMQ.

| Station | Metode | URI | Svar |
|---|---|---|---|
| 1 | `POST` | `/animals` | 201 og Location, 400 ved ugyldige data, 409 hvis nummeret findes |
| 1 | `GET` | `/animals/{registrationNumber}` | 200 eller 404 |
| 1 | `GET` | `/animals?date=2026-10-22` eller `?origin=Hansens Gård` | Filtreret liste |
| 2 | `POST` | `/trays` | 201, 409 hvis bakkenummeret findes |
| 2 | `GET` | `/trays/{trayNumber}` | Bakken med nuværende vægt og antal dele |
| 2 | `POST` | `/parts` | 201. 404 for ukendt dyr eller bakke. 409, hvis bakken har en anden slags dele eller bliver for tung |
| 2 | `GET` | `/parts/{id}` | 200 eller 404 |
| 3 | `POST` | `/products` | 201. 404 for ukendt bakke. 409, hvis en bakke er tom, en `PART_PACKAGE` blander dele, eller et `HALF_ANIMAL` mangler dele |
| 3 | `GET` | `/products/{id}` | 200 eller 404 |

Et `HALF_ANIMAL` skal indeholde de dele, der står i `app.half-animal-parts` (standard: `skinke,ribben`).

## gRPC (Part 2)

| RPC | Request | Svar |
|---|---|---|
| `GetAnimalsForProduct` | `{ "product_id": 2 }` | Registreringsnumre på alle dyr i produktet |
| `GetProductsForAnimal` | `{ "registration_number": "A-1" }` | Alle produkter, dyret kan indgå i (recall) |

Sporing sker gennem kæden Produkt → Bakke → Del → Dyr. Et produkt refererer til
bakker, og en bakke kan indeholde dele fra flere dyr. Derfor finder recall alle
produkter, der *kan* indeholde dyret. Ukendte id'er giver `NOT_FOUND`.

Kan afprøves i Postman (New → gRPC → importér `traceability.proto`) eller BloomRPC.

## Tests

```bash
mvn test                  # backend: 32 tests
cd station-app && mvn test   # stationer: 5 tests
```

| Testklasse | Hvad |
|---|---|
| `AnimalControllerTest` | Station 1 i backend: 201, 400, 404, 409 og filtrering |
| `CuttingControllerTest` | Station 2 i backend: bakker, dele, forkert type, fuld bakke |
| `PackingControllerTest` | Station 3 i backend: delpakker, halve dyr, tomme og ukendte bakker |
| `TraceabilityServiceTest` | gRPC-recall gennem en rigtig klient-stub |
| `RegistrationListenerTest` | JSON fra en station bliver til backendens typer, hele kæden gemmes, dubletter ignoreres |
| `StationPublisherTest` | Outboxen: stationen arbejder videre uden netværk og sender i rækkefølge bagefter |
| `Station2ControllerTest` | Stationen svarer 202 og sender beskeden, eller afviser ugyldige data med 400 |

Backend-testene bruger en database i hukommelsen og gRPC-port 9091 og starter ikke RabbitMQ-listenerne
(`src/test/resources/application.properties`). Testene kræver altså ikke, at RabbitMQ kører.
Hele systemet er afprøvet med rigtig RabbitMQ i de fire scenarier ovenfor.

## Projektstruktur

```
docker-compose.yml        RabbitMQ
docs/diagrams/            C1, C2, C3 (backend) og C3 (station), .puml og .svg
src/main/proto/           gRPC-kontrakt (traceability.proto)
src/main/java/org/example/
  animal/                 Station 1: entity, repository, service, controller
  cutting/                Station 2: service, controller og DTO'er for bakker og dele
  packing/                Station 3: service, controller og DTO'er for produkter
  traceability/           Entities (Part, Tray, Product), repositories, gRPC-service og -server
  messaging/              Part 4: RabbitMQ-opsætning og listener
  common/                 Fælles exceptions (404 og 409)
station-app/              Part 4: stationerne (én Spring Boot-app, tre profiler)
src/test/                 JUnit-tests og testkonfiguration
```
