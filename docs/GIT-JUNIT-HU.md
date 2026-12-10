# Git, JUnit és CI a Gemini Chatbot példáján

## Git a saját projektedben

A Git a helyi módosításaid történetét tárolja. A GitHub az a távoli hely, ahová a kiválasztott commitokat feltöltöd. A klónozás után a távoli repó rövid neve általában `origin`.

| Parancs | Mit csinál |
| --- | --- |
| `git clone URL` | Létrehozza a repó helyi példányát forrásfájlokkal és Git-előzményekkel. |
| `git pull --ff-only origin main` | A helyi `main` ágat az `origin/main` felé frissíti, ha ez egyesítő commit nélkül lehetséges. |
| `git switch -c tanulas/junit` | Új helyi ágat készít az aktuális commitból, majd átvált rá. |
| `git status` és `git diff` | Megmutatja, melyik ágon vagy, és milyen munkafájlváltozások várnak előkészítésre. |
| `git add fájl` és `git commit -m "üzenet"` | Kijelöli a fájlt a következő rögzítéshez, majd elkészíti a helyi commitot. |
| `git push -u origin tanulas/junit` | Feltölti a gyakorló ágat, és hozzárendeli a távoli ágat a helyihez. |

### Első gyakorlat

1. Nyisd meg a projekt mappáját az IntelliJ **Terminal** paneljén. Ha még nincs példányod, először klónozd.

   ```powershell
   git clone https://github.com/Marcusso91/gemini-javafx-chatbot.git
   cd gemini-javafx-chatbot
   ```

2. Ha a Windowsos javításokkal gyakorolnál, indíts róluk saját ágat.

   ```powershell
   git fetch origin
   git switch -c tanulas/junit origin/windows-verification
   ```

3. A `src/test/java/ConversationSaverTest.java` fájlban keresd meg a `flattensWindowsLineBreaksBeforeApplyingTitleLengthLimit` tesztet. Változtasd meg ideiglenesen a várt cím utolsó betűjét, és futtasd a tesztet. Nézd meg az IntelliJ-ben az **expected** és **actual** értékeket, majd állítsd vissza a helyes elvárást.
4. Gyakorló commitnak adj a teszt fölé egy magyarázó megjegyzést arról, miért számít az egyetlen szóköz a 28 karakteres határnál. Futtasd a projekt tesztjeit a `mvn clean test` paranccsal vagy az IntelliJ Maven paneljéről, majd ellenőrizd és rögzítsd a változást.

   ```powershell
   git status
   git diff
   git add src/test/java/ConversationSaverTest.java
   git diff --cached
   git commit -m "Explain the Windows chat title regression test"
   git push -u origin tanulas/junit
   ```

5. GitHubon az **Actions** fül alatt nézd meg a gyakorló ágon indult futást. A pull request a változtatás áttekintésére szolgál. A gyakorló branch a `main` ágtól külön él.

## JUnit 5 a projektben

| Eszköz | Szerepe | Példa |
| --- | --- | --- |
| `@Test` | Egy tesztmetódust jelöl. | `ConversationSaverTest` ellenőrzi, hogy a mentett cím ékezetei megmaradnak. |
| `@BeforeEach` | Minden teszt előtt lefut. | A `ConversationSaverTest` minden esethez új mentőt és könyvtárat készít. |
| `@TempDir` | Ideiglenes tesztkönyvtárat biztosít és takarít fel. | A beszélgetésmentés és az alkalmazásútvonalak tesztjei ezt használják. |
| `@ParameterizedTest`, `@ValueSource`, `@NullAndEmptySource` | Ugyanazt a tesztet több bemenettel futtatják. | A `GeminiServiceTest` üres, szóközös és null üzeneteket is ellenőriz. |
| `@ExtendWith` | JUnit-kiegészítőt kapcsol az osztályhoz. | A Mockito adja a `@Mock` objektumokat, a TestFX indítja a JavaFX tesztablakot. |

Az `assertEquals(várt, tényleges)` egyezést vizsgál. Az `assertTrue` és az `assertFalse` feltételt ellenőriz. Az `assertThrows` azt vizsgálja, hogy a megadott kód valóban a várt típusú kivételt dobja.

A Windows-cím regressziós tesztje CRLF sortörést ír a mentett beszélgetésbe, majd az ékezetes karaktereket is tartalmazó, egysoros címet ellenőrzi.

```java
Path file = chats.resolve("multiline-title.txt");
Files.writeString(file, "[TE]\r\n" + "á".repeat(26) + "\r\nő");
assertEquals("á".repeat(26) + " ő", saver.getChatTitle(file));
```

A cím pontosan 28 karakter. Ha a Windows sortörésből egy fölösleges karakter maradna benne, a cím a határ fölé kerülne és rövidülne.

## Mockito és függőségek szimulálása

A `GeminiService` tesztelhető konstruktora átvesz egy `Chats` objektumot. A `GeminiServiceTest` ehhez `@Mock` objektumot ad. A `when(...).thenReturn(...)` előírja a választ, a `thenThrow(...)` hibát szimulál, a `verify(...)` a megtörtént hívásokat ellenőrzi. Az alábbi elvárás az üres bemenetek tesztjéből való.

```java
verifyNoInteractions(chat, stream);
```

Ez azt garantálja, hogy a bemenet ellenőrzése már a Gemini SDK meghívása előtt megállítja a küldést. A `GeminiSdkHistoryTest` ezzel szemben a valódi SDK saját streamfeldolgozását futtatja, memóriában felépített válasszal. A teszt ellenőrzi, hogy a második kérés megkapja a korábbi fordulókat.

## JaCoCo és GitHub Actions

- **Sorfedettség.** A lefuttatott végrehajtható sorok aránya. A JaCoCo HTML-jében kinyithatod például a `GeminiService` osztályt és ránézhetsz az üres üzenet ágára.
- **Elágazásfedettség.** A döntési utak lefutásának aránya. Az `if (message == null || message.isBlank())` teszteléséhez null, üres és érvényes szöveget is érdemes kipróbálni. A magas lefedettség azt mutatja, mi futott le. A helyes eredményt a teszt állításai ellenőrzik.
- **Folyamatos integráció.** A `.github/workflows/maven.yml` pushra és pull requestre indít tesztet. A mátrix külön Linux és Windows feladatot futtat Java 17-tel. Mindkettő a `mvn clean test` parancsot használja, majd felteszi a saját Surefire és JaCoCo jelentéseit az adott futáshoz.
- **Eredmény olvasása.** GitHubon nyisd meg az **Actions** fület, válaszd ki a megfelelő commit futását, majd a Windows vagy Linux feladatot. A Maven lépés végén a `Tests run` sor összesíti az eredményeket. Az **Artifacts** szakaszban megtalálod a letölthető jelentéseket.

[JUnit útmutató](https://junit.org/junit5/docs/current/user-guide/) · [Mockito dokumentáció](https://site.mockito.org/) · [JaCoCo számlálók](https://www.jacoco.org/jacoco/trunk/doc/counters.html)
