# Product backlog

Redoslijed redova je redoslijed izrade (gradi se od temelja prema vrhu). Procjene (story points) su okvirne,
tim ih treba sam dogovoriti na sprint planningu.
ID-evi (EM-n) odgovaraju brojevima koje će YouTrack dodijeliti ako uvozite redom u prazan projekat.

| ID | Zadatak | Prioritet | Sprint | Područje | SP |
|---|---|---|---|---|---|
| EM-1 | Repozitorij, .gitignore, README i Maven projekat | Major | 0 | Infra | 2 |
| EM-2 | GitHub Actions CI (build + JUnit) | Major | 0 | Infra | 2 |
| EM-3 | ER dijagram i shema baze (schema.sql) | Critical | 0 | Baza | 3 |
| EM-4 | Povezivanje s MySQL i inicijalizacija baze | Critical | 1 | Baza | 3 |
| EM-5 | DAO sloj: korisnici, gradovi, klijenti | Major | 1 | Baza | 5 |
| EM-6 | Prijava korisnika i PBKDF2 hash lozinki | Critical | 1 | Auth | 5 |
| EM-7 | Uloge: menadžer vidi sve gradove, koordinator samo svoj | Critical | 1 | Auth | 3 |
| EM-8 | Glavni prozor, navigacija i tema (Evento ljubičasta) | Major | 1 | UI | 5 |
| EM-9 | Upravljanje korisnicima (menadžer) | Major | 1 | Auth | 3 |
| EM-10 | Lista promocija sa svim gradovima i filterima | Critical | 2 | Promocije | 5 |
| EM-11 | Kreiranje promocije i dodjela koordinatoru grada | Critical | 2 | Promocije | 8 |
| EM-12 | Obavijest koordinatoru o dodijeljenoj promociji | Major | 2 | Promocije | 3 |
| EM-13 | Koordinator dodjeljuje promotere (do zadatog broja) | Critical | 3 | Promoteri | 5 |
| EM-14 | Statusi promocije: planirana, u toku, otkazana | Major | 3 | Promocije | 3 |
| EM-15 | Prodaja i gratisi po proizvodu | Major | 3 | Teren | 5 |
| EM-16 | Oprema: slanje i vraćanje, stanje zaliha | Major | 3 | Teren | 8 |
| EM-17 | Fotografije s promocije | Minor | 3 | Teren | 3 |
| EM-18 | Završni izvještaj: koordinator piše i predaje | Critical | 4 | Izvještaj | 5 |
| EM-19 | Menadžer odobrava ili vraća izvještaj; odobrenje završava promociju | Critical | 4 | Izvještaj | 5 |
| EM-20 | PDF izvoz izvještaja | Major | 4 | Izvještaji | 5 |
| EM-21 | Excel izvoz izvještaja | Major | 4 | Izvještaji | 3 |
| EM-22 | Mjesečni obračun dnevnica po gradu | Major | 4 | Izvještaji | 3 |
| EM-23 | Početna stranica sa statistikom i grafikonom | Minor | 5 | UI | 3 |
| EM-24 | Backup baze | Minor | 5 | Infra | 2 |
| EM-25 | UML dijagram klasa, use case, YouTrack export | Major | 5 | Dokumentacija | 3 |
| EM-26 | Release v1.0.0 (GitHub Actions) | Major | 5 | Infra | 2 |
