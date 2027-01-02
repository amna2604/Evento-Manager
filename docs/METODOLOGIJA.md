# Metodologija razvoja: Scrum

Detaljno postavljanje YouTrack-a, podjela zadataka i redoslijed rada: vidi `https://eventomanager.youtrack.cloud`.

## 1. Zašto Scrum

- Zahtjevi su dati kao lista funkcionalnosti koje se prirodno dijele na manje cjeline (promocije, prodaja,
  oprema, dnevnice, izvještaji), pa se mogu isporučivati inkrementalno.
- Tim je mali (3–4 člana) i studenti tek uče Javu: kratke iteracije omogućavaju brzu povratnu informaciju
  i ispravljanje grešaka u ranoj fazi.
- Klijent (Evento) može pregledati radnu verziju nakon svakog sprinta i uticati na prioritete.
- YouTrack ima ugrađenu podršku za Scrum (agilna tabla, sprintovi, burndown).

## 2. Uloge

| Uloga | Član tima |
|---|---|
| Project Manager (zastupa klijenta, vodi backlog) | Amna Bečak |
| Full Stack Developers| Ajna Oparić, Naida Burkić, Amna Bečak, Aida Begagić |
| Razvojni tim | Amna Bečak, Naida Burkić, Ajna Oparić, Aida Begagić |


## 3. Faze i sprintovi

| Sprint | Period | Cilj | Glavni zadaci |
|---|---|---|---|
| 0 | 16-22 Nov | Priprema | Zahtjevi, backlog, ER dijagram, repozitorij, CI |
| 1 | 23-29 Nov | Temelji | Baza, DAO sloj, prijava, uloge (dva menadžera, koordinatori po gradovima) |
| 2 | 30 Nov-6 Dec | Promocije | Lista svih gradova, kreiranje, dodjela koordinatoru, obavijest |
| 3 | 7-13 Dec | Teren | Promoteri i dnevnice, statusi, prodaja i gratisi, oprema, fotografije |
| 4 | 14-20 Dec | Izvještavanje | Završni izvještaj i odobrenje, PDF/Excel izvoz, obračun dnevnica |
| 5 | 21-27 Dec | Završnica | Testovi, tema, backup, dokumentacija, release v1.0.0 |

## 4. Scrum događaji

Sprint planning na početku sprinta, kratak dnevni sastanak (ili poruka u grupi), sprint review s
demonstracijom aplikacije i retrospektiva na kraju.

## 5. Veza s alatima

- **YouTrack:** svaka user story i zadatak je kartica; status Open → In Progress → Done; sprint tabla.
- **Git/GitHub:** pull request s recenzijom drugog člana.
- **CI:** svaki push i pull request pokreće build i testove (`ci.yml`); merge samo ako je build zelen.

