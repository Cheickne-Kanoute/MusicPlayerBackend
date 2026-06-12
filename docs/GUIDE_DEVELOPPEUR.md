 # 📖 Guide Développeur — Backend MusicApp

> **Stack :** Java 21 · Spring Boot 4.0.6 · MySQL · JPA/Hibernate · Lombok · MapStruct · Swagger (SpringDoc)  
> **Port :** `http://localhost:8080`  
> **Swagger UI :** `http://localhost:8080/swagger-ui.html`

---

## 🗂️ Structure du projet

```
musicapp/
├── src/main/java/com/examen/musicapp/
│   ├── MusicappApplication.java      ← Point d'entrée Spring Boot
│   ├── config/
│   │   └── AppConfig.java            ← CORS + configuration Swagger
│   ├── entity/                       ← Modèles JPA (tables MySQL)
│   │   ├── Artiste.java
│   │   ├── Album.java
│   │   ├── Chanson.java
│   │   ├── Genre.java
│   │   └── Playlist.java
│   ├── dto/                          ← Objets de transfert de données
│   │   ├── *Request.java             ← Ce que le client envoie
│   │   └── *Response.java            ← Ce que l'API renvoie
│   ├── mapper/                       ← Conversion Entity ↔ DTO (MapStruct)
│   ├── repository/                   ← Accès à la base de données (JPA)
│   ├── service/                      ← Interfaces des services métier
│   │   └── impl/                     ← Implémentations des services
│   ├── controller/                   ← Endpoints REST HTTP
│   └── exception/
│       └── ResourceNotFoundException.java
├── src/main/resources/
│   └── application.properties        ← Configuration (BDD, serveur, upload)
├── uploads/
│   └── mp3/                          ← Fichiers MP3 uploadés
└── pom.xml                           ← Dépendances Maven
```

---

## 🏗️ Architecture en couches

Le backend suit une architecture en **4 couches** bien séparées :

```
HTTP Request
     │
     ▼
┌─────────────┐
│  Controller │  ← Reçoit les requêtes HTTP, retourne du JSON
└──────┬──────┘
       │ appelle
       ▼
┌─────────────┐
│   Service   │  ← Logique métier, règles de l'application
└──────┬──────┘
       │ appelle
       ▼
┌─────────────┐
│ Repository  │  ← Requêtes SQL via JPA (pas de SQL manuel)
└──────┬──────┘
       │ lit/écrit
       ▼
┌─────────────┐
│   MySQL DB  │  ← Base de données (XAMPP)
└─────────────┘
```

Les **DTOs** et **Mappers** servent de "sas" entre les couches pour ne jamais exposer les entités directement dans l'API.

---

## 🗄️ Modèle de données

### Relations entre entités

```
Genre (1) ──────────────── (N) Album
Artiste (1) ────────────── (N) Album
Album (1) ──────────────── (N) Chanson
Artiste (1) ────────────── (N) Chanson
Playlist (N) ─────────── (N) Chanson    ← table pivot playlist_chansons
```

### Tables MySQL générées automatiquement

| Table              | Colonnes principales                                          |
|--------------------|---------------------------------------------------------------|
| `artistes`         | id, nom, nationalite, biographie                              |
| `genres`           | id, nom, description                                          |
| `albums`           | id, titre, annee, artiste_id (FK), genre_id (FK)             |
| `chansons`         | id, titre, duree, numeroOrdre, artiste_id (FK), album_id (FK), fichierMp3, nombreEcoutes |
| `playlists`        | id, nom, description, dateCreation                            |
| `playlist_chansons`| playlist_id (FK), chanson_id (FK) ← table de jointure ManyToMany |

---

## 📦 Entités JPA

### `Artiste.java`
```java
// Un artiste possède plusieurs albums (cascade = si supprimé, ses albums aussi)
@OneToMany(mappedBy = "artiste", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
private List<Album> albums;
```
- `@Entity` → Spring crée/gère la table `artistes`
- `@Getter / @Setter` → Lombok génère les accesseurs automatiquement
- `@Builder` → permet la syntaxe `Artiste.builder().nom("Drake").build()`

### `Album.java`
```java
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "artiste_id", nullable = false)  // colonne FK dans la table albums
private Artiste artiste;

@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "genre_id")
private Genre genre;

@OneToMany(mappedBy = "album", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
private List<Chanson> chansons;
```

### `Chanson.java`
```java
private String fichierMp3;     // Nom du fichier sur le disque (ex: chanson_3.mp3)
private int nombreEcoutes = 0; // Incrémenté à chaque streaming
```

### `Playlist.java`
```java
// Relation ManyToMany → table intermédiaire playlist_chansons
@ManyToMany
@JoinTable(
    name = "playlist_chansons",
    joinColumns = @JoinColumn(name = "playlist_id"),
    inverseJoinColumns = @JoinColumn(name = "chanson_id")
)
private List<Chanson> chansons = new ArrayList<>();

@PrePersist  // Exécuté automatiquement avant l'insertion en base
public void prePersist() {
    if (dateCreation == null) dateCreation = LocalDateTime.now();
}
```

---

## 🔄 DTOs (Data Transfer Objects)

Les DTOs évitent d'exposer les entités JPA directement dans l'API REST. Il y a deux types :

| Suffixe      | Usage                                         | Exemple                          |
|-------------|-----------------------------------------------|----------------------------------|
| `*Request`  | Corps de la requête (client → serveur)        | `ChansonRequest` : titreId, albumId |
| `*Response` | Corps de la réponse (serveur → client)        | `ChansonResponse` : nomArtiste, titreAlbum |

**Exemple — `ChansonResponse`** expose des infos dénormalisées lisibles par le frontend :
```json
{
  "id": 1,
  "titre": "God's Plan",
  "artisteId": 5,
  "nomArtiste": "Drake",
  "albumId": 2,
  "titreAlbum": "Scorpion",
  "hasMp3": true,
  "nombreEcoutes": 1423
}
```

---

## 🗺️ Mappers (MapStruct)

MapStruct génère automatiquement du code Java pour convertir `Entity ↔ DTO` **sans écrire de code manuel**.

```java
@Mapper(componentModel = "spring")   // Spring injecte le mapper comme un Bean
public interface ChansonMapper {

    // Entity → DTO : on ajoute des champs calculés
    @Mapping(target = "nomArtiste", expression = "java(chanson.getArtiste().getNom())")
    @Mapping(target = "hasMp3",     expression = "java(chanson.getFichierMp3() != null)")
    ChansonResponse toResponse(Chanson chanson);

    // DTO → Entity : on ignore les champs gérés par le service
    @Mapping(target = "artiste", ignore = true)
    Chanson toEntity(ChansonRequest request);

    List<ChansonResponse> toResponseList(List<Chanson> chansons);
}
```

> MapStruct génère le code réel dans `target/generated-sources/` au moment de la compilation.

---

## 🗃️ Repositories (Spring Data JPA)

Les repositories **héritent de `JpaRepository`** et obtiennent gratuitement les opérations CRUD (`findAll`, `findById`, `save`, `deleteById`...).

### Méthodes dérivées (query by naming convention)
```java
// Spring génère le SQL automatiquement à partir du nom de la méthode :
List<Chanson> findByAlbumId(Long albumId);
// → SELECT * FROM chansons WHERE album_id = ?

List<Chanson> findTop10ByOrderByNombreEcoutesDesc();
// → SELECT * FROM chansons ORDER BY nombre_ecoutes DESC LIMIT 10

List<Chanson> findByTitreContainingIgnoreCase(String titre);
// → SELECT * FROM chansons WHERE LOWER(titre) LIKE LOWER('%...%')
```

### Requêtes JPQL personnalisées
```java
@Modifying
@Query("UPDATE Chanson c SET c.nombreEcoutes = c.nombreEcoutes + 1 WHERE c.id = :id")
void incrementerEcoutes(@Param("id") Long id);
```

---

## ⚙️ Services

Chaque domaine a **une interface** (`service/`) et **une implémentation** (`service/impl/`).

### `ChansonServiceImpl` — cas complexe
```java
// Upload d'un MP3 → sauvegarde le fichier ET met à jour la BDD
public ChansonResponse uploadMp3(Long id, MultipartFile file) {
    Chanson chanson = chansonRepository.findById(id)
        .orElseThrow(() -> new ResourceNotFoundException("Chanson", id));
    String fileName = fileStorageService.storeFile(file, id); // 1. Sauvegarde sur disque
    chanson.setFichierMp3(fileName);                          // 2. Met à jour en BDD
    return mapper.toResponse(chansonRepository.save(chanson));
}

// Streaming → incrémente le compteur d'écoutes ET renvoie le fichier
public Resource getAudioFile(Long id) {
    chansonRepository.incrementerEcoutes(id);   // Compteur +1 en BDD
    Path filePath = fileStorageService.loadFile(chanson.getFichierMp3());
    return new UrlResource(filePath.toUri());   // Renvoie le fichier comme ressource HTTP
}
```

### `FileStorageServiceImpl`
- Le dossier de stockage est configuré dans `application.properties` : `app.upload.dir=uploads/mp3`
- Les fichiers MP3 sont renommés automatiquement : `chanson_{id}.mp3`
- Validation : seuls les `.mp3` ou `audio/mpeg` sont acceptés

---

## 🌐 Endpoints REST

Base URL : `http://localhost:8080/api/v1`

### Artistes — `/api/v1/artistes`
| Méthode | URL                          | Description                    |
|---------|------------------------------|--------------------------------|
| `POST`  | `/artistes`                  | Créer un artiste               |
| `GET`   | `/artistes`                  | Liste tous les artistes        |
| `GET`   | `/artistes/{id}`             | Détails d'un artiste           |
| `PUT`   | `/artistes/{id}`             | Modifier un artiste            |
| `DELETE`| `/artistes/{id}`             | Supprimer un artiste           |
| `GET`   | `/artistes/recherche?nom=X`  | Rechercher par nom             |

### Albums — `/api/v1/albums`
| Méthode | URL                             | Description                |
|---------|----------------------------------|----------------------------|
| `POST`  | `/albums`                        | Créer un album             |
| `GET`   | `/albums`                        | Liste tous les albums      |
| `GET`   | `/albums/{id}`                   | Détails d'un album         |
| `PUT`   | `/albums/{id}`                   | Modifier un album          |
| `DELETE`| `/albums/{id}`                   | Supprimer un album         |
| `GET`   | `/albums/artiste/{artisteId}`    | Albums d'un artiste        |
| `GET`   | `/albums/genre?genre=rap`        | Albums par genre           |

### Chansons — `/api/v1/chansons`
| Méthode | URL                           | Description                        |
|---------|-------------------------------|------------------------------------|
| `POST`  | `/chansons`                   | Créer une chanson (sans MP3)       |
| `GET`   | `/chansons`                   | Liste toutes les chansons          |
| `GET`   | `/chansons/{id}`              | Détails d'une chanson              |
| `PUT`   | `/chansons/{id}`              | Modifier une chanson               |
| `DELETE`| `/chansons/{id}`              | Supprimer une chanson              |
| `GET`   | `/chansons/album/{albumId}`   | Chansons d'un album                |
| `GET`   | `/chansons/top10`             | Top 10 les plus écoutées           |
| `POST`  | `/chansons/{id}/upload`       | Uploader le fichier MP3            |
| `GET`   | `/chansons/{id}/stream`       | Streamer le MP3 (audio/mpeg)       |

### Playlists — `/api/v1/playlists`
| Méthode  | URL                                       | Description                  |
|----------|-------------------------------------------|------------------------------|
| `POST`   | `/playlists`                              | Créer une playlist           |
| `GET`    | `/playlists`                              | Liste toutes les playlists   |
| `GET`    | `/playlists/{id}`                         | Détails d'une playlist       |
| `PUT`    | `/playlists/{id}`                         | Modifier une playlist        |
| `DELETE` | `/playlists/{id}`                         | Supprimer une playlist       |
| `POST`   | `/playlists/{id}/chansons/{chansonId}`    | Ajouter une chanson          |
| `DELETE` | `/playlists/{id}/chansons/{chansonId}`    | Retirer une chanson          |
| `GET`    | `/playlists/recherche?nom=X`              | Rechercher par nom           |

### Genres — `/api/v1/genres`
| Méthode  | URL             | Description            |
|----------|-----------------|------------------------|
| `POST`   | `/genres`       | Créer un genre         |
| `GET`    | `/genres`       | Liste tous les genres  |
| `GET`    | `/genres/{id}`  | Détails d'un genre     |
| `PUT`    | `/genres/{id}`  | Modifier un genre      |
| `DELETE` | `/genres/{id}`  | Supprimer un genre     |

### Recherche globale — `/api/v1/recherche`
| Méthode | URL               | Description                               |
|---------|-------------------|-------------------------------------------|
| `GET`   | `/recherche?q=X`  | Recherche artistes + albums + chansons    |

---

## ⚡ Flux d'une requête HTTP typique

**Exemple : `GET /api/v1/chansons/3/stream`**

```
1. HTTP Request → ChansonController.streamMp3(id=3)
2. → ChansonService.getAudioFile(3)
3.   → ChansonRepository.findById(3)       ← SELECT * FROM chansons WHERE id=3
4.   → ChansonRepository.incrementerEcoutes(3) ← UPDATE chansons SET nombre_ecoutes+1
5.   → FileStorageService.loadFile("chanson_3.mp3")
6.   → new UrlResource(path)
7. ← ResponseEntity<Resource> (Content-Type: audio/mpeg)
```

---

## 🔧 Configuration (`application.properties`)

```properties
# Base de données MySQL (XAMPP)
spring.datasource.url=jdbc:mysql://localhost:3306/musicapp_db?createDatabaseIfNotExist=true
spring.datasource.username=root
spring.datasource.password=           # vide par défaut avec XAMPP

# JPA — Hibernate crée/met à jour les tables automatiquement
spring.jpa.hibernate.ddl-auto=update  # NE PAS utiliser "create" en prod (efface les données !)

# Serveur
server.port=8080
server.max-http-request-header-size=65536  # Augmenté pour éviter l'erreur "header too large"

# Upload de fichiers MP3
app.upload.dir=uploads/mp3
spring.servlet.multipart.max-file-size=20MB
spring.servlet.multipart.max-request-size=20MB
```

---

## 🌐 CORS (Cross-Origin Resource Sharing)

Configuré dans `AppConfig.java` pour autoriser le frontend React (sur `localhost:5173`) à appeler l'API :

```java
registry.addMapping("/api/**")
    .allowedOriginPatterns("*")         // Toutes origines autorisées (à restreindre en production)
    .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
    .exposedHeaders("Content-Range", "Accept-Ranges", "Content-Length", "Content-Type");
```

> **En production :** remplacer `allowedOriginPatterns("*")` par l'URL exacte du frontend.

---

## 📚 Gestion des erreurs

`ResourceNotFoundException` est lancée quand une ressource introuvable est demandée :
```java
throw new ResourceNotFoundException("Chanson", id);
// → Retourne HTTP 404 avec un message JSON
```

---

## 🧪 Tester l'API

### Option 1 — Swagger UI (recommandé)
Ouvrir dans le navigateur : **`http://localhost:8080/swagger-ui.html`**

Toutes les routes sont documentées et testables directement depuis l'interface.

### Option 2 — Exemple avec curl

```bash
# Créer un artiste
curl -X POST http://localhost:8080/api/v1/artistes \
  -H "Content-Type: application/json" \
  -d '{"nom":"Drake","nationalite":"Canadien"}'

# Uploader un MP3 pour la chanson ID=1
curl -X POST http://localhost:8080/api/v1/chansons/1/upload \
  -F "file=@godplan.mp3"

# Streamer la chanson ID=1
curl http://localhost:8080/api/v1/chansons/1/stream --output test.mp3
```

---

## 🚀 Lancer le backend

```bash
# Prérequis : XAMPP démarré (Apache + MySQL)
# Depuis la racine du projet :
./mvnw spring-boot:run

# Ou via Maven installé globalement :
mvn spring-boot:run
```

La base de données `musicapp_db` est créée automatiquement au premier démarrage grâce à `createDatabaseIfNotExist=true`.

---

## 📌 Dépendances clés (pom.xml)

| Dépendance                         | Rôle                                          |
|------------------------------------|-----------------------------------------------|
| `spring-boot-starter-webmvc`       | Contrôleurs REST, serveur Tomcat embarqué     |
| `spring-boot-starter-data-jpa`     | ORM Hibernate + Spring Data Repositories      |
| `mysql-connector-j`                | Driver JDBC MySQL                             |
| `lombok`                           | Génération automatique de getters/setters/constructeurs |
| `mapstruct`                        | Conversion automatique Entity ↔ DTO           |
| `springdoc-openapi-starter-webmvc-ui` | Interface Swagger UI                       |
| `spring-boot-devtools`             | Hot reload automatique en développement       |
| `h2` (test scope)                  | Base de données en mémoire pour les tests     |
