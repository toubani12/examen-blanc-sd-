# ECOM CQRS : examen blanc Systèmes Distribués

Gestion de commandes clients en micro-services pilotés par les événements, avec les patterns **Event Sourcing** et **CQRS**.
Stack : Spring Boot 3.5.16, Spring Cloud 2025.0.3, Axon Framework 4.12.3 + Axon Server 2026.1, Kafka 3.9 (KRaft) et Kafka Streams, MySQL 8, Keycloak 26.8, Angular 22.

Auteur : Badr Eddine Toubani, Master SDIA, ENSET Mohammedia. Examen blanc du Pr. Mohamed Youssfi.
Toutes les sorties citées dans le rapport viennent d'une exécution réelle de la stack sur macOS (Docker Desktop), le 30/11/2026.

## Réponses aux questions

| # | Question | Où |
|---|---|---|
| 1 | Architecture technique | `docs/architecture.png` |
| 2 | Diagramme de classes | `docs/classes-domain.png`, `docs/classes-cqrs.png` |
| 3 | Axon Server et Kafka | `docker-compose.yml` (services `axonserver`, `kafka`, `kafka-init`) |
| 4 | Customer-Service | `customer-service/` (packages `command` et `query`) |
| 5 | Inventory-Service | `inventory-service/` |
| 6 | Order-Service | `order-service/` (+ pont Axon vers Kafka) |
| 7 | Gateway, Eureka, Config | `gateway-service/`, `discovery-service/`, `config-service/` + `config-repo/` |
| 8 | Kafka Streams (fenêtres de 5 s) | `analytics-service/` |
| 9 | Front Angular | `front-end/` |
| 10 | Sécurité OAuth2/OIDC Keycloak | `keycloak/ecom-realm-realm.json`, `SecurityConfig` de chaque service |
| 11 | docker-compose | `docker-compose.yml` + un `Dockerfile` par module |

## Architecture

![architecture](docs/architecture.png)

- Chaque service fonctionnel est découplé en une **partie Command** (agrégat `@Aggregate` event-sourcé, `@CommandHandler`, `@EventSourcingHandler`) et une **partie Query** (projection JPA dans MySQL, `@EventHandler`, `@QueryHandler`).
- Axon Server joue trois rôles : Event Store, Command Bus et Query Bus distribués. Order-Service interroge Customer-Service et Inventory-Service **par le Query Bus**, sans aucun appel REST direct entre services. À l'activation d'une commande, il envoie `DecreaseProductStockCommand` à Inventory-Service **par le Command Bus**.
- `OrderKafkaPublisher` republie chaque `OrderCreatedEvent` dans le topic Kafka `orders`. `analytics-service` agrège ce flux avec Kafka Streams en fenêtres tumbling de 5 s (nombre et total), et l'expose en Server-Sent Events.

## Ports

| Service | Port |
|---|---|
| front-end (nginx) | 4200 |
| gateway-service | 8080 |
| customer / inventory / order / analytics | 8081 / 8082 / 8083 / 8084 |
| discovery-service (Eureka) | 8761 |
| config-service | 9999 |
| Axon Server (UI / gRPC) | 8024 / 8124 |
| Kafka | 9092 |
| MySQL | 3307 |
| Keycloak | 8180 |

## Lancer le projet

Prérequis : JDK 21, Maven, Node 22+, Docker.

```bash
mvn -DskipTests package                          # 8 modules Maven (JDK 21)
(cd front-end && npm install && npm run build)    # build Angular
docker compose up -d --build     # 13 conteneurs, API prête en ~2 min 30
open http://localhost:4200       # admin1 / 1234 (ADMIN) ou user1 / 1234 (USER)
```

Consoles : Axon Server http://localhost:8024, Eureka http://localhost:8761, Keycloak http://localhost:8180 (admin / admin).

Tester l'API avec un jeton Keycloak :

```bash
TOKEN=$(curl -s -X POST http://localhost:8180/realms/ecom-realm/protocol/openid-connect/token \
  -d grant_type=password -d client_id=ecom-front -d username=admin1 -d password=1234 | jq -r .access_token)
curl -H "Authorization: Bearer $TOKEN" localhost:8080/api/products/queries
curl -N localhost:8080/api/analytics/stream                  # flux SSE des fenêtres de 5 s
```

Arrêt : `docker compose stop` (données conservées) ou `docker compose down -v` (tout supprimer).

## API (via la gateway, JWT obligatoire sauf analytics)

| Méthode | Chemin | Rôle |
|---|---|---|
| POST / PUT | `/api/customers/commands[/{id}]` | ADMIN |
| GET | `/api/customers/queries[/{id}]` | authentifié |
| POST | `/api/categories/commands`, `/api/products/commands` | ADMIN |
| PUT | `/api/products/commands/{id}/stock`, `/{id}/state` | ADMIN |
| GET | `/api/categories/queries`, `/api/products/queries[/{id}]` | authentifié |
| POST | `/api/orders/commands` | USER ou ADMIN |
| PUT | `/api/orders/commands/{id}/status` | ADMIN |
| GET | `/api/orders/queries[/{id}]` | authentifié |
| GET | `/api/{customers,products,orders}/commands/{id}/events` | authentifié (historique Event Store) |
| GET | `/api/analytics/windows`, `/api/analytics/stream` (SSE) | public |

## Points notables relevés pendant l'exécution

- Axon Framework 4.13.2 lève `NoClassDefFoundError: ConfirmationWithConsistencyMarker` avec le connecteur 2025.2.1 imposé par son BOM. Le projet est donc fixé sur **4.12.3**.
- Avec le sérialiseur Jackson, une réponse `List<DTO>` traverse Axon Server sans son type générique. Les requêtes multiples renvoient donc des records enveloppes (`CustomerList`, `ProductList`, `CategoryList`, `OrderList`).
- Le topic `orders` doit exister (3 partitions) avant le démarrage de Kafka Streams : c'est le rôle du service `kafka-init`.
- Axon Server tourne en mode non enregistré (bandeau « trial 12 hours ») : suffisant pour un examen, pas pour une production.
