# YouTrack: postavljanje projekta i organizacija rada

## 1. Preporučena metoda: Scrum (sprintovi od 1 do 2 sedmice)

Zašto baš Scrum, a ne Kanban ili vodopad:
- Zahtjevi se prirodno dijele na male isporuke (prijava → promocije → promoteri → izvještaj).
- Tim je mali i tek uči Javu, pa kratke iteracije daju brzu povratnu informaciju.
- Predmet traži dokaz metode: sprintovi, tabla i burndown u YouTrack-u su baš to.
- Svaki sprint završava aplikacijom koja radi i može se pokazati profesoru/klijentu (Evento).

## 2. Uloge (3–4 člana)

| Uloga | Zadatak |
|---|---|
| Project Manager | Vodi backlog, određuje prioritete, zna šta Evento želi |
| Developeri | Svi članovi; svako vlasnik jednog područja (vidi tabelu 5) |

Uloge se mogu rotirati po sprintu. Svi pišu kod, jer se ocjenjuje doprinos svakog člana.

## 4. Redoslijed rada (gradi se od nule)

Redoslijed je bitan jer svaki sloj koristi prethodni.

| Sprint | Cilj | Šta mora raditi na kraju |
|---|---|---|
| 0 – Priprema | Repo, Maven, CI, ER dijagram, shema | Prazan prozor se pokreće, CI je zelen |
| 1 – Temelji | Baza, DAO, prijava, uloge, glavni prozor, korisnici | Menadžer i koordinator se prijavljuju i vide različito |
| 2 – Promocije | Lista (svi gradovi), kreiranje, dodjela koordinatoru, obavijest | Menadžer kreira promociju, koordinator dobija obavijest |
| 3 – Teren | Promoteri i dnevnica, statusi, prodaja, oprema, fotografije | Koordinator vodi promociju od početka do kraja |
| 4 – Izvještaj | Završni izvještaj, odobrenje, PDF/Excel, obračun dnevnica | Odobrenje izvještaja završava promociju |
| 5 – Završnica | Dashboard, backup, testovi, dokumentacija, release v1.0.0 | Sve spremno za predaju |

Glavni tok aplikacije koji sve vodi:
1. Menadžer kreira promociju: grad, datum, **broj promotera, dnevnica, opis** (uniforma, napomene) i bira koordinatora tog grada.
2. Koordinator vidi obavijest, **bira promotere**.
3. Koordinator započinje promociju, evidentira prodaju, opremu i fotografije.
4. Nakon promocije koordinator **predaje izvještaj**.
5. Menadžer **odobrava** (promocija postaje *Završena*) ili vraća na doradu.

## 5. Podjela zadataka (primjer za 4 člana)

Podjela je po vertikalnim cjelinama (svako radi bazu, DAO i ekran svoje cjeline), pa niko ne čeka drugoga.

| Član | Područje | Kartice |
|---|---|---|
| Član 1 | Infrastruktura, baza, prijava, uloge | EM-1–9, EM-26 |
| Član 2 | Promocije i obavijesti, statusi | EM-10–12, EM-14 |
| Član 3 | Promoteri, prodaja, oprema, fotografije | EM-13, EM-15–17 |
| Član 4 | Izvještaj, PDF/Excel, dashboard, backup | EM-18–25 |

Za 3 člana spojite Člana 3 i 4 poslove po sprintu. Svaki član piše i barem jedan JUnit test za svoju cjelinu.

## 7. Šta predati iz YouTrack-a

- Export kartica (Issues → Export CSV) i screenshot table i burndown grafikona po sprintu.
- Zapisnik svakog sprinta (planiranje, review, retrospektiva) u `docs/sprintovi/`.

