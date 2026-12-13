# Naudoto automobilio pirkimo rizikos vertinimas – III etapas (SaaS)

Sistema automobilių patikros įmonėms ir pirkėjų centrams. Patikros darbuotojas apžiūri automobilį ir
įveda duomenis, o sistema pagal **tos organizacijos nustatymus** apskaičiuoja rizikos balą, rizikos lygį,
priežastis ir **rekomendacijas**. Darbuotojas atsisiunčia **ataskaitą klientui** (`.txt` failas) ir ją
perduoda pirkėjui. Kiekviena organizacija (SaaS klientas) mato tik savo vertinimus.

- **Architektūros dokumentas:** [docs/ARCHITEKTURA.md](docs/ARCHITEKTURA.md)
- **Kokybės atributo patikrinimo rezultatai:** [docs/KOKYBES_ATRIBUTO_REZULTATAI.md](docs/KOKYBES_ATRIBUTO_REZULTATAI.md)

## Reikalingi įrankiai
- **Docker Desktop** (su `docker compose`) – sistemai paleisti konteineriuose
- **Java JDK 17+** – tik testams paleisti (IntelliJ arba `mvnw`). Maven diegti nereikia – naudojamas `mvnw` (Maven Wrapper)

## Paruošimas (vieną kartą)
Projekto aplanke nukopijuokite aplinkos kintamųjų pavyzdį į `.env`:
```
copy .env.example .env        (Windows)
cp .env.example .env          (Linux / macOS)
```
`.env` faile galima pakeisti DB slaptažodžius ir prievadą (`APP_PORT`). Be `.env` failo `docker compose`
sustoja su pranešimu „Nėra .env failo“.

## Paleidimas viena komanda
```
docker compose up --build
```
Pirmą kartą atsisiunčiami Docker vaizdai ir Maven bibliotekos (kelios minutės). Kai žurnale matoma
`Started CarRiskApplication`, atidarykite **http://localhost:8080**.

Sustabdyti: `Ctrl+C` arba `docker compose down`. Ištrinti ir DB duomenis: `docker compose down -v`.

**Jei jau buvote paleidę ankstesnę versiją:** `docker compose up --build` naujus stulpelius į DB prideda
automatiškai, seni duomenys išlieka. Norint švarių demonstracinių duomenų (ID 1, 2, 3):
`docker compose down -v`, tada `docker compose up --build`.

### Demonstraciniai naudotojai (sukuriami pirmą kartą paleidus)
| Naudotojas | Slaptažodis | Organizacija | Rolė |
|---|---|---|---|
| `kaunas.admin` | `admin123` | Kauno auto patikra | Administratorius |
| `kaunas.vertintojas` | `vert123` | Kauno auto patikra | Vertintojas |
| `vilnius.admin` | `admin123` | Vilniaus pirkėjų centras | Administratorius |
| `vilnius.vertintojas` | `vert123` | Vilniaus pirkėjų centras | Vertintojas |

### Kaip konteineriai gauna konfigūraciją
`docker compose` perskaito `.env` → `docker-compose.yml` skiltyje `environment:` perduoda reikšmes
konteineriui kaip aplinkos kintamuosius → `src/main/resources/application.properties` jas paima
(`${DB_URL:...}`). Pakeitus reikšmę `.env` faile, kodo keisti nereikia.

| Kintamasis | Paskirtis | Numatyta |
|---|---|---|
| `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `DB_ROOT_PASSWORD` | MySQL duomenų bazė ir prisijungimas | iš `.env` |
| `DB_URL` | JDBC adresas (sudaromas `docker-compose.yml`) | `jdbc:mysql://db:3306/...` |
| `APP_PORT` | Prievadas kompiuteryje | `8080` |
| `TOKEN_TTL_MINUTES` | Kiek minučių galioja prisijungimas | `480` |
| `SEED_DEMO_DATA` | Ar sukurti demonstracinius duomenis tuščioje DB | `true` |
| `INSTANCE_NAME` | Serverio proceso vardas (rodomas `servedBy`) | `app-1` |

### Paleidimas be Docker (nebūtina)
IntelliJ: paleisti `lt.carrisk.CarRiskApplication` su aplinkos kintamuoju `SPRING_PROFILES_ACTIVE=h2`
(Run → Edit Configurations → Environment variables). Tada vietoj MySQL naudojama H2 duomenų bazė atmintyje.

## Testai
```
mvnw test                     (Linux / macOS: ./mvnw test, Windows PowerShell: .\mvnw.cmd test)
```
arba IntelliJ: dešiniu pelės mygtuku ant `src/test/java` → **Run 'All Tests'**. Rezultatas: **40 testų, 0 klaidų**.

| Testų klasė | Ką tikrina | Etapas |
|---|---|---|
| `service/RiskAssessmentServiceTest` (12) | Pagrindinio modulio taisyklės, ribiniai, konflikto ir klaidų atvejai | II, nepakeista |
| `tenant/TenantIsolationTest` (1) | Klientų izoliacija serviso lygmeniu | II, nepakeista |
| `repository/FileEvaluationRepositoryTest` (1) | II etapo failų saugykla | II, nepakeista |
| `tenant/TenantSettingsTest` (4) | Kliento nustatymai keičia modulio rezultatą; nustatymų validacija | III |
| `api/SaasApiTest` (15) | Prisijungimas, izoliacija per API, rolės, kliento nustatymai, ataskaita, be būsenos | III |
| `rules/MileagePerYearRuleTest` (4) | Ridos ir amžiaus santykis: mažesnė nei įprasta / labai maža / intensyvi rida, jauni automobiliai netikrinami | III |
| `rules/HighMileageWithoutHistoryRuleTest` (2) | Taisyklė „didelė rida + nėra istorijos“ | III |
| `quality/CorrectnessDatasetTest` (1) | **Kokybės atributas** – 63 atvejai per pagrindinį modulį | III |

### Kokybės atributo bandymo pakartojimas
```
.\mvnw.cmd test "-Dtest=CorrectnessDatasetTest"     (Windows PowerShell)
./mvnw test -Dtest=CorrectnessDatasetTest     (Linux / macOS)
```
Ataskaita: `target/correctness-report-module.txt`.
Duomenų rinkinys: `src/test/resources/correctness/dataset.csv`. Sąlygos ir rezultatai –
[docs/KOKYBES_ATRIBUTO_REZULTATAI.md](docs/KOKYBES_ATRIBUTO_REZULTATAI.md).

## API
Visoms užklausoms, išskyrus prisijungimą ir `/api/health`, reikia antraštės `Authorization: Bearer <tokenas>`.

| Metodas ir adresas | Ką daro | Rolė |
|---|---|---|
| `POST /api/auth/login` | Prisijungimas, grąžina tokeną | – |
| `POST /api/auth/logout` | Atsijungimas (tokenas ištrinamas iš DB) | bet kuri |
| `GET /api/me` | Prisijungęs naudotojas ir `servedBy` | bet kuri |
| `POST /api/evaluations` | Įvertinti automobilį ir išsaugoti | bet kuri |
| `GET /api/evaluations` | Savo organizacijos vertinimų sąrašas | bet kuri |
| `GET /api/evaluations/{id}` | Vienas vertinimas (kitos organizacijos – 404) | bet kuri |
| `GET /api/evaluations/{id}/report` | Ataskaita klientui – atsisiunčiamas `ataskaita-{id}.txt` | bet kuri |
| `DELETE /api/evaluations/{id}` | Ištrinti vertinimą | tik ADMIN |
| `GET /api/settings` | Organizacijos vertinimo nustatymai | bet kuri |
| `PUT /api/settings` | Pakeisti organizacijos nustatymus | tik ADMIN |
| `GET /api/health` | Ar serveris veikia | – |

Atsakymų kodai: `401` – neprisijungta / netinkamas tokenas, `403` – rolė neleidžia, `404` – įrašas
nerastas arba priklauso kitai organizacijai, `400` – neteisingi duomenys (su klaidų sąrašu).

## Vertinimo taisyklės
| Taisyklė | Taškai | Kliento nustatymas (numatyta) |
|---|---|---|
| 1. Rida daugiau nei *didelės ridos riba* | +3 | `highMileageKm` (200 000 km) |
| 1. Rida daugiau nei *labai didelės ridos riba* | +5 | `veryHighMileageKm` (300 000 km) |
| 2. Serviso istorija dalinė | +2 | – |
| 2. Serviso istorijos nėra | +4 | – |
| 3. Defektai | žr. lentelę žemiau | – |
| 4. Automobilis senesnis nei *amžiaus riba* | +2 | `maxCarAgeYears` (15 m.) |
| 5. Rida mažesnė nei įprasta: < 80 % tikėtinos ridos | +2 | `expectedKmPerYear` (vidutinė metinė rida 15 000 km) |
| 5. Labai maža rida: < 50 % tikėtinos ridos (didelė atsukimo tikimybė) | +4 | ta pati `expectedKmPerYear` |
| 5. Labai intensyvus naudojimas (taksi, kurjeriai) | +2 | `highKmPerYear` (> 50 000 km per metus) |
| 6. Didelė rida **ir** nėra serviso istorijos | +2 | ta pati `highMileageKm` riba |

5 taisyklė taikoma tik automobiliams, kuriems ne mažiau kaip 2 metai. **Tikėtina rida = vidutinė metinė rida × amžius.**
Pvz. 2010 m. automobilis 2026 m. – 16 metų, tikėtina rida 15 000 × 16 = 240 000 km: 200 000 km (83 %) – normali,
150 000 km (62 %) – +2, 100 000 km (41 %) – +4. 15 000 km – apatinė Lietuvoje įprastos metinės ridos (15–20 tūkst. km)
riba. Intensyvus naudojimas tikrinamas pagal ridą per metus (rida / amžius). 5 ir 6 taisyklės pridėtos III etape kaip naujos klasės (`MileagePerYearRule`,
`HighMileageWithoutHistoryRule`).

**Rekomendacijos.** Kiekviena suveikusi taisyklė prideda patarimą, ką daryti (pvz. „Patikrinkite ridos istoriją
pagal VIN“). Rekomendacijos balo nekeičia ir įrašomos į ataskaitą.

**Rizikos lygis:** žema, kai balas mažesnis už `mediumRiskFrom` (7); vidutinė nuo `mediumRiskFrom`;
aukšta nuo `highRiskFrom` (13). **Jei yra bent vienas kritinis defektas, rizika visada aukšta.**

Taškai visiems klientams vienodi, o ribas kiekviena organizacija gali pasikeisti (tik administratorius).
Numatytieji nustatymai sutampa su II etapo taisyklėmis (+ III etapo ridos per metus ribos).

**Defektų taškai** (svoris pagal tipinę remonto kainą):

| Kategorija | Svoris | Smulkus | Vidutinis (svoris × 3) | Kritinis (svoris × 5) |
|---|---|---|---|---|
| Variklis | 3 | 1 | 9 | 15 |
| Pavarų dėžė / sankaba | 3 | 1 | 9 | 15 |
| Važiuoklė / pakaba | 2 | 1 | 6 | 10 |
| Stabdžiai | 2 | 1 | 6 | 10 |
| Elektronika | 1 | 1 | 3 | 5 |
| Kebulas | 1 | 1 | 3 | 5 |

Kiekviena defekto kategorija gali būti nurodyta tik vieną kartą – tai tikrina validatorius.

## Struktūra
| Paketas | Atsakomybė | Etapas |
|---|---|---|
| `domain` | Duomenų modelis (automobilis, defektas, vertinimo rezultatas) | II |
| `rules` | Vertinimo taisyklės, bendra sąsaja `RiskRule`; ribos per konstruktorių; III: 2 naujos taisyklės ir rekomendacijos | II (+III) |
| `service` | Pagrindinis modulis `RiskAssessmentService`, validacija, `CarEvaluationService`, `RiskEngineProvider`, `ReportGenerator` | II (+III) |
| `repository` | `EvaluationRepository` sąsaja: II etapo failas ir III etapo DB realizacija | II + III |
| `tenant` | Organizacijos, jų nustatymai (`TenantSettings`), modulio kūrimas pagal klientą | II + III |
| `auth` | Naudotojai, rolės, prisijungimo tokenai, `AuthService` | III |
| `api` | REST valdikliai, JSON objektai, klaidų apdorojimas | III |
| `config` | Spring konfigūracija ir demonstracinių duomenų įkėlimas | III |
| `ui` | II etapo konsolės sąsaja (palikta, paleidžiama `mvnw compile exec:java`) | II |
| `resources/static/index.html` | Naršyklės sąsaja | III |

## Demonstravimo žingsniai (gynimui)
1. `docker compose up --build` → http://localhost:8080. Kitame lange `mvnw test` – 40 testų praeina
   (tarp jų visi II etapo testai).
2. **Pagrindinis veiksmas:** prisijungti `kaunas.vertintojas` → įvesti BMW, E90, 2010, 315000, 6000,
   istorija Dalinė, Stabdžiai = Smulkus, Kebulas = Smulkus → **11 tšk., vidutinė, 4 priežastys**.
3. **Izoliacija:** „Vertinimas pagal ID“ → `3` → Peržiūrėti → „Vertinimas #3 nerastas“; Ištrinti → taip pat 404
   (#3 priklauso Vilniaus centrui). Prisijungus `vilnius.admin` #3 matomas.
4. **Rolės:** kaip `kaunas.vertintojas` paspausti „Ištrinti“ prie vertinimo arba „Išsaugoti“ nustatymus → **403**.
   Kaip `kaunas.admin` – leidžiama.
5. **Kliento nustatymas:** `kaunas.admin` → nustatymai 150000 / 250000 / 12 / 5 / 10 → Išsaugoti.
   „Užpildyti pavyzdžiu“ → Įvertinti → **6 tšk., vidutinė**. Prisijungti `vilnius.admin` → tas pats automobilis →
   **3 tšk., žema** (Vilniaus nustatymai nepasikeitė).
6. **Be būsenos serverio atmintyje:** būnant prisijungus, terminale `docker compose restart app` → naršyklėje
   „Atnaujinti“ – veikia be pakartotinio prisijungimo.
7. **Kokybės atributas:** `.\mvnw.cmd test "-Dtest=CorrectnessDatasetTest"` → **63 / 63 (100 %)**.
8. **Ataskaita klientui:** `kaunas.vertintojas` → „Užpildyti pavyzdžiu“, pakeisti metus į **2010** ir ridą į
   **150000** → Įvertinti → tarp priežasčių „Rida mažesnė nei įprasta: 150000 km, tikėtina ~240000 km (62 %)“, tarp rekomendacijų
   carVertical → **Atsisiųsti ataskaitą (.txt)**. Prisijungus `vilnius.admin`, tos ataskaitos atsisiųsti
   nepavyksta (404).

## II etapo konsolės versija
II etapo konsolės programa (`lt.carrisk.ui.ConsoleApp`, duomenys faile `evaluations.txt`) palikta nepakeista
ir vis dar veikia: `mvnw compile exec:java`. III etape pagrindinė sąsaja yra naršyklė + REST API.
