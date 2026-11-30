# ECOM CQRS : commandes en micro-services Event Sourcing / CQRS

![Java](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.16-6DB33F?logo=springboot&logoColor=white)
![Spring Cloud](https://img.shields.io/badge/Spring%20Cloud-2025.0.3-6DB33F?logo=spring&logoColor=white)
![Axon](https://img.shields.io/badge/Axon-4.12.3%20%2B%20Server%202026.1-1A5276)
![Kafka](https://img.shields.io/badge/Kafka-3.9%20KRaft%20%2B%20Streams-231F20?logo=apachekafka&logoColor=white)
![Keycloak](https://img.shields.io/badge/Keycloak-26.8-4D4D4D?logo=keycloak&logoColor=white)
![Angular](https://img.shields.io/badge/Angular-22-DD0031?logo=angular&logoColor=white)
![Docker](https://img.shields.io/badge/docker--compose-13%20services-2496ED?logo=docker&logoColor=white)

Système distribué de gestion de commandes clients, construit en micro-services pilotés par les événements avec les patterns **Event Sourcing** et **CQRS**. Chaque micro-service est découplé en une **partie Command** (agrégat event-sourcé dans Axon Server) et une **partie Query** (projection MySQL). Les commandes créées sont ensuite analysées en temps réel avec **Kafka Streams**.

> Examen blanc **Systèmes Distribués** — Pr. Mohamed Youssfi, ENSET Mohammedia.
> Auteur : **Badr Eddine Toubani**, Master SDIA.
> Tout ce qui est montré ici (captures, sorties, vidéo) vient d'une exécution réelle de la stack sur macOS / Docker Desktop, le 30/11/2026.
> Rapport complet : [`Rapport_ExamenBlanc_SD_TOUBANI.pdf`](Rapport_ExamenBlanc_SD_TOUBANI.pdf).

---

## Démo vidéo

[![Démo : cliquer pour la vidéo complète](docs/demo/demo-preview.gif)](docs/demo/demo.mp4)

Aperçu accéléré ×2,5. **[▶ Vidéo complète en MP4 (1 min 24)](docs/demo/demo.mp4)**, enregistrée dans Chrome sur la stack docker-compose :

| Temps | Scène |
|---|---|
| 0:00 | Connexion OIDC + PKCE sur Keycloak (`admin1`) |
| 0:06 | Tableau de bord alimenté par les projections (partie Query) |
| 0:11 | `CreateCustomerCommand` depuis le formulaire, puis historique de l'agrégat relu dans l'Event Store |
| 0:23 | Catalogue Inventory-Service : états et stock |
| 0:28 | `CreateOrderCommand` : client et produits interrogés via le Query Bus d'Axon |
| 0:33 | Activation : `DecreaseProductStockCommand` envoyée à Inventory-Service, puis `CREEE → ACTIVEE` |
| 0:44 | Kafka Streams : nombre et total des commandes par fenêtre de 5 s, poussés en SSE |
| 1:14 | Axon Server : recherche des événements de l'agrégat |
| 1:20 | Eureka : services enregistrés |

---

## Sommaire

1. [État d'avancement](#1-état-davancement)
2. [Architecture technique](#2-architecture-technique)
3. [Conception : diagrammes de classes](#3-conception--diagrammes-de-classes)
4. [Event Sourcing et CQRS avec Axon](#4-event-sourcing-et-cqrs-avec-axon)
5. [Micro-services fonctionnels](#5-micro-services-fonctionnels)
6. [Services techniques Spring Cloud](#6-services-techniques-spring-cloud)
7. [Real time Data Analytics avec Kafka Streams](#7-real-time-data-analytics-avec-kafka-streams)
8. [Front Angular](#8-front-angular)
9. [Sécurité OAuth2 / OIDC avec Keycloak](#9-sécurité-oauth2--oidc-avec-keycloak)
10. [Déploiement docker-compose](#10-déploiement-docker-compose)
11. [Lancer le projet](#11-lancer-le-projet)
12. [Référence de l'API](#12-référence-de-lapi)
13. [Problèmes rencontrés et solutions](#13-problèmes-rencontrés-et-solutions)
14. [Limites et perspectives](#14-limites-et-perspectives)
15. [Structure du dépôt](#15-structure-du-dépôt)

---

## 1. État d'avancement

| # | Question du sujet | Réalisation | État |
|---|---|---|---|
| 1 | Architecture technique | Diagramme d'architecture, 13 conteneurs, flux détaillés | ✅ |
| 2 | Diagramme de classes global | Modèle du domaine + structure CQRS / ES | ✅ |
| 3 | Axon Server ou Kafka | **Les deux** : Axon Server 2026.1 (standalone) et Kafka 3.9 KRaft | ✅ |
| 4 | Customer-Service | Agrégat event-sourcé, projection MySQL, rejeu de l'Event Store démontré | ✅ |
| 5 | Inventory-Service | Catégories, produits, 4 états, règles de stock automatiques | ✅ |
| 6 | Order-Service | Lignes avec remise, 6 statuts, requêtes et commandes inter-services | ✅ |
| 7 | Gateway, Eureka, Config | Gateway réactive `lb://`, Eureka, Config Server natif | ✅ |
| 8 | Kafka Streams | Nombre et total des commandes par fenêtre de 5 s, interactive queries, SSE | ✅ |
| 9 | Front Angular / React | Angular 22 : 5 vues, historique Event Store, graphiques temps réel | ✅ |
| 10 | Sécurité | Keycloak OAuth2 / OIDC, PKCE, JWT, rôles `ADMIN` / `USER` | ✅ |
| 11 | docker-compose | 13 services, redéploiement à froid validé (API prête en 154 s) | ✅ |

---

## 2. Architecture technique

![Architecture](docs/architecture.png)

Le navigateur ne parle qu'à deux composants : **Keycloak** pour se connecter, et la **gateway** pour tout le reste. Les trois services Axon partagent **Axon Server**, à la fois Event Store et bus de messages distribué (Command, Query, Event). Chacun garde en revanche **sa propre base de lecture** MySQL. Kafka transporte le flux des commandes vers l'analytique temps réel.

| Composant | Technologie | Port | Rôle |
|---|---|---|---|
| front-end | Angular 22, keycloak-js, nginx | 4200 | UI, login PKCE, appels `/api`, flux SSE |
| gateway-service | Spring Cloud Gateway WebFlux | 8080 | Point d'entrée unique, routes `lb://`, CORS |
| discovery-service | Eureka Server | 8761 | Annuaire des instances |
| config-service | Spring Cloud Config (natif) | 9999 | Configuration centralisée (`config-repo/`) |
| customer-service | Spring Boot + Axon 4.12.3 | 8081 | Clients (Command + Query) |
| inventory-service | Spring Boot + Axon 4.12.3 | 8082 | Catégories et produits (Command + Query) |
| order-service | Spring Boot + Axon + spring-kafka | 8083 | Commandes (Command + Query) + pont vers Kafka |
| analytics-service | Spring Cloud Stream Kafka Streams | 8084 | Fenêtres de 5 s, interactive queries, SSE |
| axonserver | Axon Server 2026.1.8 | 8024 / 8124 | Event Store, Command / Query / Event Bus |
| kafka (+ kafka-init) | Apache Kafka 3.9.1 KRaft | 9092 | Topics `orders`, `orders-analytics` |
| mysql | MySQL 8 | 3307 | `customer_db`, `inventory_db`, `order_db` |
| keycloak | Keycloak 26.8.1 | 8180 | Realm `ecom-realm` |

### 2.1 Flux d'écriture : création puis activation d'une commande

```mermaid
sequenceDiagram
    autonumber
    participant UI as Front Angular
    participant GW as Gateway
    participant OC as order-service<br/>(Command)
    participant AX as Axon Server
    participant CQ as customer-service<br/>(Query)
    participant IQ as inventory-service<br/>(Query + Command)
    participant OA as OrderAggregate

    UI->>GW: POST /api/orders/commands (Bearer JWT)
    GW->>OC: lb://ORDER-SERVICE
    OC->>AX: GetCustomerByIdQuery
    AX->>CQ: @QueryHandler
    CQ-->>OC: CustomerDTO (adresse par défaut)
    OC->>AX: GetProductByIdQuery (par ligne)
    AX->>IQ: @QueryHandler
    IQ-->>OC: ProductDTO (prix, état, stock)
    OC->>AX: CreateOrderCommand
    AX->>OA: @CommandHandler (invariants)
    OA-->>AX: apply(OrderCreatedEvent) → Event Store
    Note over UI,OA: Activation (rôle ADMIN)
    UI->>OC: PUT /api/orders/commands/{id}/status ACTIVEE
    OC->>AX: DecreaseProductStockCommand (par ligne)
    AX->>IQ: ProductAggregate vérifie le stock
    OC->>AX: ChangeOrderStatusCommand → OrderStatusChangedEvent
```

Aucun appel REST direct entre services : Order-Service passe **uniquement par les bus d'Axon Server**.

### 2.2 Flux de lecture et flux analytique

```mermaid
flowchart LR
    ES[(Event Store<br/>Axon Server)] -->|tracking processor| P1["OrderProjection<br/>@EventHandler"]
    P1 --> DB[(MySQL order_db)]
    Q["GET /api/orders/queries"] -->|QueryGateway| QH["@QueryHandler"] --> DB
    ES -->|processing group<br/>kafka-publisher| KP["OrderKafkaPublisher<br/>@DisallowReplay"]
    KP -->|topic orders| K[(Kafka)]
    K --> KS[Kafka Streams<br/>fenêtres 5 s]
    KS --> ST[(orders-stats-store)]
    KS -->|topic orders-analytics| K
    ST -->|interactive query| SSE["SSE /api/analytics/stream"]
```

Les lectures sont **éventuellement cohérentes** : quelques millisecondes séparent l'écriture dans l'Event Store de la mise à jour de la projection. Le front en tient compte et relit les données 700 ms après une commande.

---

## 3. Conception : diagrammes de classes

### 3.1 Modèle du domaine

<p align="center"><img src="docs/classes-domain.png" width="560" alt="Diagramme de classes du domaine"></p>

Les liens entre services (commande → client, ligne → produit) sont des **identifiants**, pas des associations JPA. Le prix unitaire et le nom du produit sont **copiés dans la ligne** : une commande garde le prix du jour, même si le catalogue change ensuite.

### 3.2 Structure CQRS / Event Sourcing

<p align="center"><img src="docs/classes-cqrs.png" width="620" alt="Messages et composants Axon"></p>

Commandes, événements et requêtes sont des `record` Java du module partagé **`common-api`**. Ce module est le seul contrat entre les services.

| Service | Commandes | Événements | Requêtes |
|---|---|---|---|
| Customer | `CreateCustomer`, `UpdateCustomer` | `CustomerCreated`, `CustomerUpdated` | `GetAllCustomers`, `GetCustomerById` |
| Inventory | `CreateCategory`, `CreateProduct`, `UpdateProductStock`, `ChangeProductState`, `DecreaseProductStock` | `CategoryCreated`, `ProductCreated`, `ProductStockUpdated`, `ProductStockDecreased`, `ProductStateChanged` | `GetAllCategories`, `GetAllProducts`, `GetProductById` |
| Order | `CreateOrder`, `ChangeOrderStatus` | `OrderCreated`, `OrderStatusChanged` | `GetAllOrders`, `GetOrderById`, `GetOrdersByCustomer` |

---

## 4. Event Sourcing et CQRS avec Axon

### 4.1 Découpage Command / Query dans chaque service

```
customer-service/src/main/java/ma/enset/sdia/customer/
├── command/
│   ├── aggregate/CustomerAggregate.java      @Aggregate, @CommandHandler, @EventSourcingHandler
│   └── web/CustomerCommandController.java    CommandGateway
│       web/EventStoreController.java         historique d'un agrégat (EventStore.readEvents)
├── query/
│   ├── entity/Customer.java                  modèle de lecture JPA (MySQL customer_db)
│   ├── handler/CustomerProjection.java       @EventHandler, @ResetHandler, @QueryHandler
│   └── web/CustomerQueryController.java      QueryGateway
├── security/SecurityConfig.java              resource server OAuth2
└── config/DataSeeder.java                    données initiales à identifiants fixes
```

### 4.2 L'agrégat : règles métier et événements

```java
@CommandHandler
public CustomerAggregate(CreateCustomerCommand cmd) {
    validate(cmd.name(), cmd.email());
    apply(new CustomerCreatedEvent(cmd.id(), cmd.name().trim(), cmd.address(), cmd.email().trim(), cmd.phone()));
}

@CommandHandler
public void handle(UpdateCustomerCommand cmd) {
    validate(cmd.name(), cmd.email());
    if (cmd.name().equals(name) && cmd.email().equals(email) && eq(cmd.address(), address) && eq(cmd.phone(), phone)) {
        throw new IllegalStateException("Aucune modification pour le client " + id);
    }
    apply(new CustomerUpdatedEvent(id, cmd.name().trim(), cmd.address(), cmd.email().trim(), cmd.phone()));
}
```

L'état de l'agrégat n'est jamais stocké : il est reconstruit à partir de ses événements (`@EventSourcingHandler`) à chaque commande. Les événements sont sérialisés en **JSON (Jackson)** plutôt qu'en XStream, car XStream gère mal les `record` sous Java 21. Ils restent ainsi lisibles dans la console d'Axon Server.

### 4.3 Historique d'un agrégat

Chaque service expose `GET /api/{customers|products|orders}/commands/{id}/events`, qui relit l'Event Store :

```text
> GET /api/orders/commands/O-a931c80a/events
0 OrderCreatedEvent        2026-11-30T18:00:33.381Z         -> CREEE
1 OrderStatusChangedEvent  2026-11-30T18:01:00.608Z  CREEE          -> ACTIVEE
2 OrderStatusChangedEvent  2026-11-30T18:01:04.648Z  ACTIVEE        -> EN_PREPARATION
3 OrderStatusChangedEvent  2026-11-30T18:01:04.949Z  EN_PREPARATION -> EXPEDIEE
4 OrderStatusChangedEvent  2026-11-30T18:01:05.395Z  EXPEDIEE       -> LIVREE
```

| Dans le front | Dans Axon Server |
|---|---|
| ![Event Store dans le front](docs/screenshots/07-event-store-ui.jpg) | ![Recherche Axon Server](docs/screenshots/09-axon-event-search.jpg) |

### 4.4 Preuve : la base de lecture est reconstructible

J'ai vidé la table `customer` et supprimé le token du tracking processor `customers`, puis redémarré le service. Le processor rejoue tout l'Event Store, et la projection revient à l'identique, y compris le mail modifié du dernier client :

```text
-- avant : 5 clients, puis DELETE FROM customer; DELETE FROM token_entry WHERE processor_name='customers';
clients_apres_delete = 0
-- après redémarrage
TrackingEventProcessor : Fetched token: ReplayToken{currentToken=null, ...}
CustomerProjection     : Projection <- CustomerCreatedEvent C-001 … C-004, C-ca5056bc
CustomerProjection     : Projection <- CustomerUpdatedEvent C-ca5056bc
C-ca5056bc  Hamza Ouazzani  hamza.ouazzani@ecom.ma        ← état après la mise à jour
```

---

## 5. Micro-services fonctionnels

### 5.1 Customer-Service

| | |
|---|---|
| Données | id, nom, adresse, mail, téléphone |
| Règles de l'agrégat | nom obligatoire, mail valide (domaine complet), mise à jour sans changement refusée |
| Données initiales | 4 clients à identifiants fixes (`C-001`…`C-004`) ; le seeding est idempotent, car Axon Server refuse de recréer un agrégat existant |

![Clients](docs/screenshots/03-clients.jpg)

### 5.2 Inventory-Service

Un produit appartient à une catégorie et possède l'un des quatre états du sujet : `DISPONIBLE`, `RUPTURE`, `PRODUCTION`, `ABANDON`.

| Règle de `ProductAggregate` | Comportement |
|---|---|
| Création | prix > 0, quantité ≥ 0, état déduit du stock s'il n'est pas précisé |
| Stock à 0 | un produit `DISPONIBLE` passe automatiquement en `RUPTURE` (événement supplémentaire) |
| Réapprovisionnement | un produit en `RUPTURE` dont le stock redevient positif repasse `DISPONIBLE` |
| `ABANDON` | stock non modifiable |
| Décrément (activation d'une commande) | refusé si le produit n'est pas `DISPONIBLE` ou si le stock est insuffisant |

```text
PUT /api/products/commands/P-006/stock {"quantity":0}
0 ProductCreatedEvent       {"quantity": 18, "state": "DISPONIBLE", ...}
1 ProductStockUpdatedEvent  {"oldQuantity": 18, "newQuantity": 0}
2 ProductStateChangedEvent  {"oldState": "DISPONIBLE", "newState": "RUPTURE"}
```

![Catalogue](docs/screenshots/04-catalogue.jpg)

### 5.3 Order-Service

Une commande concerne un client et contient des lignes (produit, quantité, prix unitaire, remise en %). Le total est calculé une seule fois, dans l'événement :

```
montant(ligne) = prixUnitaire × quantité × (1 − remise / 100)      total = Σ montant(ligne)
```

Exemple réel : `1 × 21 990 × 0,9 + 2 × 1 190 = 22 171 MAD`.

Les six statuts forment une machine à états codée dans `OrderStatus` et appliquée par l'agrégat :

```mermaid
stateDiagram-v2
    [*] --> CREEE
    CREEE --> ACTIVEE : décrément du stock
    CREEE --> ABANDONNEE
    ACTIVEE --> EN_PREPARATION
    ACTIVEE --> ABANDONNEE
    EN_PREPARATION --> EXPEDIEE
    EXPEDIEE --> LIVREE
    ABANDONNEE --> [*]
    LIVREE --> [*]
```

```java
// OrderCommandController.create : lectures inter-services par le Query Bus d'Axon, jamais en REST
CustomerDTO customer = queryGateway.query(new GetCustomerByIdQuery(r.customerId()),
        ResponseTypes.instanceOf(CustomerDTO.class)).join();
for (LineRequest l : r.lines()) {
    ProductDTO p = queryGateway.query(new GetProductByIdQuery(l.productId()), ResponseTypes.instanceOf(ProductDTO.class)).join();
    if (p.state() != ProductState.DISPONIBLE) throw new IllegalStateException("Produit " + p.name() + " non disponible (" + p.state() + ")");
    if (p.quantity() < l.quantity())          throw new IllegalStateException("Stock insuffisant pour " + p.name());
    lines.add(new OrderLine(..., p.id(), p.name(), l.quantity(), p.price(), l.discount()));
}
commandGateway.sendAndWait(new CreateOrderCommand(id, customer.id(), r.deliveryDate(), address, lines));
```

| Erreur métier testée | Réponse |
|---|---|
| Transition `ACTIVEE → LIVREE` | `400 Transition interdite : ACTIVEE -> LIVREE` |
| Produit en `PRODUCTION` | `400 Produit Galaxy Watch 8 non disponible (PRODUCTION)` |
| Mail sans domaine complet | `400 Adresse mail invalide : test@ecom` |

| Formulaire multi-lignes | Liste et transitions autorisées |
|---|---|
| ![Formulaire](docs/screenshots/05-order-form.jpg) | ![Commandes](docs/screenshots/06-orders.jpg) |

---

## 6. Services techniques Spring Cloud

- **Eureka** : tous les services s'enregistrent avec leur IP de conteneur. Le mode self-preservation est désactivé en développement.
- **Config Server** (backend `native`) : lit `config-repo/`. `application.yml` contient ce qui est commun (Eureka, Axon, JPA, JWKS Keycloak), et un fichier par service ajoute sa base ou Kafka. Les valeurs `${VAR:défaut}` sont résolues côté client : la même configuration sert en local et dans Docker. Les clients démarrent en `fail-fast` avec retry.
- **Gateway** réactive, avec des routes déclarées en Java. Cela évite de dépendre du préfixe de propriétés modifié dans Spring Cloud 2025.0. Le header `Authorization` est relayé tel quel : chaque service valide lui-même le jeton.

```java
return builder.routes()
        .route("customer-service", r -> r.path("/api/customers/**").uri("lb://CUSTOMER-SERVICE"))
        .route("inventory-service", r -> r.path("/api/products/**", "/api/categories/**").uri("lb://INVENTORY-SERVICE"))
        .route("order-service", r -> r.path("/api/orders/**").uri("lb://ORDER-SERVICE"))
        .route("analytics-service", r -> r.path("/api/analytics/**").uri("lb://ANALYTICS-SERVICE"))
        .build();
```

| Eureka | Axon Server : répartition des requêtes |
|---|---|
| ![Eureka](docs/screenshots/12-eureka.jpg) | ![Axon queries](docs/screenshots/11-axon-queries.jpg) |

---

## 7. Real time Data Analytics avec Kafka Streams

`OrderKafkaPublisher` republie chaque `OrderCreatedEvent` dans le topic `orders`. Il tourne dans son propre processing group, marqué **`@DisallowReplay`** : rejouer la projection des commandes ne republie donc pas tout l'historique dans Kafka. `analytics-service` agrège ce flux :

```java
return orders -> orders
        .filter((k, o) -> o != null && o.total() != null)
        .selectKey((k, o) -> KEY)                                     // toutes les commandes sous une même clé
        .groupByKey(Grouped.with(Serdes.String(), orderSerde))
        .windowedBy(TimeWindows.ofSizeWithNoGrace(Duration.ofSeconds(windowSeconds)))   // fenêtres tumbling de 5 s
        .aggregate(OrderStats::new, (key, order, stats) -> stats.add(order),             // count + total
                Materialized.<String, OrderStats, WindowStore<Bytes, byte[]>>as(STORE)
                        .withKeySerde(Serdes.String()).withValueSerde(statsSerde))
        .toStream()
        .map((wk, s) -> KeyValue.pair(wk.key() + "@" + wk.window().start(),
                new OrderStats(s.getCount(), s.getTotal(), wk.window().start(), wk.window().end())));
```

Le résultat sort par deux chemins :
- le **topic `orders-analytics`**, mis à jour à chaque commit (1 s) ;
- le **state store** `orders-stats-store`, lu par interactive query : `/api/analytics/windows` en JSON, et `/api/analytics/stream` en **SSE** chaque seconde.

Mesures réelles pendant une simulation de 60 commandes :

```text
t=18:04:21  courante [18:04:20-18:04:25] count=4  total=53752.50  | dernière close [18:04:15-18:04:20] count=13 total=231593.50
t=18:04:23  courante [18:04:20-18:04:25] count=11 total=229886.00 | dernière close [18:04:15-18:04:20] count=13 total=231593.50
t=18:04:26  courante [18:04:25-18:04:30] count=5  total=105393.00 | dernière close [18:04:20-18:04:25] count=14 total=314798.00
```

![Analytics temps réel](docs/screenshots/08-analytics-live.jpg)

---

## 8. Front Angular

Angular 22 en composants standalone, avec les signals, le nouveau control flow `@if` / `@for` et keycloak-js (PKCE). Keycloak est initialisé **avant** le bootstrap : sans session valide, l'utilisateur est redirigé vers le realm.

| Vue | Contenu | Patterns visibles |
|---|---|---|
| Tableau de bord | Indicateurs (clients, produits, commandes, CA) + fenêtre Kafka courante | Query + SSE |
| Clients | Liste, création, historique d'un client | Query, Command, Event Store |
| Catalogue | Produits, catégories, stock et état (ADMIN) | Command, règles d'agrégat |
| Commandes | Formulaire multi-lignes avec remises, statuts, historique | Commandes inter-services, machine à états |
| Analytics temps réel | Nombre et total par fenêtre de 5 s sur 2 minutes | Kafka Streams + SSE |

En Docker, nginx sert le front et relaie `/api/` vers la gateway : front et API ont la même origine. Le SSE exige `proxy_buffering off`.

![Tableau de bord](docs/screenshots/02-dashboard.jpg)

---

## 9. Sécurité OAuth2 / OIDC avec Keycloak

| Élément | Valeur |
|---|---|
| Realm | `ecom-realm`, importé au démarrage depuis `keycloak/ecom-realm-realm.json` |
| Client | `ecom-front` : public, standard flow + PKCE S256 |
| Rôles | `ADMIN` (clients, catalogue, statuts) et `USER` (consulter, commander) |
| Utilisateurs | `admin1 / 1234` (ADMIN + USER), `user1 / 1234` (USER) |

Chaque service métier est un **resource server** OAuth2. Il vérifie la signature du JWT avec le JWKS du realm, puis `KeycloakJwtConverter` (dans `common-api`) traduit `realm_access.roles` en `ROLE_ADMIN` / `ROLE_USER`. Les droits sont posés méthode par méthode avec `@PreAuthorize`.

```text
GET  /api/customers/queries          sans jeton           -> 401  WWW-Authenticate: Bearer
POST /api/customers/commands         user1 (USER)         -> 403
PUT  /api/products/commands/P-002/stock  user1 (USER)     -> 403
POST /api/orders/commands            user1 (USER)         -> 200
```

| Login OIDC | `user1` : catalogue en lecture seule | Rôles du realm |
|---|---|---|
| ![Login](docs/screenshots/01-keycloak-login.jpg) | ![USER](docs/screenshots/13-user-role-readonly.jpg) | ![Rôles](docs/screenshots/14-keycloak-roles.jpg) |

> Dans Docker, les services lisent les clés sur `http://keycloak:8080` alors que le navigateur obtient ses jetons sur `http://localhost:8180`. La signature et l'expiration sont vérifiées, mais pas l'émetteur (`iss`). En production, on fixerait un hostname Keycloak unique. Le flux SSE de l'analytique est public : `EventSource` ne peut pas envoyer de header `Authorization`, et il ne contient que des agrégats anonymes.

---

## 10. Déploiement docker-compose

`docker-compose.yml` décrit **13 services** : 5 d'infrastructure (dont `kafka-init`), 3 techniques, 4 métier et le front. L'ordre de démarrage est piloté par des `depends_on` + healthchecks, sans aucun `sleep` :

```mermaid
flowchart LR
    K[(kafka)] --> KI[kafka-init : création des topics]
    D[discovery] --> C[config]
    C --> G[gateway]
    C --> CS[customer]
    C --> IS[inventory]
    C --> OS[order]
    C --> AS[analytics]
    M[(mysql)] --> CS
    M --> IS
    M --> OS
    A[(axonserver)] --> CS
    A --> IS
    A --> OS
    KI --> OS
    KI --> AS
    KC[(keycloak)] -.-> CS
    G --> F[front nginx]
```

Validation à froid : tous les volumes ont été supprimés (Event Store et bases), puis `docker compose up -d --build` a été lancé. **L'API répond en 154 s**, et le test de fumée (15 commandes) produit bien des fenêtres Kafka Streams non vides. La stack consomme environ **5 Go** de RAM : Axon Server ~0,9 Go, Keycloak ~0,7 Go, et environ 0,3 à 0,4 Go par service Spring (tas limité à 384 Mo).

---

## 11. Lancer le projet

Prérequis : JDK 21, Maven 3.9, Node 22+, Docker (8 Go alloués conseillés).

```bash
# 1. build
mvn -DskipTests package                          # 8 modules Maven
(cd front-end && npm install && npm run build)   # front Angular

# 2. déploiement
docker compose up -d --build                     # ~2 min 30 avant que l'API réponde

# 3. utilisation
open http://localhost:4200                       # admin1 / 1234 (ADMIN) ou user1 / 1234 (USER)
```

| Console | URL |
|---|---|
| Application | http://localhost:4200 |
| Axon Server | http://localhost:8024 |
| Eureka | http://localhost:8761 |
| Keycloak | http://localhost:8180 (admin / admin) |

Tester l'API en ligne de commande :

```bash
TOKEN=$(curl -s -X POST http://localhost:8180/realms/ecom-realm/protocol/openid-connect/token \
  -d grant_type=password -d client_id=ecom-front -d username=admin1 -d password=1234 | jq -r .access_token)

curl -H "Authorization: Bearer $TOKEN" localhost:8080/api/products/queries
curl -X POST localhost:8080/api/orders/commands -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"customerId":"C-002","deliveryDate":"2026-12-24","lines":[{"productId":"P-001","quantity":1,"discount":10}]}'
curl -N localhost:8080/api/analytics/stream      # flux SSE des fenêtres de 5 s
```

Arrêt : `docker compose stop` (données conservées) ou `docker compose down -v` (tout supprimer, Event Store compris).

---

## 12. Référence de l'API

Toutes les routes passent par la gateway (`:8080`). Le JWT est obligatoire, sauf pour l'analytique.

| Méthode | Chemin | Rôle | Message Axon |
|---|---|---|---|
| POST | `/api/customers/commands` | ADMIN | `CreateCustomerCommand` |
| PUT | `/api/customers/commands/{id}` | ADMIN | `UpdateCustomerCommand` |
| GET | `/api/customers/queries[/{id}]` | authentifié | `GetAllCustomersQuery` / `GetCustomerByIdQuery` |
| POST | `/api/categories/commands` | ADMIN | `CreateCategoryCommand` |
| POST | `/api/products/commands` | ADMIN | `CreateProductCommand` |
| PUT | `/api/products/commands/{id}/stock` | ADMIN | `UpdateProductStockCommand` |
| PUT | `/api/products/commands/{id}/state` | ADMIN | `ChangeProductStateCommand` |
| GET | `/api/categories/queries`, `/api/products/queries[/{id}]` | authentifié | `GetAll…Query` / `GetProductByIdQuery` |
| POST | `/api/orders/commands` | USER, ADMIN | `CreateOrderCommand` |
| PUT | `/api/orders/commands/{id}/status` | ADMIN | `DecreaseProductStockCommand` (×lignes) + `ChangeOrderStatusCommand` |
| GET | `/api/orders/queries[/{id}][?customerId=]` | authentifié | `GetAllOrdersQuery` / `GetOrderByIdQuery` / `GetOrdersByCustomerQuery` |
| GET | `/api/{customers,products,orders}/commands/{id}/events` | authentifié | lecture de l'Event Store |
| GET | `/api/analytics/windows`, `/api/analytics/stream` | public | interactive query Kafka Streams |

---

## 13. Problèmes rencontrés et solutions

Quatre problèmes réels sont apparus pendant l'exécution. Chacun est détaillé avec sa trace dans le rapport PDF.

| # | Symptôme | Cause | Solution |
|---|---|---|---|
| 1 | Tous les clients Config échouent au démarrage (`Max interval should be > than initial interval`) | `initial-interval: 2000` égal au `max-interval` par défaut de Spring Retry | `max-interval: 5000` |
| 2 | Première commande Axon bloquée, `NoClassDefFoundError: ConfirmationWithConsistencyMarker` | Axon 4.13.2 appelle une classe absente du connecteur `axonserver-connector-java` 2025.2.1 imposé par son propre BOM (absente aussi de la 2025.2.2) | Retour à **Axon 4.12.3** (connecteur 2024.2.5) |
| 3 | Listes en `400 … ArrayList is not convertible to a List of … CustomerDTO` | Avec Jackson, une `List<DTO>` traverse Axon Server sans son type générique ; même un `DTO[]` est reconverti en `List` côté handler | **Records enveloppes** `CustomerList(List<CustomerDTO> items)`, interrogés avec `instanceOf` |
| 4 | Kafka Streams en `ERROR`, fenêtres toujours à 0 | `orders` auto-créé avec 1 partition (analytics démarré avant order), puis passé à 3 : le topic interne de repartition est incohérent | Service **`kafka-init`** qui crée les topics avant les producteurs + `kafka-streams-application-reset` |

Effet de bord instructif du problème n°2 : l'événement avait été écrit avant le crash. Au redémarrage, l'Event Store a refusé de recréer `C-001` (`Invalid sequence number 0 for aggregate C-001, expected 1`), ce qui est exactement la garantie attendue d'un Event Store.

---

## 14. Limites et perspectives

- **Activation non transactionnelle** : les décréments de stock sont envoyés un par un. Si la 2e ligne échoue, la 1re est déjà décrémentée. Une **Saga** Axon avec des commandes de compensation serait la bonne réponse.
- **Tests automatisés** : la validation est passée par des scénarios réels sur la stack. Il manque des tests d'agrégats avec `AggregateTestFixture` (given / when / expect).
- **Infrastructure** : Axon Server tourne sans licence (essai de 12 h) et en un seul nœud. Kafka n'a qu'un broker (réplication 1).
- **Sécurité** : l'émetteur du JWT n'est pas vérifié dans Docker et le SSE est public (voir §9).
- **Snapshots** : inutiles à ce volume, mais à configurer (`SnapshotTriggerDefinition`) pour des agrégats à longue vie.

---

## 15. Structure du dépôt

```
examen-blanc-sd/
├── pom.xml                     parent Maven (Spring Boot 3.5.16, Spring Cloud 2025.0.3, Axon BOM 4.12.3)
├── common-api/                 commandes, événements, requêtes, DTO (records) + KeycloakJwtConverter
├── config-service/             Spring Cloud Config (backend natif)
├── config-repo/                application.yml + un fichier par service
├── discovery-service/          Eureka
├── gateway-service/            Spring Cloud Gateway WebFlux
├── customer-service/           command/ + query/  (MySQL customer_db)
├── inventory-service/          command/ + query/  (MySQL inventory_db)
├── order-service/              command/ + query/ + kafka/  (MySQL order_db)
├── analytics-service/          Kafka Streams, interactive queries, SSE
├── front-end/                  Angular 22 + keycloak-js, servi par nginx
├── keycloak/                   realm ecom-realm (import automatique)
├── docker-compose.yml          13 services
├── docs/                       diagrammes, captures, démo vidéo
└── Rapport_ExamenBlanc_SD_TOUBANI.pdf / .docx
```

---

<sub>Badr Eddine Toubani · Master SDIA · ENSET Mohammedia · 2026-2027</sub>
