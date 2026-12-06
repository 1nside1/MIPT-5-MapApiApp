# MeteoMap (MapApiApp)

**MeteoMap** – „Android“ programėlė, skirta Lietuvos hidrometeorologijos tarnybos (`api.meteo.lt`) vietovių bei ilgalaikių valandinių orų prognozių peržiūrai interaktyviame žemėlapyje su vartotojų autentifikacija ir lokalios talpyklos palaikymu.

---

## 1. Projekto tikslas ir MIPT praktikos darbo #5 funkcionalumas

Projektas sukurtas pagal **MIPT praktikos darbo #5** reikalavimus: sujungti išorinio REST API duomenis su interaktyviu žemėlapiu, vartotojų autentifikacija ir lokalia duomenų baze.

Pagrindinis įgyvendintas funkcionalumas:
- **Vartotojų autentifikacija** per „Firebase Authentication“ (registracija ir prisijungimas el. paštu bei slaptažodžiu).
- **Apsaugota prieiga prie API** – programėlės žemėlapio langas ir užklausos į `api.meteo.lt` pasiekiami tik prisijungusiems vartotojams.
- **Interaktyvus žemėlapis** su OSMDroid ir „Esri World Street Map“ sluoksniu, automatiškai centruojamu ties Lietuva.
- **Žymeklių grupavimas (klasterizavimas)** pagal matomą žemėlapio sritį ir priartinimo lygį.
- **Vietovių filtravimas** pagal savivaldybę (administracinį vienetą) ir paiešką pagal vietovės pavadinimą (ignoruojant lietuviškas raides / diakritinius ženklus ir raidžių registrą).
- **Valandinė orų prognozė** (iki 48 artimiausių valandų) paspaudus ant vietovės žymeklio, atvaizduojama slankiajame apatiniame lange (*Bottom Sheet*).
- **Lokali SQLite talpykla su TTL ir *offline* režimas**, leidžianti dirbti su anksčiau parsiųstais duomenimis net ir dingus interneto ryšiui.
- **Dvikalbė sąsaja (EN / LT)**, automatiškai prisitaikanti prie įrenginio kalbos nustatymų.

---

## 2. Naudojamos technologijos

| Technologija / biblioteka | Paskirtis projekte |
|---|---|
| **Java 11** (`compileSdk 37`, `minSdk 24`, `targetSdk 37`) | Pagrindinė programavimo kalba ir „Android“ platformos SDK |
| **Firebase Authentication** (`firebase-bom 35.2.0`, `firebase-auth`) | Vartotojų registracija, prisijungimas, sesijos stebėjimas ir ID žetono (*token*) tikrinimas |
| **api.meteo.lt REST API v1** (`HttpURLConnection` + `org.json`) | Vietovių sąrašo (`/v1/places`) ir ilgalaikių prognozių (`/v1/places/{code}/forecasts/long-term`) gavimas |
| **OSMDroid (`6.1.20`) + Esri World Street Map** | Žemėlapio atvaizdavimas, plytelių (*tiles*) talpykla ir interaktyvūs žymekliai |
| **SQLite (`SQLiteOpenHelper`)** | Lokali duomenų bazė (`meteo_cache.db`) vietovėms ir prognozėms saugoti su galiojimo laiku (TTL) |
| **Material Components (`1.14.0`), `ConstraintLayout`, `RecyclerView`** | Šiuolaikinė UI sąsaja, *Edge-to-Edge* išdėstymas, *BottomSheetDialog* ir prognozių sąrašas |

---

## 3. Vartotojo instrukcija

### Prisiregistravimas ir prisijungimas
1. Paleidus programėlę atidaromas prisijungimo langas (`LoginActivity`).
2. Įveskite savo el. pašto adresą ir slaptažodį (mažiausiai 6 simboliai).
3. Jei naudojatės programėle pirmą kartą, paspauskite **Registruotis** (*Create Account*). Jei paskyrą jau turite, paspauskite **Prisijungti** (*Sign In*).
4. Jei sesija jau aktyvi iš ankstesnio karto, programėlė automatiškai nukreips tiesiai į žemėlapį.

### Žemėlapio ir klasterių naudojimas
- Atidarius žemėlapį (`MapActivity`), rodomas Lietuvos žemėlapis su visomis iš `api.meteo.lt` gautomis vietovėmis.
- Esant didesniam vietovių kiekiui, artimos vietovės sujungiamos į **klasterius** su skaičiumi viduje.
- Paspaudus ant **klasterio**, žemėlapis automatiškai priartinamas prie jame esančių vietovių.
- Viršutiniame valdymo skydelyje matomas šiuo metu rodomų vietovių skaičius (taip pat žyma *(talpykla)* / *(cached)*, jei duomenys užkrauti iš lokalios talpyklos).
- Paspaudus mygtuką **Atnaujinti** (*Refresh*), išvaloma žemėlapio plytelių talpykla ir priverstinai parsiunčiamas naujausias vietovių sąrašas iš API.

### Vietovių filtravimas pagal savivaldybę ir pavadinimą
- **Pagal savivaldybę:** išskleiskite lauką **Savivaldybė** (*Municipality*) ir pasirinkite norimą savivaldybę arba **Visos savivaldybės** (*All municipalities*). Pasirinkus savivaldybę, žemėlapis automatiškai priartinamas prie jos vietovių.
- **Pagal pavadinimą:** įveskite vietovės pavadinimą paieškos lauke. Paieška nėra jautri raidžių registrui ar lietuviškiems diakritiniams ženklams (pvz., įvedus `siauliai`, bus rasti `Šiauliai`). Kai rezultatų lieka 15 arba mažiau, žemėlapis automatiškai priartinamas prie rastų vietovių.

### Valandinės orų prognozės peržiūra
1. Paspaudus ant pavienio vietovės žymeklio, apačioje atidaromas prognozės langas.
2. Viršuje rodomas vietovės pavadinimas, savivaldybė, koordinatės, dabartinės artimiausios valandos temperatūra (°C), oro sąlygos, jutiminė temperatūra, vėjo greitis ir gūsiai, santykinė drėgmė, krituliai bei slėgis.
3. Žemiau pateikiamas iki **48 artimiausių valandų** prognozės sąrašas.
4. Lango apačioje nurodoma, ar prognozė gauta iš `meteo.lt`, ar iš vietinės SQLite talpyklos, bei atnaujinimo laikas. Paspaudus atnaujinimo mygtuką viršuje dešinėje, prognozė parsiunčiama iš naujo.

### Atsijungimas
- Norėdami baigti darbą ir atsijungti nuo paskyros, paspauskite mygtuką **Atsijungti** (*Logout*) viršutiniame valdymo skydelyje. Programa uždarys aktyvius prognozės langus, išregistruos Firebase sesiją ir grąžins į prisijungimo ekraną.

---

## 4. Saugumo ir veikimo principai

### Autentifikacijos ir sesijos tikrinimas prieš API užklausas
- `MapActivity` tikrina `FirebaseAuth.getInstance().getCurrentUser()` tiek `onCreate()`, tiek `onStart()` metoduose, o aktyvios sesijos pasikeitimus realiuoju laiku stebi per `FirebaseAuth.AuthStateListener`.
- Kiekvieną kartą prieš siunčiant išorinę HTTP užklausą į `api.meteo.lt`, `MeteoApiClient.requireAuthenticatedUser()` patikrina, ar vartotojas yra prisijungęs, ir sinchroniškai (su 10 s *timeout*) iškviečia `user.getIdToken(false)`, kad įsitikintų, jog Firebase ID žetonas yra galiojantis ir neatšauktas.
- Jei žetonas negalioja arba vartotojas atsijungęs, metama `MeteoApiClient.UnauthenticatedException`, `MeteoRepository` iškviečia `onAuthRequired()`, ir vartotojas saugiai nukreipiamas į `LoginActivity`.

### Lokali SQLite talpykla su TTL ir *offline* režimas
Duomenys saugomi vietinėje SQLite duomenų bazėje `meteo_cache.db` (`MeteoDbHelper`), kurią sudaro dvi lentelės:
- `places` – saugomos vietovės (`code`, `name`, `administrative_division`, `country_code`, `latitude`, `longitude`, `updated_at`). **TTL: 24 valandos** (`PLACES_TTL_MS`).
- `forecasts` – saugomos vietovių prognozės JSON formatu (`place_code`, `forecast_creation_time`, `timestamps_json`, `fetched_at`). **TTL: 1 valanda** (`FORECAST_TTL_MS`).

Veikimo logika (`MeteoRepository`):
1. Pirmiausia patikrinama lokali SQLite talpykla. Jei duomenys egzistuoja ir jų TTL dar nepasibaigęs (ir nebuvo iškviestas priverstinis atnaujinimas `forceRefresh`), duomenys iškart grąžinami iš talpyklos be tinklo užklausos.
2. Jei talpykla tuščia, pasenusi arba vartotojas paspaudė atnaujinti, siunčiama užklausa į `api.meteo.lt`, o gauti duomenys atomiškai išsaugomi SQLite bazėje.
3. **Offline / klaidos atsarginis mechanizmas (*fallback*):** jei tinklo užklausa nepavyksta (pvz., nėra interneto ryšio), bet SQLite bazėje yra anksčiau išsaugotų (kad ir pasenusių) duomenų, programėlė juos atvaizduoja ir parodo įspėjimą vartotojui su galimybe bandyti dar kartą.

---

## 5. Projekto architektūra ir pagrindinių klasių paskirtis

### Duomenų srauto schema
```text
UI (MapActivity / ForecastBottomSheetController)
  └──▶ MeteoRepository (TTL patikra, asinchroninis vykdymas)
         ├──▶ Lokali SQLite talpykla (MeteoDbHelper / meteo_cache.db)
         └──▶ Nuotolinis API (MeteoApiClient + Firebase ID Token) ──▶ api.meteo.lt
```

> **Pastaba dėl Firebase konfigūracijos:** norint sukompiliuoti ir paleisti projektą savo aplinkoje, į `app/` katalogą būtina įkelti savo Firebase projekto `google-services.json` failą (su įjungtu *Email/Password* autentifikacijos metodu).

Projektas suskirstytas į aiškius sluoksnius pakete `com.example.mapapiapp`:

### Pagrindinė aplikacija ir ekranai (`com.example.mapapiapp`)
- **`MapApiApplication`** – `Application` klasė, prieš sukuriant bet kokį `MapView` sukonfigūruojanti OSMDroid `User-Agent`, vidinius plytelių talpyklos kelius ir vienkartinį senos talpyklos išvalymą.
- **`LoginActivity`** – prisijungimo ir registracijos ekranas su įvesties laukų validacija (el. pašto formatas, min. 6 simbolių slaptažodis) ir lokalizuotu Firebase klaidų atvaizdavimu.
- **`MapActivity`** – pagrindinis žemėlapio ekranas, jungiantis OSMDroid žemėlapį, filtravimo valdiklius, klasterizavimą, Firebase sesijos stebėjimą ir prognozės lango iškvietimą.

### Duomenų sluoksnis (`com.example.mapapiapp.data`)
- **`MeteoRepository`** – koordinuoja asinchronines užklausas (`ExecutorService` su 2 gijomis), TTL tikrinimą, SQLite talpyklą, *offline* atsarginį režimą ir rezultatų grąžinimą į pagrindinę giją (`Handler`).
- **`MeteoApiClient`** – HTTP klientas (`HttpURLConnection`), bendraujantis su `https://api.meteo.lt/v1` ir prieš kiekvieną užklausą validuojantis Firebase vartotojo ID žetoną.
- **`MeteoJsonParser`** – analizuoja JSON atsakymus iš `/v1/places` bei `/v1/places/{code}/forecasts/long-term` ir konvertuoja juos į modelio objektus.
- **`MeteoDbHelper`** – `SQLiteOpenHelper` implementacija, valdanti `meteo_cache.db` schemą, tranzakcinį vietovių atnaujinimą ir prognozių saugojimą.

### Žemėlapio sluoksnis (`com.example.mapapiapp.map`)
- **`MapClusterer`** – atlieka matomos srities (*viewport*) filtravimą (su 15 % parašte sklandesniam slinkimui) ir lengvasvorį tinklelio pagrindu veikiantį žymeklių klasterizavimą (7×7 tinklelis, pilnas detalumas nuo `10.5` priartinimo arba kai vietovių ≤ 80).
- **`MarkerIconFactory`** – dinamiškai generuoja ir talpina `BitmapDrawable` piktogramas pavieniams vietovių žymekliams ir klasterių apskritimams su vietovių skaičiumi.

### Modeliai (`com.example.mapapiapp.model`)
- **`Place`** – vietovės modelis (`code`, `name`, `administrativeDivision`, `countryCode`, `latitude`, `longitude`) su normalizuoto pavadinimo talpykla paieškai.
- **`PlaceForecast`** – konkrečios vietovės prognozės rinkinys su sukūrimo laiku, gavimo laiku ir šaltinio žyma (`fromCache`).
- **`ForecastEntry`** – vienos valandos prognozės įrašas (oro ir jutiminė temperatūra, vėjo greitis, gūsiai, kryptis, debesuotumas, jūros lygio slėgis, santykinė drėgmė, krituliai, oro sąlygų kodas).

### Vartotojo sąsajos komponentai (`com.example.mapapiapp.ui`)
- **`ForecastBottomSheetController`** – valdo `BottomSheetDialog` langą, rodo esamų ir būsimų orų suvestinę, klaidų / *offline* būsenas ir atnaujinimo veiksmus.
- **`ForecastAdapter`** – `RecyclerView.Adapter`, atvaizduojantis valandinių prognozių eilutes.
- **`ForecastUiHelper`** – formatuoja UTC laiko žymas į vietinį laiką, atrenka iki 48 artimiausių įrašų ir verčia `meteo.lt` `conditionCode` reikšmes į lokalizuotus tekstus.

---

## 6. Lokalizavimo palaikymas ir Code Review patobulinimai

### Lokalizavimo palaikymas (EN / LT)
Programėlė visiškai pritaikyta dviem kalboms:
- **Anglų kalba (numatytoji):** `app/src/main/res/values/strings.xml`
- **Lietuvių kalba:** `app/src/main/res/values-lt/strings.xml`

Išversti visi prisijungimo tekstai, validacijos ir Firebase klaidų pranešimai, žemėlapio būsenos, filtrų užuominos, prognozės metrikos bei visi `api.meteo.lt` oro sąlygų kodai (`conditionCode`).

### 2 įgyvendinti Code Review patobulinimai
1. **Firebase žetono validacija su `AuthStateListener`:**
   - `MapActivity` registruoja `FirebaseAuth.AuthStateListener` (`onStart()` / `onStop()`), kuris akimirksniu reaguoja į sesijos nutraukimą ar atsijungimą ir saugiai grąžina vartotoją į `LoginActivity`.
   - Be to, `MeteoApiClient.requireAuthenticatedUser()` prieš kiekvieną tinklo užklausą patikrina ne tik `getCurrentUser() != null`, bet ir per `user.getIdToken(false)` įsitikina, kad vartotojo ID žetonas yra galiojantis ir neatšauktas serveryje.
2. **180 ms paieškos *debounce* su diakritikų normalizavimo talpykla:**
   - `MapActivity` paieškos lauke (`etSearch`) pritaikytas `180 ms` (`SEARCH_DEBOUNCE_MS`) uždelsimas per `Handler` (`searchHandler`), todėl greitai vedant tekstą žemėlapio žymekliai nėra perpiešiami po kiekvieno simbolio.
   - `Place.getNormalizedName()` vieną kartą normalizuoja vietovės pavadinimą (`Normalizer.Form.NFD`, pašalina diakritinius ženklus ir paverčia mažosiomis raidėmis su `Locale.ROOT`) bei išsaugo rezultatą objekto lauke (`normalizedName`), taip išvengiant pakartotinių reguliariųjų reiškinių ir tekstinių operacijų kiekvieno filtravimo metu.
