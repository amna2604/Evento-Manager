# Evento Manager

Desktop aplikacija za upravljanje promocijama, događajima i izvještavanjem. Namijenjena internoj
organizaciji i praćenju promotivnih aktivnosti na području Bosne i Hercegovine.

**Partner:** Evento, Sarajevo  
**Tehnologije:** Java 25, JavaFX (FXML), MySQL, Apache PDFBox, Apache POI, JUnit 5, Maven, GitHub Actions

## Funkcionalnosti

- Prijava s ulogama **Menadžer** (dva menadžera) i **Koordinator** (po jedan ili više za svaki grad), lozinke se čuvaju kao PBKDF2 hash sa soli
- Menadžer vidi promocije iz svih gradova, kreira ih i dodjeljuje koordinatoru grada, te zadaje broj promotera, dnevnicu i opis (uniforma, napomene)
- Koordinator dobija obavijest, bira promotere, vodi promociju i predaje izvještaj; kad menadžer odobri izvještaj, promocija je završena
- Promocije: pretraga i filtriranje, praćenje statusa (planirana, u toku, završena, otkazana)
- Prodaja i gratisi po proizvodu, uz provjeru unesenih količina
- Promoteri i dnevnice po promociji, automatski obračun po gradu i mjesecu
- Oprema i zalihe: slanje i vraćanje opreme, stanje u skladištu i na terenu, promjene zaliha proizvoda
- Fotografije s promocija povezane s datumom, lokacijom i koordinatorom
- Završni izvještaj koordinatora: nacrt, predaja, odobravanje ili vraćanje na doradu
- Izvještaji s izvozom u **PDF** i **Excel** (mjesečni po gradu, prodaja i gratisi, oprema, dnevnice, po klijentu), grafikon prodaje
- Obavijesti (zvonce), svijetla i tamna tema, backup baze u SQL skriptu

| Uloga | Šta smije |
|---|---|
| Menadžer | Sve gradove; kreira promocije, bira koordinatora, zadaje broj promotera, dnevnicu i opis; odobrava izvještaje; korisnici, šifrarnici, backup |
| Koordinator | Samo promocije svog grada; dodjela promotera; unos prodaje, opreme i fotografija; predaja izvještaja |

## Pokretanje

1. Instalirajte **JDK 25** i **MySQL 8** (server mora biti pokrenut).
2. Podaci za bazu su u `src/main/resources/db.properties` (podrazumijevano `root` bez lozinke).
   Za svoje vrijednosti napravite fajl `~/.evento-manager/db.properties` (isti ključevi) ili postavite
   varijable okruženja `EVENTO_DB_URL`, `EVENTO_DB_USER`, `EVENTO_DB_PASSWORD`.
3. Pokrenite:
   ```
   mvn javafx:run
   ```
   ili u IntelliJ IDEA otvorite `pom.xml` kao projekat i pokrenite klasu `ba.evento.manager.Main`.

Baza `evento_manager` i sve tabele se prave automatski pri prvom pokretanju, zajedno s demo podacima.

**Demo računi** (lozinka za sve: `evento123`, promijenite je nakon prezentacije):
`menadzer` i `menadzer2` (menadžeri), `tarik.mehic`, `emir.hadzic`, `lejla.kovac`, `selma.begic`, `dino.savic` (koordinatori).

## Izvršni JAR

```
mvn package
java -jar target/evento-manager-1.0.0.jar
```

JavaFX biblioteke zavise od operativnog sistema, pa se JAR mora graditi na sistemu na kojem će se pokretati
(zato `release.yml` gradi posebno za Linux, Windows i macOS).

## Testovi

```
mvn test
```

Jedinični testovi rade bez baze. Integracijski testovi (`DatabaseIntegrationTest`) rade nad MySQL-om i
pokreću se kad je postavljena varijabla `EVENTO_DB_URL`, npr.:

```
EVENTO_DB_URL=jdbc:mysql://localhost:3306/evento_test EVENTO_DB_USER=root EVENTO_DB_PASSWORD=... mvn test
```

## Struktura projekta

```
src/main/java/ba/evento/manager/
  model/        entiteti i enumi (Promotion, User, ReportStatus ...)
  dao/          pristup bazi, jedan DAO po cjelini (PromotionDao, EquipmentDao ...)
  service/      poslovna pravila (prijava, zalihe, izvještaji, backup, obavijesti)
  controller/   JavaFX kontroleri
  util/         veza s bazom, PDF/Excel izvoz, hashiranje, validacija, formatiranje
  Main.java
src/main/resources/
  view/         FXML ekrani
  css/          tema aplikacije
  db/           schema.sql i seed.sql
src/test/       JUnit testovi
docs/           dijagrami, metodologija, backlog
.github/workflows/  ci.yml (build + testovi), release.yml (distribucija po OS-u)
```

## CI/CD

- `ci.yml`: na svaki push i pull request gradi projekat s Javom 25, pokreće sve JUnit testove nad MySQL 8
  servisom i čuva izvršni JAR i izvještaje o testovima kao *Artifacts*.
- `release.yml`: kad se napravi tag `v*` (npr. `git tag v1.0.0 && git push origin v1.0.0`), gradi JAR za
  Linux, Windows i macOS i objavljuje ih kao *GitHub Release*.

## Dokumentacija

- [ER dijagram](docs/diagrams/ERdijagram.png), [use case dijagram](docs/diagrams/UseCase.png), [UML dijagram klasa](docs/diagrams/ClassDijagram.png)
- [Metodologija razvoja](docs/METODOLOGIJA.md)
- [Product backlog za YouTrack](docs/product-backlog.md)

## Organizacija rada

Metodologija (Scrum), postavljanje YouTrack-a, podjela zadataka i redoslijed izrade: `docs/YOUTRACK.md`,
`docs/METODOLOGIJA.md`, `docs/product-backlog.md` i `docs/youtrack-import.csv`.

