# Architektūros dokumentas

**Projektas.** Naudoto automobilio pirkimo rizikos vertinimas – keliems klientams skirta sistema (SaaS).
Klientai yra organizacijos: automobilių patikros įmonės ir pirkėjų centrai. Jų darbuotojas apžiūri
parduodamą automobilį ir įveda duomenis, o sistema pagal organizacijos nustatymus apskaičiuoja rizikos balą,
rizikos lygį, priežastis ir rekomendacijas. Darbuotojas atsisiunčia ataskaitą (`.txt`) ir ją perduoda
pirkėjui. Tai padeda greitai ir vienodai įvertinti, ar automobilį verta pirkti ir ką reikia patikrinti papildomai.

Paleidimas ir testai aprašyti [README](../README.md).

---

## 1. Projektavimas galutinėje sistemoje

### Naudotojo veiksmas
**Kauno auto patikros vertintojas** (`kaunas.vertintojas`) naršyklėje įveda automobilį:
Audi A6, 2016 m., 180 000 km, 9 500 EUR, serviso istorija dalinė, kebulas – smulkus defektas.
Kauno organizacijos administratorius anksčiau nustatė griežtesnes ribas: didelė rida nuo 150 000 km,
labai didelė nuo 250 000 km, senas automobilis – daugiau nei 12 m., vidutinė rizika nuo 5 tšk., aukšta nuo 10 tšk.
(vidutinė metinė rida palikta numatyta: 15 000 km, intensyvus naudojimas nuo 50 000 km per metus).

Sistema grąžina **6 tšk., vidutinė rizika** ir priežastis: „Didelė rida (180000 km > 150000 km)“,
„Nepilna serviso istorija (Dalinė)“, „Defektai: Kebulas – smulkus (1 tšk.)“, taip pat po rekomendaciją
kiekvienai priežasčiai (pvz. „Paprašykite turimų serviso sąskaitų ir paskutinio tepalų keitimo įrodymo“).
Vertintojas atsisiunčia `ataskaita-{id}.txt` klientui. Tas pats automobilis Vilniaus pirkėjų centre
(numatyti nustatymai) gauna **3 tšk., žema rizika**.

III etapo sprendimas šiame veiksme: **pagrindinis modulis sukuriamas kiekvienam vertinimui pagal
prisijungusio naudotojo organizacijos nustatymus**, kurie paimami iš duomenų bazės.

### Sistemos schema

```mermaid
flowchart TD
    U(["Kauno vertintojas"]) -->|"1. automobilio duomenys formoje"| UI["Naršyklės sąsaja<br/>static/index.html"]
    UI -->|"2. POST /api/evaluations<br/>JSON + Authorization: Bearer tokenas"| C["API: EvaluationController.create"]
    C -->|"3. tokenas"| A["AuthService.authenticate"]
    A -->|"SELECT auth_token, app_user, organization"| DB[("MySQL")]
    A -->|"4. rolė + tenantId"| C
    C -->|"5. tenantId + Car"| S["CarEvaluationService.evaluateAndSave"]
    S -->|"6. tenantId"| P["TenantRiskEngineProvider.forTenant"]
    P -->|"SELECT organization WHERE id = kauno-auto"| DB
    P -->|"7. TenantSettings 150000 / 250000 / 12 / 5 / 10"| F["RiskAssessmentService.forSettings<br/>(TAISYKLĖ PRITAIKOMA ČIA)"]
    F -->|"8. Car"| M["Pagrindinis modulis: CarDataValidator + 6 taisyklės<br/>(Mileage, Age, ServiceHistory, Defect,<br/>MileagePerYear, HighMileageWithoutHistory)"]
    M -->|"9. 6 tšk., MEDIUM, priežastys + rekomendacijos"| S
    S -->|"10. INSERT evaluation (tenant_id = kauno-auto)"| R["DatabaseEvaluationRepository.save"]
    R --> DB
    S -->|"11. CarEvaluation"| C
    C -->|"12. 201 Created + JSON"| UI
```

Trumpai pagal šabloną: **Naudotojas → Sąsaja → API → Pagrindinis modulis**, **API → Duomenų saugykla (MySQL)**.
Organizacija niekada neateina iš užklausos – ji nustatoma iš tokeno (3–4 žingsniai).

| Komponentas schemoje | Atsakomybė šiame scenarijuje | Vieta galutiniame kode |
|---|---|---|
| Naršyklės sąsaja | Surenka formos laukus (automobilis + klientas, Nr., pastabos) į JSON, prideda tokeną iš `sessionStorage`, parodo balą, lygį, priežastis ir rekomendacijas | [`static/index.html`](../src/main/resources/static/index.html), funkcijos `api()`, `carForm` submit, `downloadReport()` |
| API valdiklis | Priima JSON kaip `EvaluationRequest`, nustato naudotoją, perduoda servisui jo `tenantId` ir ataskaitos duomenis, grąžina `201` | [`EvaluationController.create`](../src/main/java/lt/carrisk/api/EvaluationController.java#L45) |
| Autentifikacija | Iš antraštės paima tokeną, suranda jį DB, patikrina galiojimą, grąžina `CurrentUser` (rolė, organizacija) | [`AuthService.authenticate`](../src/main/java/lt/carrisk/auth/AuthService.java#L40), [`findValidToken`](../src/main/java/lt/carrisk/auth/AuthService.java#L48) |
| Programos servisas | Gauna kliento modulį, atlieka vertinimą, išsaugo rezultatą su `tenantId` | [`CarEvaluationService.evaluateAndSave`](../src/main/java/lt/carrisk/service/CarEvaluationService.java#L38) |
| Modulio tiekėjas | Paima organizacijos nustatymus iš DB ir sukuria jiems pritaikytą modulį | [`TenantRiskEngineProvider.forTenant`](../src/main/java/lt/carrisk/tenant/TenantRiskEngineProvider.java#L21), [`TenantSettingsService.getSettings`](../src/main/java/lt/carrisk/tenant/TenantSettingsService.java) |
| Pagrindinis modulis | Patikrina duomenis, pritaiko 6 taisykles su kliento ribomis, susumuoja balą, nustato lygį, surenka rekomendacijas | [`RiskAssessmentService.forSettings`](../src/main/java/lt/carrisk/service/RiskAssessmentService.java#L38), [`assess`](../src/main/java/lt/carrisk/service/RiskAssessmentService.java#L50), [`rules/`](../src/main/java/lt/carrisk/rules) |
| Duomenų saugykla | Įrašo vertinimą į lentelę `evaluation`; visos užklausos turi sąlygą `tenant_id = ?` | [`DatabaseEvaluationRepository.save`](../src/main/java/lt/carrisk/repository/DatabaseEvaluationRepository.java#L37), [`EvaluationEntityRepository`](../src/main/java/lt/carrisk/repository/EvaluationEntityRepository.java) |
| MySQL | Saugo organizacijas su nustatymais, naudotojus, tokenus ir vertinimus | `docker-compose.yml` servisas `db` |
| Ataskaita (atskiras veiksmas) | `GET /api/evaluations/{id}/report`: tas pats izoliuotas `getEvaluation`, tada `ReportGenerator` sudaro tekstą; failas serveryje nesaugomas | [`EvaluationController.report`](../src/main/java/lt/carrisk/api/EvaluationController.java#L72), [`ReportGenerator`](../src/main/java/lt/carrisk/service/ReportGenerator.java) |

### Pasirinkimas ir jo pagrindimas
**Problema.** III etape kiekvienas klientas turi turėti savo ribas, o II etapo modulis turėjo jas įrašytas
konstantomis. Paprasčiausias būdas būtų rašyti taisyklėse `if (tenant == "kauno-auto")`, bet tada kiekvienas
naujas klientas reikalautų keisti taisyklių kodą, o taisyklės priklausytų nuo duomenų bazės.

**Sprendimas – sąsajos ir priklausomybių apvertimas (SOLID: D ir O) + Strategy šablonas.**

1. *Strategy (II etapas).* Kiekviena taisyklė – atskira klasė su bendra sąsaja `RiskRule`. III etape ribos
   tiesiog perduodamos per konstruktorių: `new MileageRule(150_000, 250_000)`. Taisyklės nežino nei apie
   klientus, nei apie DB.
2. *Static factory.* [`RiskAssessmentService.forSettings(settings, clock)`](../src/main/java/lt/carrisk/service/RiskAssessmentService.java#L38)
   vienoje vietoje surenka modulį iš kliento nustatymų:
   ```java
   List<RiskRule> rules = List.of(
           new MileageRule(settings.highMileageKm(), settings.veryHighMileageKm()),
           new AgeRule(clock, settings.maxCarAgeYears()),
           new ServiceHistoryRule(),
           new DefectRule(),
           new MileagePerYearRule(clock, settings.expectedKmPerYear(), settings.highKmPerYear()),
           new HighMileageWithoutHistoryRule(settings.highMileageKm()));
   return new RiskAssessmentService(new CarDataValidator(clock), rules,
           settings.mediumRiskFrom(), settings.highRiskFrom());
   ```
3. *Dependency inversion.* [`CarEvaluationService`](../src/main/java/lt/carrisk/service/CarEvaluationService.java)
   priklauso tik nuo dviejų sąsajų: `RiskEngineProvider` („duok man modulį šiam klientui“) ir
   `EvaluationRepository` („išsaugok / surask“). Realizacijas parenka Spring
   ([`AppConfig`](../src/main/java/lt/carrisk/config/AppConfig.java)): `TenantRiskEngineProvider` (nustatymai iš DB)
   ir `DatabaseEvaluationRepository` (MySQL).

**Ką tai išsprendė.**
- Naujas klientas ar pakeistos ribos – tik įrašas DB, kodas nesikeičia.
- Pagrindinis modulis liko paprastas Java kodas be Spring ir DB, todėl jį galima testuoti be serverio.
  **Visi 14 II etapo testų praeina nepakeisti**, nes senieji konstruktoriai naudoja numatytas ribas.
- II etapo failų saugyklą pakeičiau DB saugykla **nekeisdamas `CarEvaluationService`** – tai tiesioginė
  `EvaluationRepository` sąsajos nauda.
- Sprendimas pasitvirtino ir patobulinant vertinimą: dvi naujos taisyklės (`MileagePerYearRule`,
  `HighMileageWithoutHistoryRule`) pridėtos **kaip naujos klasės** ir viena eilute `forSettings` sąraše,
  senųjų taisyklių taškų logika nepakeista. Jų ribos tapo dar dviem kliento nustatymais.

### Nedidelis pakeitimas ir testas
**Pakeitimas.** Organizacijos nori, kad automobilis, kurio rida *lygiai* lygi ribai, jau būtų laikomas
„didele rida“. Keisčiau vieną palyginimą
[`MileageRule.evaluate`](../src/main/java/lt/carrisk/rules/MileageRule.java): `mileage > highMileageKm` → `mileage >= highMileageKm`
(ir atitinkamai labai didelei ridai).

**Testas.** Kliento nustatymas `highMileageKm = 150 000`, automobilis 2018 m., 150 000 km, pilna istorija, be defektų:
dabar **0 tšk.**, po pakeitimo turi būti **3 tšk., žema rizika**. Taip pat reikėtų atnaujinti duomenų rinkinio
laukiamus rezultatus: bandymas parodė, kad pasikeistų lygiai 3 atvejai – #2, #31 ir #35
(žr. [kokybės rezultatus](KOKYBES_ATRIBUTO_REZULTATAI.md#ar-bandymas-tikrai-pagauna-klaidą)).

**Testai, kurie tikrina šį sprendimą:**
- [`TenantSettingsTest.sameCar_differentTenantSettings_giveDifferentResult`](../src/test/java/lt/carrisk/tenant/TenantSettingsTest.java) –
  tas pats automobilis su numatytais nustatymais 3 tšk. / LOW, su griežtais 6 tšk. / MEDIUM;
- [`SaasApiTest.changingSettingOfA_changesResultOnlyForA`](../src/test/java/lt/carrisk/api/SaasApiTest.java) – tas pats per API su dviem organizacijomis;
- II etapo [`RiskAssessmentServiceTest`](../src/test/java/lt/carrisk/service/RiskAssessmentServiceTest.java) (12 testų) –
  įrodo, kad numatytasis elgesys nepasikeitė.

---

## 2. Pagrindinis kokybės atributas

**Atributas ir įgyvendintas sprendimas.** *Rezultatų teisingumas* (tas pats kaip I etape). Naudotojas pagal
rizikos lygį sprendžia, ar pirkti automobilį, todėl neteisingas balas tiesiogiai klaidina. Sprendimai kode:
kiekviena taisyklė atskiroje klasėje; validacija prieš skaičiavimą (klaidingiems duomenims balas
neskaičiuojamas); visos ribos vienoje vietoje (`TenantSettings`), o numatytosios imamos iš tų pačių II etapo
konstantų; laikas perduodamas per `Clock`; kiekviena priežastis nurodo ribą, todėl balą galima perskaičiuoti ranka.

**Pakartojamas bandymas.** Duomenų rinkinys [`dataset.csv`](../src/test/resources/correctness/dataset.csv) –
63 automobiliai: 47 su numatytais nustatymais, 12 su griežtais kliento nustatymais (150 000 / 250 000 km,
12 m., 5 / 10 tšk., vidutinė metinė rida 10 000, intensyvus nuo 40 000 km), 4 su klaidingais duomenimis. Apima visas ribas (taip pat
naujų ridos per metus ir „didelė rida + nėra istorijos“ taisyklių) ir visas defektų kategorijas.
Laukiami rezultatai apskaičiuoti iš anksto pagal taisyklių lentelę. Data fiksuota (2026-11-15).
Komanda: `.\mvnw.cmd test "-Dtest=CorrectnessDatasetTest"`. Kiekvienas atvejis įvertinamas pagrindiniu moduliu su to atvejo kliento
nustatymais ([`CorrectnessDatasetTest`](../src/test/java/lt/carrisk/quality/CorrectnessDatasetTest.java)).

| Sėkmės kriterijus | Faktinis rezultatas | Išvada ir įrodymas |
|---|---|---|
| 100 % atvejų balas ir lygis sutampa su iš anksto apskaičiuotu; klaidingi duomenys atmetami (I etape: „visais testuojamais atvejais rezultatas turi sutapti“) | **63 / 63 (100 %)**. Laikinai įvedus klaidą ribos palyginime: **58 / 63** (aptikti 5 ribiniai atvejai); klaidą naujoje ridos ir amžiaus taisyklėje: **62 / 63** | Tikslas pasiektas. Ataskaita: `target/correctness-report-module.txt`; išvestis ir klaidos įvedimo bandymas – [KOKYBES_ATRIBUTO_REZULTATAI.md](KOKYBES_ATRIBUTO_REZULTATAI.md) |

---

## 3. SaaS veikimas ir paleidimas

**Prisijungimas ir klientų izoliacija.** Kiekviename API metode pirmiausia kviečiamas
[`AuthService.authenticate`](../src/main/java/lt/carrisk/auth/AuthService.java#L40): tokenas surandamas lentelėje
`auth_token`, iš jo gaunamas naudotojas ir jo organizacija. Toliau servisui perduodamas tik `user.tenantId()`.
Saugykla ieško pagal **ID ir organizaciją kartu**:
[`findByIdAndTenantId`](../src/main/java/lt/carrisk/repository/EvaluationEntityRepository.java) → `WHERE id = ? AND tenant_id = ?`.
Rezultatas: `kaunas.admin` užklausa `GET /api/evaluations/3` (įrašas priklauso Vilniaus centrui) → **404
„Vertinimas #3 nerastas“**, `DELETE /api/evaluations/3` → **404**, `GET /api/evaluations/3/report` → **404**,
įrašas lieka nepakeistas (Vilniaus naudotojas jį mato).
Atsakoma 404, o ne 403, kad nebūtų atskleista, jog toks įrašas apskritai egzistuoja. Jei JSON kūne atsiunčiamas
`"tenantId": "vilniaus-centras"`, jis ignoruojamas – `EvaluationRequest` tokio lauko neturi, o vertinimas išsaugomas Kaunui. Taip pat
vertintojo vardas ataskaitoje imamas iš prisijungimo, ne iš užklausos.
Testai: [`SaasApiTest`](../src/test/java/lt/carrisk/api/SaasApiTest.java) `userOfA_cannotReadOrDeleteRecordOfB_evenWhenChangingIdInRequest`,
`tenantIdSentInRequestBody_isIgnored`, `userSeesOnlyEvaluationsOfOwnOrganization`, `userOfA_cannotDownloadReportOfB`.

**Rolės.** Dvi rolės: `ADMIN` (administratorius) ir `EVALUATOR` (vertintojas). Rolę tikrina
[`CurrentUser.requireRole`](../src/main/java/lt/carrisk/auth/CurrentUser.java#L18), kviečiamas
[`EvaluationController.delete`](../src/main/java/lt/carrisk/api/EvaluationController.java#L85) ir
[`SettingsController.update`](../src/main/java/lt/carrisk/api/SettingsController.java#L37).
Veiksmas „ištrinti vertinimą“: `kaunas.vertintojas` → **403** „Šį veiksmą gali atlikti tik rolė Administratorius.
Jūsų rolė: Vertintojas“, įrašas lieka; `kaunas.admin` → **204**, įrašas ištrintas. Tas pats su nustatymų keitimu.
Testai: `deleteEvaluation_allowedForAdmin_forbiddenForEvaluator`, `changeSettings_allowedForAdmin_forbiddenForEvaluator`.

**Kliento konfigūracija.** Kauno auto patikros administratorius pakeitė nustatymus iš 200 000 / 300 000 km,
15 m., 7 / 13 tšk. į 150 000 / 250 000 km, 12 m., 5 / 10 tšk. Tas pats automobilis (Audi A6, 2016, 180 000 km,
dalinė istorija, smulkus kebulo defektas): **Kaune 6 tšk., vidutinė**, **Vilniuje 3 tšk., žema**. Kad pakeitimas
paveikė tik Kauną, rodo tai, kad Vilniaus `GET /api/settings` grąžina nepakeistas reikšmes, o nustatymai saugomi
konkrečios organizacijos eilutėje lentelėje `organization`. Testas: `changingSettingOfA_changesResultOnlyForA`.

**API užklausa.** `POST /api/evaluations` visus duomenis gauna iš pačios užklausos ir iš DB:
automobilis – iš JSON kūno; kas siunčia – iš antraštės `Authorization: Bearer <tokenas>`, kurią serveris
patikrina lentelėje `auth_token`; organizacijos nustatymai – iš lentelės `organization`; rezultatas įrašomas į
`evaluation`. Serveris nekuria HTTP sesijos (atsakyme nėra `JSESSIONID` slapuko) ir tarp užklausų nieko nelaiko
atmintyje: modulis sukuriamas kiekvienai užklausai iš naujo, o Spring komponentai turi tik nuorodas į kitus komponentus.
Todėl užklausą gali aptarnauti bet kuris procesas, prijungtas prie tos pačios DB. Patikrinta: prisijungus
`docker compose restart app` (proceso atmintis išvaloma) – tas pats tokenas veikia, nes jis saugomas DB, o ne
proceso atmintyje.
Testas: `serverKeepsNoSession_tokenIsCheckedInDatabaseOnEveryRequest`.

**Vietinis paleidimas.** Paruošimas: [README „Paruošimas“](../README.md#paruošimas-vieną-kartą) –
`copy .env.example .env`. Viena komanda: **`docker compose up --build`**. Konteineriai: `db` (MySQL 8.4)
ir `app` (Java 21, sukuriamas pagal [`Dockerfile`](../Dockerfile)). Konfigūracija: `.env` →
[`docker-compose.yml`](../docker-compose.yml) `environment:` (pvz. `DB_URL`, `DB_PASSWORD`, `TOKEN_TTL_MINUTES`,
`INSTANCE_NAME`) → [`application.properties`](../src/main/resources/application.properties)
(`spring.datasource.url=${DB_URL:...}`). Patikrinti, ką gavo konteineris: `docker compose exec app env`.

```mermaid
flowchart LR
    E[".env failas"] -->|"docker compose perskaito"| DC["docker-compose.yml"]
    DC -->|"environment: DB_URL, DB_USER, DB_PASSWORD, ..."| APP["konteineris app<br/>Spring Boot :8080"]
    DC -->|"MYSQL_DATABASE, MYSQL_USER, ..."| DBC[("konteineris db<br/>MySQL 8.4")]
    B["Naršyklė"] -->|"http://localhost:8080"| APP
    APP -->|"JDBC db:3306"| DBC
```

---

## 4. Architektūros dokumentas ir AI

### Kas pasikeitė nuo I etapo ir kodėl
**Pradinis projektas:** I etapo projektavimo dokumentas, įkeltas į šią repozitoriją I etape (skyriai 3 „Pagrindinis modulis“, 4 „Kokybės atributas“, 5 „Pradinė sistemos struktūra“).

| I etapo planas | Galutinis sprendimas | Pakeitimo priežastis ir pasekmė |
|---|---|---|
| Naudotojai – pavieniai automobilių pirkėjai | Naudotojai – organizacijų (patikros įmonių, pirkėjų centrų) darbuotojai su rolėmis ADMIN / EVALUATOR; rezultatą jie perduoda pirkėjui kaip ataskaitą | III etapas reikalauja kelių klientų ir rolių. Organizacijoms reikia bendrų vertinimų ir nustatymų, todėl atsirado `Organization`, `AppUser`, `Role`. Patikros darbuotojui reikia dokumento klientui, todėl atsirado ataskaitos laukai ir `.txt` ataskaita |
| Taisyklės: rida > 200 000 km +2; dalinė / nėra istorijos +2; 1 tšk. už gedimą (max 3); ribos 0–2 / 3–5 / 6+ | Ridos 2 pakopos (+3 / +5), istorija +2 / +4, defektai pagal kategoriją ir rimtumą, amžius > 15 m. +2, kritinis defektas = aukšta; ribos 0–6 / 7–12 / 13+ | Pakeista II etape, nes smulkus įbrėžimas buvo vertinamas taip pat kaip variklio gedimas. III etape ribos tapo kliento nustatymais. Pasekmė: I etapo ribinis atvejis (200 000 km) dabar gauna 3 tšk. ir žemą, o ne vidutinę riziką |
| Duomenų bazė: SQL; II etape – failas `evaluations.txt` | MySQL konteineryje, lentelės kuriamos per JPA | Failas viename konteineryje netinka keliems serverio procesams. Dėl `EvaluationRepository` sąsajos servisas nepasikeitė |
| Spring Boot ir REST API „galimai“ | Spring Boot REST API, prisijungimas tokenais, saugomais DB | Reikalinga SaaS API be būsenos. Tokenai DB pasirinkti vietoj JWT, nes juos paprasčiau paaiškinti ir galima atšaukti (atsijungimas) |
| Sąsaja – HTML, CSS, JavaScript | Vienas `index.html` su `fetch()` | Patvirtinta – užtenka vieno puslapio be karkaso |
| Rezultate – „rekomendacijos“ | Rezultate – balas, lygis, priežastys su ribomis ir rekomendacijos (ką daryti) | II etape rekomendacijų nebuvo; III etape kiekviena taisyklė grąžina patarimą, jis rodomas sąsajoje ir ataskaitoje. Balo rekomendacijos nekeičia |
| Rida vertinama tik absoliučiai | + Rida lyginama su tikėtina (15 000 km × amžius): < 80 % +2, < 50 % +4 (galimai atsukta, siūloma patikrinti per carVertical); labai intensyvus naudojimas +2; + „didelė rida ir nėra istorijos“ | Absoliuti rida ir amžius iš dalies dubliavo vienas kitą, o atsukta rida liko nepastebėta. Sumuojant veiksnius nebuvo matyti, kad nežinoma priežiūra daug nuvažiavusiam automobiliui yra rizikingesnė |
| AI kaip papildoma vertinimo funkcija „galimai“ | Neįgyvendinta | Pasirinktas atributas – teisingumas; taisyklėmis pagrįstas rezultatas visada pakartojamas ir patikrinamas |
| Kokybės atributas: teisingumas, tikslas – visi testiniai atvejai sutampa | Tas pats atributas ir tikslas, patikrinta 63 atvejais | Tikslas nekeistas. Patikslinta: įtraukti kliento nustatymai, naujos taisyklės ir klaidingų duomenų atmetimas |

### AI panaudojimas
III etape naudojau **Claude (Anthropic)** kaip pagalbininką kodui, testams ir dokumentacijai. Sistemos idėja,
vertinimo taisyklės ir galutiniai sprendimai yra mano: AI pasiūlymus peržiūrėjau, dalį atmečiau arba pakeičiau
ir rezultatą patikrinau pats, paleisdamas sistemą ir testus.

| Įrankis ir užduotis | Kas sugeneruota ir panaudota | Ką atmečiau ar pakeičiau ir kodėl | Kaip patikrinau |
|---|---|---|---|
| Claude – SaaS dalis | REST API, prisijungimas tokenais, rolės ADMIN / EVALUATOR, MySQL saugykla, Docker failai, naršyklės sąsaja | Atmečiau Spring Security ir JWT – per sudėtinga, pasirinkau paprastus tokenus DB, kuriuos galiu paaiškinti. II etapo kodą ir testus palikau, tik papildžiau | Paleidau `docker compose up --build`, perėjau README demonstravimo žingsnius: kitos organizacijos įrašas – 404, vertintojo trynimas – 403, Kauno nustatymai nepakeitė Vilniaus rezultato |
| Claude – vertinimo patobulinimai pagal mano idėjas | Mano pasiūlymai: tikrinti, ar rida atitinka automobilio amžių (galimai atsukta), ir siūlyti patikrą per carVertical; sistemą skirti patikros darbuotojui, kuris klientui atsisiunčia ataskaitos failą. AI juos įgyvendino kaip naujas taisyklių klases, rekomendacijas ir `.txt` ataskaitą | Pirmoji riba – 5 000 km per metus – buvo per švelni: 2010 m. automobilis su 150–200 tūkst. km atrodė normalus. Pakeičiau į palyginimą su vidutine metine rida 15 000 km (< 80 % +2, < 50 % +4). Atmečiau: modelių silpnų vietų DB, AI vertinimą, imituotą VIN patikrą, PDF ir el. paštą | Patikrinau savo pavyzdžiais naršyklėje: 2010 m., 150 000 km → +2 ir carVertical rekomendacija; ataskaita atsisiunčiama, kitos organizacijos ataskaita – 404 |
| Claude – testai ir kokybės bandymas | Testai ir 63 atvejų duomenų rinkinys | Testų buvo daugiau nei reikia – palikau tik būtinus (55 → 40), vieną kokybės bandymą per modulį; pašalinau nebūtiną antrą serverio procesą | `mvnw test` – 40 / 40, kokybės bandymas – 63 / 63 |
| Claude – dokumentacija | README ir šio dokumento juodraštis | Patikrinau pagal III etapo reikalavimus, kad kiekvienas kriterijus aprašytas, ir pataisiau pagal savo sprendimus | Palyginau su kodu ir testų išvestimi |

**AI kaip sistemos funkcija:** netaikoma – sistemoje AI nenaudojamas, vertinimas pagrįstas taisyklėmis.

### Papildomų balų įrodymai
Papildomos galimybės nedemonstruojamos.