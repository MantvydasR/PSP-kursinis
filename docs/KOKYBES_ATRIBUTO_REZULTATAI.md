# Kokybės atributo patikrinimas: rezultatų teisingumas

**Atributas** (pasirinktas I etape): rezultatų teisingumas. Sistema turi teisingai pritaikyti visas taisykles
ir kliento nustatymus, kad naudotojas negautų klaidinančio rizikos balo ar lygio.

## Sąlygos
| Sąlyga | Reikšmė |
|---|---|
| Duomenų rinkinys | [`src/test/resources/correctness/dataset.csv`](../src/test/resources/correctness/dataset.csv) – 63 automobiliai |
| Atvejų sudėtis | 47 su numatytais nustatymais, 12 su griežtais kliento nustatymais, 4 su klaidingais duomenimis |
| Ką apima | visas ridos, amžiaus, ridos per metus ir rizikos lygio ribas (pvz. 200 000 / 200 001 km, 15 / 16 m., 79 / 80 % ir 49 / 50 % tikėtinos ridos, 50 000 km per metus, 6 / 7 / 12 / 13 tšk.), visas defektų kategorijas ir rimtumus, kritinio defekto ir kombinacijos „didelė rida + nėra istorijos“ taisykles, II etapo pavyzdžius |
| Profilis NUMATYTAS | 200 000 km / 300 000 km / 15 m. / vidutinė nuo 7 / aukšta nuo 13 / vidutinė metinė rida 15 000, intensyvus naudojimas nuo 50 000 km per metus |
| Profilis GRIEZTAS | 150 000 km / 250 000 km / 12 m. / vidutinė nuo 5 / aukšta nuo 10 / vidutinė metinė rida 10 000, intensyvus naudojimas nuo 40 000 km per metus |
| Data | fiksuota 2026-11-15 (`Clock.fixed`), kad amžiaus taisyklės nepriklausytų nuo bandymo dienos |
| Laukiami rezultatai | apskaičiuoti iš anksto pagal README taisyklių lentelę ir įrašyti į CSV (stulpeliai `laukiamas_balas`, `laukiamas_lygis`); klaidingiems duomenims laukiama `KLAIDA` (vertinimas neatliekamas). Papildomai sutikrinti nepriklausomu skaičiavimu (atskiras Python scenarijus pagal tą pačią lentelę) – 63 / 63 |

**III etapo patobulinimų įtaka rinkiniui.** Pridėta 15 atvejų (#49–#63) naujoms taisyklėms. Amžiaus ribų atvejams #6, #7, #39 parinkta realistiška rida, kad suveiktų tik amžiaus taisyklė. Dėl kombinacijos
taisyklės perskaičiuoti #30 (17 → 19) ir #32 (71 → 73). Atvejai #15 ir #16 pakeisti kitais automobiliais,
kad ir toliau tikrintų rizikos lygių ribas 12 / 13 tšk. (senieji automobiliai dabar gautų kombinacijos taškų).

## Bandymo žingsniai
1. `.\mvnw.cmd test "-Dtest=CorrectnessDatasetTest"` (Windows PowerShell) arba `./mvnw test -Dtest=CorrectnessDatasetTest`.
   IntelliJ: dešiniu pelės mygtuku ant `CorrectnessDatasetTest` → Run.
2. [`CorrectnessDatasetTest`](../src/test/java/lt/carrisk/quality/CorrectnessDatasetTest.java) kiekvieną atvejį
   įvertina pagrindiniu moduliu `RiskAssessmentService.forSettings(profilis, data)`.
3. Ataskaita įrašoma į `target/correctness-report-module.txt`,
   o neatitikimai išvedami su atvejo numeriu.

## Rezultatai
| Sėkmės kriterijus | Faktinis rezultatas | Išvada |
|---|---|---|
| 100 % atvejų balas **ir** lygis sutampa su laukiamu; klaidingi duomenys atmetami | **63 / 63** | Tikslas pasiektas |

Faktinė išvestis (2026-12-13, JDK 21, Maven 3.9.11):
```
=== Rezultatų teisingumas – pagrindinis modulis ===
Atvejų: 63 | Sutapo: 63 | Nesutapo: 0 | Tikslumas: 100.0 % | Tikslas: 100 %
```

## Ar bandymas tikrai pagauna klaidą?
Kad 100 % nebūtų atsitiktinis, į taisykles buvo laikinai įvestos klaidos ir paleistas tas pats bandymas.

**1 klaida:** `MileageRule` palyginimas `mileage > highMileageKm` pakeistas į `>=`:
```
Atvejų: 63 | Sutapo: 58 | Nesutapo: 5 | Tikslumas: 92.1 % | Tikslas: 100 %
  #2 Lygiai 200 000 km - ridos taškų nėra (NUMATYTAS): laukta 0/LOW, gauta 3/LOW
  #31 Pavyzdinis Audi A4 (NUMATYTAS): laukta 8/MEDIUM, gauta 11/MEDIUM
  #35 Lygiai 150 000 km - ridos taškų nėra (GRIEZTAS): laukta 0/LOW, gauta 3/LOW
  #54 Lygiai 50 000 km per metus - riba, taškų nėra (NUMATYTAS): laukta 0/LOW, gauta 3/LOW
  #57 Lygiai 200 000 km be istorijos - kombinacija netaikoma (NUMATYTAS): laukta 4/LOW, gauta 7/MEDIUM
```

**2 klaida (nauja III etapo taisyklė):** `MileagePerYearRule` palyginimas `percent < LOWER_THAN_USUAL_PERCENT` pakeistas į `<=`:
```
Atvejų: 63 | Sutapo: 62 | Nesutapo: 1 | Tikslumas: 98.4 % | Tikslas: 100 %
  #50 Lygiai 80 % tikėtinos ridos - riba, taškų nėra (NUMATYTAS): laukta 2/LOW, gauta 4/LOW
```
Abiem atvejais bandymas aptiko būtent ribinius atvejus. Pakeitimai atšaukti ir vėl gauta 63 / 63.

## Kas kode padeda pasiekti teisingumą
| Sprendimas | Vieta | Kaip padeda |
|---|---|---|
| Kiekviena taisyklė – atskira klasė su sąsaja `RiskRule` | `rules/*Rule.java` | Kiekvieną taisyklę galima patikrinti atskirai (yra ir atskiri unit testai naujoms taisyklėms) |
| Validacija prieš skaičiavimą | `service/CarDataValidator.validate` | Neteisingiems duomenims balas neapskaičiuojamas (4 klaidos atvejai) |
| Ribos vienoje vietoje | `tenant/TenantSettings`, `RiskAssessmentService.forSettings` | Numatytosios reikšmės imamos iš taisyklių konstantų, todėl skaičiai nesidubliuoja |
| Laikas perduodamas per `Clock` | `AgeRule`, `MileagePerYearRule`, `CarDataValidator` | Amžiaus ir ridos per metus rezultatai pakartojami bet kurią dieną |
| Priežastys su ribomis | pvz. „Rida mažesnė nei įprasta: 150000 km, tikėtina ~240000 km (62 %)“ | Naudotojas pats gali patikrinti, iš ko susidarė balas |
