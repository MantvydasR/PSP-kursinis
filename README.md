# Naudoto automobilio pirkimo rizikos vertinimas – II etapo prototipas

Konsolės programa, kuri pagal automobilio duomenis apskaičiuoja rizikos balą,
rizikos lygį ir jį pagrindžiančias priežastis. Palaikomi keli klientai (organizacijos),
kurių duomenys atskirti sistemos logikos lygmeniu.

## Reikalingi įrankiai
- Java JDK 17 arba naujesnė (`java -version`), testuota su JDK 21
- Apache Maven 3.8+ (`mvn -version`) arba IntelliJ IDEA su integruotu Maven
- Papildomos konfigūracijos, duomenų bazės ir API raktų nereikia (duomenys laikomi atmintyje)

## Paleidimas
```
mvn -q compile exec:java
```
IntelliJ: paleisti `lt.carrisk.ui.ConsoleApp` klasės `main` metodą.

## Testai
```
mvn test
```
| Testas | Atvejis |
|---|---|
| `normalCase_goodCar_getsZeroPointsAndLowRisk` | Įprastas – geras automobilis |
| `normalCase_oldHighMileageCarsWithMinorDefects_areMediumRisk` | Įprastas – seni, daug nuvažiavę automobiliai |
| `edgeCase_exactly200000km_doesNotAddMileagePoints` | Ribinis – lygiai 200 000 km |
| `edgeCase_mileageTiers` | Ribinis – 300 000 / 300 001 km |
| `edgeCase_ageLimitIsMoreThan15Years` | Ribinis – 15 / 16 metų |
| `edgeCase_riskLevelThresholds` | Ribinis – rizikos lygių ribos |
| `minorDefectsEverywhere_onGoodCar_stayLowRisk` | Smulkūs defektai neiškreipia vertinimo |
| `defectWeighting_moderateGearboxIsRiskierThanModerateBody` | Defektų svoriai |
| `criticalDefect_alwaysMeansHighRisk_evenWithLowScore` | Kritinis defektas |
| `conflictCase_sameDefectCategoryTwice_isRejected` | Konfliktas – ta pati kategorija du kartus |
| `errorCase_negativeMileage_throwsWithClearMessage` | Klaida – neigiama rida |
| `errorCase_missingMileage_throws` | Klaida – rida nenurodyta |
| `tenantB_cannotReadOrDeleteEvaluationOfTenantA` | Klientų duomenų izoliavimas |

## Vertinimo taisyklės
| Taisyklė | Taškai |
|---|---|
| 1. Rida 200 001–300 000 km | +3 |
| 1. Rida daugiau nei 300 000 km | +5 |
| 2. Serviso istorija dalinė | +2 |
| 2. Serviso istorijos nėra | +4 |
| 3. Defektai | žr. lentelę žemiau |
| 4. Automobiliui daugiau nei 15 metų | +2 |

**Rizikos lygis:** 0–6 žema, 7–12 vidutinė, 13+ aukšta.
**Jei yra bent vienas kritinis defektas, rizika visada aukšta**, nepriklausomai nuo balo.

**Defektų taškai** (svoris pagal tipinę remonto kainą):

| Kategorija | Svoris | Smulkus | Vidutinis (svoris × 3) | Kritinis (svoris × 5) |
|---|---|---|---|---|
| Variklis | 3 | 1 | 9 | 15 |
| Pavarų dėžė / sankaba | 3 | 1 | 9 | 15 |
| Važiuoklė / pakaba | 2 | 1 | 6 | 10 |
| Stabdžiai | 2 | 1 | 6 | 10 |
| Elektronika | 1 | 1 | 3 | 5 |
| Kebulas | 1 | 1 | 3 | 5 |

Rimtumas: smulkus – važiuoti netrukdo; vidutinis – reikės remonto artimiausiu metu;
kritinis – automobilis nevažiuoja arba nesaugus.
Kiekviena defekto kategorija gali būti nurodyta tik vieną kartą – tai tikrina validatorius.

## Pakeitimai nuo I etapo
Realizuojant prototipą vertinimo taisyklės patikslintos, nes pradinė versija kai kuriais atvejais
vertino nelogiškai:
- **Defektai.** Vietoj „1 taškas už kiekvieną gedimą (max 3)“ vertinama kategorija ir rimtumas,
  nes anksčiau smulkus įbrėžimas buvo vertinamas taip pat kaip variklio gedimas.
- **Rida.** Pridėta antra pakopa (> 300 000 km), kad 210 000 ir 400 000 km nebūtų vertinami vienodai.
- **Amžius.** I etape numatyta, kad modulis tikrina automobilio amžių, bet taisyklė nebuvo apibrėžta –
  dabar pridėta (> 15 metų).
- **Serviso istorija.** Atskirta dalinė (2) ir visiškai nesanti (4) istorija.
- **Rizikos lygių ribos** padidintos (0–6 / 7–12 / 13+), nes taškų skalė tapo platesnė;
  pridėta taisyklė, kad kritinis defektas visada reiškia aukštą riziką.

I etapo testų scenarijai išlieka: įprastas atvejis (0 tšk., žema), ribinis 200 000 km atvejis
(ridos taškai nepridedami) ir klaidos atvejis (neigiama / nenurodyta rida).
Ribinio atvejo rizikos lygis dėl naujų ribų yra žemas (3 tšk.), o ne vidutinis.

## Struktūra
| Paketas | Atsakomybė |
|---|---|
| `domain` | Duomenų modelis (automobilis, defektas, vertinimo rezultatas) |
| `rules` | Vertinimo taisyklės – kiekviena atskira klasė, bendra sąsaja `RiskRule` |
| `service` | Pagrindinis modulis `RiskAssessmentService`, validacija, programos servisas |
| `repository` | Duomenų saugojimas atmintyje; kiekviena užklausa filtruojama pagal klientą |
| `tenant` | Klientai (iš anksto paruošti) |
| `ui` | Konsolės sąsaja ir pavyzdiniai duomenys |

## Pavyzdiniai duomenys (įkeliami paleidus)
| ID | Klientas | Automobilis | Balas | Lygis |
|---|---|---|---|---|
| 1 | Kauno auto patikra | Toyota Corolla 2019, 120 000 km, pilna istorija, be defektų | 0 | Žema |
| 2 | Kauno auto patikra | VW Passat 2012, 285 000 km, istorijos nėra, variklis – vidutinis, elektronika – smulkus | 17 | Aukšta |
| 3 | Vilniaus pirkėjų centras | Audi A4 2018, 200 000 km, dalinė istorija, važiuoklė – vidutinis | 8 | Vidutinė |

## Demonstravimo žingsniai
1. Paleisti programą, pasirinkti klientą **1 (Kauno auto patikra)**.
2. **2** – matomi tik šio kliento vertinimai (ID 1 ir 2).
3. **Pagrindinis scenarijus:** **1** – įvesti BMW, E90, 2010, 315000, 6000, serviso istorija 2 (Dalinė),
   defektai: Stabdžiai = 1, Kebulas = 1, kiti 0 → balas 11, vidutinė rizika, 4 priežastys.
4. **Kritinis defektas:** **1** – Toyota, Corolla, 2019, 120000, 13500, istorija 1 (Pilna),
   Variklis = 3, kiti 0 → balas 15, aukšta rizika.
5. **Klaida:** **1** – rida `-10`, kaina tuščia → vertinimas neatliekamas, rodomos klaidos.
6. **Klientų atskyrimas:** **3** → ID `3` → „Vertinimas #3 nerastas“ (jis priklauso kitam klientui);
   **4** → ID `3` → ištrinti taip pat negalima.
7. **5** – perjungti į **Vilniaus pirkėjų centrą**, **2** – matomas tik ID 3.
8. `mvn test` (arba IntelliJ: Run All Tests) – visi 13 testų praeina.
   Konflikto atvejis (ta pati defekto kategorija du kartus) parodomas testu, nes konsolė
   kiekvienos kategorijos klausia tik vieną kartą.