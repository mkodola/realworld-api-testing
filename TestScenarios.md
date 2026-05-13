# Testovací scénáře – RealWorld Spring Boot Application

---

## 1. Testy vstupů

### 1.1 Vstup: Vytvoření článku (POST /articles)

Endpoint přijímá JSON s následujícími parametry:
```json
{
  "article": {
    "title":       "<string>",
    "description": "<string>",
    "body":        "<string>",
    "tagList":     ["<string>", ...]
  }
}
```

#### Analýza tříd ekvivalence (EC) a mezní podmínky (BV)

**Parametr `title`**

| # | Třída ekvivalence | Typ | Příklad | Mezní hodnota |
|---|---|---|---|---|
| T1 | Neprázdný řetězec (1–250 znaků) | Platná | "My Article" | min: 1 znak |
| T2 | Prázdný řetězec "" | Neplatná | "" | — |
| T3 | null | Neplatná | null | — |
| T4 | Duplicitní titulek (slug již existuje) | Neplatná | "Existing Title" | — |
| T5 | Titulek s diakritikou / spec. znaky | Platná | "Článek: test!" | — |

Mezní hodnoty pro `title`: 0 znaků (neplatná), 1 znak (platná).

**Parametr `description`**

| # | Třída ekvivalence | Typ | Příklad |
|---|---|---|---|
| D1 | Neprázdný řetězec | Platná | "Article about Java" |
| D2 | Prázdný řetězec "" | Neplatná | "" |
| D3 | null | Neplatná | null |

**Parametr `body`**

| # | Třída ekvivalence | Typ | Příklad |
|---|---|---|---|
| B1 | Neprázdný řetězec | Platná | "Content of article..." |
| B2 | Prázdný řetězec "" | Neplatná | "" |
| B3 | null | Neplatná | null |

**Parametr `tagList`**

| # | Třída ekvivalence | Typ | Příklad |
|---|---|---|---|
| TL1 | null (bez tagů) | Platná | null |
| TL2 | Prázdný seznam | Platná | [] |
| TL3 | Seznam 1 tagu | Platná | ["java"] |
| TL4 | Seznam s duplikáty | Platná* | ["java", "java"] – deduplikováno |

*Duplikáty jsou automaticky deduplikovány v doménové logice.

#### Kombinace testovacích dat – Pairwise testing

Výběr parametrů pro pairwise: `title` (T1/T2), `description` (D1/D2), `body` (B1/B2), `tagList` (TL1/TL3)

| # | title | description | body | tagList | Očekávaný výsledek |
|---|---|---|---|---|---|
| PT1 | T1 (platný) | D1 (platný) | B1 (platný) | TL3 (["java"]) | 201 Created |
| PT2 | T1 (platný) | D1 (platný) | B2 (prázdný) | TL1 (null) | 422 Unprocessable |
| PT3 | T1 (platný) | D2 (prázdný) | B1 (platný) | TL1 (null) | 422 Unprocessable |
| PT4 | T1 (platný) | D2 (prázdný) | B2 (prázdný) | TL3 (["java"]) | 422 Unprocessable |
| PT5 | T2 (prázdný) | D1 (platný) | B1 (platný) | TL1 (null) | 422 Unprocessable |
| PT6 | T2 (prázdný) | D1 (platný) | B2 (prázdný) | TL3 (["java"]) | 422 Unprocessable |
| PT7 | T2 (prázdný) | D2 (prázdný) | B1 (platný) | TL3 (["java"]) | 422 Unprocessable |
| PT8 | T2 (prázdný) | D2 (prázdný) | B2 (prázdný) | TL1 (null) | 422 Unprocessable |

---

### 1.2 Vstup: Filtrování a stránkování článků (GET /articles)

Endpoint přijímá až 5 volitelných query parametrů:
```
GET /articles?tag=<string>&author=<string>&favorited=<string>&limit=<int>&offset=<int>
```

Jedná se o netriviální vstup: žádný parametr není povinný, filtry se kombinují (AND logika),
výsledek závisí na aktuálním stavu databáze a na kombinaci aktivních filtrů.
Chybná paginace nebo neplatné hodnoty `limit`/`offset` mohou způsobit neočekávané výsledky.

#### Analýza tříd ekvivalence (EC) a mezní podmínky (BV)

**Parametr `tag`**

| # | Třída ekvivalence | Typ | Příklad |
|---|---|---|---|
| TAG1 | Existující tag (v DB jsou články s tímto tagem) | Platná | "java" |
| TAG2 | Neexistující tag (žádný článek) | Platná* | "nonexistenttag" |
| TAG3 | Prázdný řetězec | Platná* | "" (ignorováno) |
| TAG4 | Vynechán (null) | Platná | bez parametru |

*Platná z hlediska API – vrátí prázdný seznam, ne chybu.

**Parametr `author`**

| # | Třída ekvivalence | Typ | Příklad |
|---|---|---|---|
| AU1 | Existující username autora | Platná | "johndoe" |
| AU2 | Neexistující username | Platná* | "ghost404" |
| AU3 | Vynechán | Platná | bez parametru |

**Parametr `favorited`**

| # | Třída ekvivalence | Typ | Příklad |
|---|---|---|---|
| FAV1 | Username uživatele, který má alespoň 1 oblíbený | Platná | "reader" |
| FAV2 | Username uživatele bez oblíbených | Platná* | "newuser" |
| FAV3 | Neexistující username | Platná* | "nobody" |
| FAV4 | Vynechán | Platná | bez parametru |

**Parametr `limit`**

| # | Třída ekvivalence | Typ | Příklad | Mezní hodnota |
|---|---|---|---|---|
| L1 | Kladné celé číslo | Platná | 10 | min platná: 1 |
| L2 | Nula | Hraniční | 0 | vrátí prázdný seznam |
| L3 | Záporné číslo | Neplatná | -1 | — |
| L4 | Výchozí (vynechán) | Platná | bez parametru | default = 20 |
| L5 | Větší než počet existujících článků | Platná | 9999 | vrátí všechny |

Mezní hodnoty: `limit=0` (hraniční – prázdný výsledek), `limit=1` (min platná), `limit=20` (default).

**Parametr `offset`**

| # | Třída ekvivalence | Typ | Příklad | Mezní hodnota |
|---|---|---|---|---|
| O1 | Nula | Platná | 0 | min = 0 (default) |
| O2 | Kladné číslo menší než počet článků | Platná | 5 | — |
| O3 | Číslo větší nebo rovné počtu článků | Platná* | 9999 | vrátí prázdný seznam |
| O4 | Záporné číslo | Neplatná | -1 | — |
| O5 | Vynechán | Platná | bez parametru | default = 0 |

Mezní hodnoty: `offset=0` (první stránka), `offset=N` kde N = celkový počet článků (prázdný výsledek).

#### Kombinace testovacích dat – Pairwise testing

Výběr parametrů: `tag` (TAG1/TAG4), `author` (AU1/AU3), `limit` (L1/L4), `offset` (O1/O3)

| # | tag | author | limit | offset | Očekávaný výsledek |
|---|---|---|---|---|---|
| PF1 | TAG1 (existující) | AU3 (vynechán) | L4 (default) | O1 (0) | 200, seznam článků s daným tagem |
| PF2 | TAG1 (existující) | AU1 (existující) | L1 (10) | O3 (přes konec) | 200, prázdný seznam (offset > počet) |
| PF3 | TAG4 (vynechán) | AU1 (existující) | L4 (default) | O3 (přes konec) | 200, prázdný seznam |
| PF4 | TAG4 (vynechán) | AU1 (existující) | L1 (10) | O1 (0) | 200, články daného autora |
| PF5 | TAG2 (neexistující) | AU3 (vynechán) | L1 (10) | O1 (0) | 200, prázdný seznam |
| PF6 | TAG2 (neexistující) | AU3 (vynechán) | L4 (default) | O3 (přes konec) | 200, prázdný seznam |
| PF7 | TAG4 (vynechán) | AU3 (vynechán) | L2 (0) | O1 (0) | 200, prázdný seznam (limit=0) |
| PF8 | TAG1 (existující) | AU1 (existující) | L1 (10) | O1 (0) | 200, průnik: tag + author |

---

## 2. Testy průchodů

### 2.1 Proces: Vytvoření článku (Create Article Flow)

#### Diagram procesu

Validace je záměrně rozdělena na dva samostatné kroky: nejprve se kontrolují povinná pole,
poté unikátnost slugu. JWT filtr rozlišuje chybějící hlavičku od neplatného tokenu.

```
[Klient] --> POST /articles + Authorization header + JSON body
                          |
                          v
                 [JwtTokenFilter]
                /        |         \
  [chybí header]  [neplatný/exp. token]  [platný token]
        |                |                     |
  401 Unauthorized  401 Unauthorized            v
                                  [ArticlesApi.createArticle()]
                                               |
                                               v
                                  [Kontrola povinných polí]
                                  (title / description / body)
                                  /                          \
                    [pole prázdné nebo null]            [všechna pole vyplněna]
                              |                                  |
                      422 Missing Fields                         v
                                                  [Kontrola duplicity slugu]
                                                  (DuplicatedArticleValidator)
                                                  /                         \
                                       [slug již existuje]          [slug je unikátní]
                                               |                            |
                                       422 Duplicate Slug                   v
                                                          [ArticleCommandService.createArticle()]
                                                                     |
                                                                     v
                                                            [new Article(title,desc,body,tags,userId)]
                                                                     |
                                                                     v
                                                        [ArticleRepository.save(article)]
                                                                     |
                                                                     v
                                                  [ArticleQueryService.findBySlug(slug, currentUser)]
                                                                     |
                                                                     v
                                                          [201 Created + ArticleData JSON]
```

#### Testovací případy (TDL 2 – pokrytí všech větví)

Každá větev diagramu musí být pokryta alespoň jedním testovacím případem.

| # | Testovací případ | Pokrytá větev | Vstup | Očekávaný výsledek |
|---|---|---|---|---|
| CA1 | Úspěšné vytvoření článku | Hlavní průchod (happy path) | Platný JWT, title/desc/body neprázdné, unikátní slug | 201 + ArticleData |
| CA2 | Chybějící Authorization header | JwtTokenFilter – chybí header | Bez hlavičky Authorization | 401 Unauthorized |
| CA3 | Neplatný nebo expirovaný token | JwtTokenFilter – neplatný token | `Authorization: Token invalidXYZ` | 401 Unauthorized |
| CA4 | Prázdný titulek | Kontrola polí – title="" | Platný JWT, title="" | 422 Unprocessable |
| CA5 | Prázdné description | Kontrola polí – description="" | Platný JWT, description="" | 422 Unprocessable |
| CA6 | Prázdné body | Kontrola polí – body="" | Platný JWT, body="" | 422 Unprocessable |
| CA7 | Duplicitní titulek (slug existuje) | Kontrola duplicity – slug obsazen | Platný JWT, titulek již uložen v DB | 422 Unprocessable |

---

### 2.2 Proces: Oblíbení článku (Favorite Article Flow)

#### Diagram procesu

Proces je rozšířen o kontrolu, zda uživatel článek již dříve oblíbil – v takovém případě
se operace chová idempotentně (vrátí aktuální stav bez vytvoření duplicitního záznamu).

```
[Klient] --> POST /articles/{slug}/favorite + Authorization header
                          |
                          v
                 [JwtTokenFilter]
                /        |         \
  [chybí header]  [neplatný/exp. token]  [platný token]
        |                |                     |
  401 Unauthorized  401 Unauthorized            v
                                  [ArticleFavoriteApi.favoriteArticle()]
                                               |
                                               v
                                  [ArticleQueryService.findBySlug(slug, null)]
                                  /                                           \
                    [článek nenalezen]                                 [článek nalezen]
                          |                                                    |
                    404 Not Found                                              v
                                                              [Kontrola: již oblíbený?]
                                                          (ArticleFavoritesReadService)
                                                          /                         \
                                               [ano – již oblíbeno]         [ne – nový favorit]
                                                       |                            |
                                           200 OK (idempotent,                      v
                                           beze změny počtu)        [ArticleFavoriteRepository.save()]
                                                                                    |
                                                                                    v
                                                               [ArticleQueryService.findBySlug(slug, currentUser)]
                                                                                    |
                                                                                    v
                                                                  [200 OK + ArticleData (favorited=true, count+1)]
```

#### Testovací případy (TDL 2 – pokrytí všech větví)

| # | Testovací případ | Pokrytá větev | Vstup | Očekávaný výsledek |
|---|---|---|---|---|
| FA1 | Úspěšné oblíbení existujícího článku | Hlavní průchod (happy path) | Platný JWT, existující slug, článek ještě neoblíben | 200 + favorited=true, count=1 |
| FA2 | Chybějící Authorization header | JwtTokenFilter – chybí header | Bez hlavičky Authorization | 401 Unauthorized |
| FA3 | Neplatný nebo expirovaný token | JwtTokenFilter – neplatný token | `Authorization: Token invalidXYZ` | 401 Unauthorized |
| FA4 | Oblíbení neexistujícího článku | findBySlug – článek nenalezen | Platný JWT, slug neexistuje v DB | 404 Not Found |
| FA5 | Opakované oblíbení (idempotent) | Kontrola duplicity – již oblíbeno | Platný JWT, článek již oblíben tímto uživatelem | 200 OK, favoritesCount beze změny |
| FA6 | Odebrání z oblíbených (DELETE) | Větev unfavorite | Platný JWT, DELETE /favorite, oblíbený článek | 200 + favorited=false, count-1 |

---

## 3. Detailní testovací scénáře

### 3.1 Scénář: Úspěšné vytvoření a čtení článku

**ID**: TC-ARTICLE-001  
**Název**: Autentizovaný uživatel úspěšně vytvoří a přečte článek  
**Priorita**: Vysoká  
**Typ**: Funkční, integrační

**Předpoklady**:
- Existuje registrovaný uživatel (email: `author@test.com`, username: `author`)
- Uživatel je přihlášen (platný JWT token k dispozici)
- V databázi neexistuje článek se slugem `my-test-article`

**Testovací data**:
```json
{
  "article": {
    "title": "My Test Article",
    "description": "An article for testing",
    "body": "This is the body of the article.",
    "tagList": ["java", "testing"]
  }
}
```

**Kroky**:
1. Odeslat `POST /articles` s výše uvedeným JSON a Authorization header `Token <jwt>`
2. Ověřit HTTP status kód odpovědi
3. Ověřit strukturu těla odpovědi
4. Odeslat `GET /articles/my-test-article`
5. Ověřit, že vrácená data odpovídají vytvořenému článku

**Očekávané výsledky**:

| Krok | Očekávaný výsledek |
|---|---|
| 1 | Požadavek odeslán bez chyby |
| 2 | HTTP 201 Created |
| 3 | JSON obsahuje `article.slug = "my-test-article"`, `article.title = "My Test Article"`, `article.tagList` obsahuje "java" a "testing", `article.author.username = "author"` |
| 4 | Požadavek odeslán |
| 5 | HTTP 200, stejná data jako v kroku 3 |

**Postconditions**:
- Článek je persistován v databázi
- Slug `my-test-article` je obsazen (další pokus vytvoří 422)

---

### 3.2 Scénář: Sledování uživatele a personalizovaný feed

**ID**: TC-FEED-001  
**Název**: Uživatel sleduje autora a vidí jeho články ve feedu  
**Priorita**: Střední  
**Typ**: Funkční, integrační

**Předpoklady**:
- Existují dva uživatelé: `reader` (čtenář) a `writer` (autor)
- Oba jsou registrováni a přihlášeni
- Autor `writer` má alespoň 1 článek
- Čtenář `reader` zatím nikoho nesleduje

**Testovací data**:
- Uživatel `reader`: `reader@test.com` / `reader`
- Uživatel `writer`: `writer@test.com` / `writer`
- Článek autora: title="Writer's Article"

**Kroky**:
1. Přihlásit se jako `reader`, odeslat `GET /articles/feed`
2. Ověřit, že feed je prázdný
3. Odeslat `POST /profiles/writer/follow` (jako `reader`)
4. Ověřit HTTP status
5. Odeslat `GET /profiles/writer` (jako `reader`)
6. Odeslat `GET /articles/feed` (jako `reader`)
7. Ověřit obsah feedu
8. Odeslat `DELETE /profiles/writer/follow` (jako `reader`)
9. Odeslat `GET /articles/feed` po odsledování

**Očekávané výsledky**:

| Krok | Očekávaný výsledek |
|---|---|
| 1–2 | HTTP 200, `articles = []`, `articlesCount = 0` |
| 3–4 | HTTP 200 |
| 5 | HTTP 200, `profile.username = "writer"`, `profile.following = true` |
| 6–7 | HTTP 200, feed obsahuje článek "Writer's Article", `articlesCount = 1` |
| 8 | HTTP 200 |
| 9 | HTTP 200, feed je opět prázdný (`articlesCount = 0`) |

**Postconditions**:
- Vztah sledování `reader → writer` byl odebrán
- Stav databáze je čistý (follow relation odstraněna)
