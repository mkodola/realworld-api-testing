# Testovací strategie – RealWorld Spring Boot Application

## 1. Popis aplikace

Aplikace **RealWorld** je full-stack blogová platforma inspirovaná Medium.com. Implementuje
[RealWorld API specifikaci](https://realworld-docs.netlify.app/docs/specs/backend-specs/introduction)
a poskytuje kompletní REST API backend pro správu článků, uživatelů, komentářů, oblíbených
článků a sledování uživatelů.

### Hlavní funkcionality:

| Funkce | Popis |
|---|---|
| Registrace a autentizace | Vytvoření účtu, přihlášení, JWT autorizace |
| Správa článků | CRUD operace s články, podpora tagů |
| Oblíbené články | Přidání/odebrání článku do oblíbených, počet oblíbení |
| Sledování uživatelů | Sledování/přestání sledovat, feed sledovaných autorů |
| Komentáře | Přidávání a odstraňování komentářů k článkům |
| Tagy | Výpis všech existujících tagů |

### Technologie:

- **Backend**: Spring Boot 2.6.3, Java 11
- **Persistence**: MyBatis + SQLite (dev.db / in-memory pro testy)
- **Bezpečnost**: Spring Security + JWT (jjwt)
- **Validace**: Bean Validation (JSR-303), vlastní ConstraintValidatory
- **Architektura**: CQRS (Command Query Responsibility Segregation), Repository pattern

---

## 2. Přehled částí aplikace

### 2.1 API vrstva (`io.spring.api`)

Obsahuje REST controllery pro všechny endpointy. Zpracovává HTTP požadavky, provádí
autorizaci a deleguje na aplikační vrstvu.

| Controller | Endpointy |
|---|---|
| `ArticlesApi` | `GET/POST /articles`, `GET /articles/feed` |
| `ArticleApi` | `GET/PUT/DELETE /articles/{slug}` |
| `ArticleFavoriteApi` | `POST/DELETE /articles/{slug}/favorite` |
| `CommentsApi` | `GET/POST/DELETE /articles/{slug}/comments` |
| `UsersApi` | `POST /users`, `POST /users/login` |
| `CurrentUserApi` | `GET/PUT /user` |
| `ProfileApi` | `GET /profiles/{username}`, follow/unfollow |
| `TagsApi` | `GET /tags` |

### 2.2 Aplikační vrstva (`io.spring.application`)

Obsahuje business logiku, use-case services a validátory.

| Komponenta | Zodpovědnost |
|---|---|
| `ArticleCommandService` | Vytvoření a aktualizace článků |
| `ArticleQueryService` | Dotazy na články, feed, filtry |
| `UserService` | Registrace, aktualizace uživatele |
| `ProfileQueryService` | Dotazy na profil uživatele |
| `CommentQueryService` | Dotazy na komentáře |
| `TagsQueryService` | Výpis tagů |
| Validátory (Duplicated*) | Validace unikátnosti email/username/slug |

### 2.3 Doménová vrstva (`io.spring.core`)

Obsahuje entity, repository rozhraní a doménové služby.

| Komponenta | Zodpovědnost |
|---|---|
| `Article` | Entita článku, logika aktualizace a generování slug |
| `User` | Entita uživatele, logika aktualizace profilu |
| `Comment` | Entita komentáře |
| `ArticleFavorite` | Entita oblíbeného článku |
| `AuthorizationService` | Kontrola oprávnění (kdo může editovat/mazat) |
| `JwtService` | Rozhraní pro JWT operace |

### 2.4 Infrastrukturní vrstva (`io.spring.infrastructure`)

Obsahuje konkrétní implementace repozitářů (MyBatis) a infrastrukturní služby.

| Komponenta | Zodpovědnost |
|---|---|
| `MyBatisArticleRepository` | Persistence článků |
| `MyBatisUserRepository` | Persistence uživatelů, sledování |
| `MyBatisCommentRepository` | Persistence komentářů |
| `MyBatisArticleFavoriteRepository` | Persistence oblíbených |
| `DefaultJwtService` | Generování a validace JWT tokenů |
| Read services (mybatis/readservice) | Optimalizované dotazy pro čtení |

---

## 3. Prioritizace

Prioritizace vychází z kritičnosti pro fungování aplikace, frekvence použití a rizika selhání.

| Priorita | Komponenta | Odůvodnění |
|---|---|---|
| **KRITICKÁ** | Autentizace / JWT | Bez fungujícího přihlášení nefunguje nic jiného |
| **KRITICKÁ** | Validace vstupů | Bezpečnost a integrita dat – XSS, neplatná data |
| **VYSOKÁ** | CRUD článků | Základní funkcionalita platformy |
| **VYSOKÁ** | `AuthorizationService` | Kontrola oprávnění zabraňuje neautorizovaným operacím |
| **STŘEDNÍ** | Oblíbené články | Důležitá sociální funkce, ale není bloker |
| **STŘEDNÍ** | Sledování uživatelů / feed | Klíčová pro personalizaci obsahu |
| **STŘEDNÍ** | Komentáře | Podporuje interakci, ale není kritická cesta |
| **NÍZKÁ** | GraphQL vrstva | Alternativní rozhraní, pokryto REST API |
| **NÍZKÁ** | Tagy | Podpůrná funkce pro filtrování |

---

## 4. Úrovně testů

### 4.1 Unit testy

**Cíl**: Testovat jednotlivé metody a třídy v izolaci bez závislostí na databázi nebo Spring kontextu.

**Nástroje**: JUnit 5, Mockito (`@ExtendWith(MockitoExtension.class)`)

**Co testovat**:
- Doménové entity (`Article.update()`, `Article.toSlug()`, `User.update()`)
- Services (`ArticleCommandService`, `UserService`) s mockovanými repozitáři
- Validátory (`DuplicatedEmailValidator`) s mockovanými repozitáři
- `AuthorizationService` (čisté statické metody)

**Co netestovat**: Gettery, settery, konstruktory bez logiky.

### 4.2 Integrační testy

**Cíl**: Testovat spolupráci více vrstev – services + repozitáře + databáze.

**Nástroje**: JUnit 5, `@MybatisTest`, in-memory SQLite (`@ActiveProfiles("test")`)

**Co testovat**:
- Celý životní cyklus článku (vytvoření → čtení → update → smazání)
- Sledování uživatelů a feed
- Oblíbené články a počty
- Komentáře k článkům

**Základ**: Rozšíření `DbTestBase` (anotace `@MybatisTest`, `@ActiveProfiles("test")`)

### 4.3 API / Controller testy

**Cíl**: Testovat REST endpointy – správné HTTP status kódy, strukturu JSON odpovědí,
autorizaci.

**Nástroje**: JUnit 5, `@WebMvcTest`, RestAssured MockMvc, Mockito `@MockBean`

**Co testovat**:
- Správné status kódy (200, 201, 204, 401, 403, 404, 422)
- Struktura JSON odpovědí
- Autorizace (přístup bez tokenu, přístup jiného uživatele)

### 4.4 Shrnutí testovacích úrovní

```
┌─────────────────────────────────────────────────────┐
│                  API testy (WebMvcTest)              │ ← Nejpomalejší, nejkomplexnější
├─────────────────────────────────────────────────────┤
│           Integrační testy (MybatisTest + DB)        │
├─────────────────────────────────────────────────────┤
│         Unit testy (JUnit 5 + Mockito, bez DB)       │ ← Nejrychlejší, nejizolovanější
└─────────────────────────────────────────────────────┘
```

Tato pyramidální struktura zajišťuje rychlou zpětnou vazbu při vývoji (unit testy) a zároveň
verifikaci integrace komponent (integrační testy) a funkčnosti celého API (API testy).
