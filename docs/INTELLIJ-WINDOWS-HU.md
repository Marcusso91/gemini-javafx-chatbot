# Gemini JavaFX Chatbot indítása Windows alatt

A projekt Java 17-et használ. Éles kipróbáláshoz GitHub-hozzáférés és egy saját Gemini API-kulcs kell. A JUnit-tesztek a kulcs beállítása előtt is futtathatók.

## 1. A privát projekt klónozása

1. Nyisd meg az IntelliJ IDEA-t. A kezdőképernyőn válaszd a **Clone Repository** gombot. Megnyitott projektből a **File ▸ New ▸ Project from Version Control** menüpontot keresd.
2. Válaszd a **Repository URL** lehetőséget, majd illeszd be a repó címét.

   ```text
   https://github.com/Marcusso91/gemini-javafx-chatbot.git
   ```

3. Válassz helyi célmappát, például `C:\Dev\gemini-javafx-chatbot`. Kattints a **Clone** gombra. A privát repóhoz azzal a GitHub-fiókkal jelentkezz be, amelyik hozzáfér. Ha az IDE kéri, nyisd meg a böngészős GitHub-hitelesítést. Az IDE GitHub-fiókjait a **Settings ▸ Version Control ▸ GitHub** alatt kezelheted.
4. Nyisd meg a projektet, és fogadd el a Maven-importálást. Ha a Maven panel nem jelenik meg, kattints jobb gombbal a `pom.xml` fájlra és válaszd az **Add as Maven Project** lehetőséget.
5. A v1.0.0 kiadási jelölt kipróbálásához nyisd meg az alsó **Terminal** panelt, és válts a külön ágra.

   ```powershell
   git fetch origin
   git switch --track origin/release/v1.0.0-rc
   ```

   Ha ez a helyi ág már létezik, használd a `git switch release/v1.0.0-rc` parancsot.

Ha az IDE nem találja a Gitet, a **Settings ▸ Version Control ▸ Git** alatt válaszd ki a Git for Windows által telepített `git.exe` fájlt. [Az IntelliJ klónozási útmutatója](https://www.jetbrains.com/help/idea/set-up-a-git-repository.html)

## 2. Java 17 és Maven beállítása

1. Nyisd meg a **File ▸ Project Structure ▸ Project** oldalt. Az **SDK** mezőben válaszd a Java 17-et. Ha még nincs telepítve, válaszd a **Download JDK** lehetőséget, a 17-es verziót és például az Eclipse Temurin kiadást.
2. A **Settings ▸ Build, Execution, Deployment ▸ Build Tools ▸ Maven** alatt válaszd a **Bundled Maven** beállítást. A **Maven ▸ Runner** oldalon a **JRE** legyen a **Project SDK (17)**. Ha külön **Importing** oldal látható, ott is a 17-es JDK-t állítsd be.
3. A jobb oldali **Maven** eszközablakban kattints a **Reload All Maven Projects** gombra. A `pom.xml` alapján a Maven letölti az operációs rendszerhez tartozó JavaFX-könyvtárakat.
4. Ha külön telepített Mavent használsz a PowerShellből, a `mvn -version` kimenetében ellenőrizd a **Java version: 17** sort. A beépített Maven az IDE eszközablakából akkor is használható, ha a PowerShell nem ismeri a `mvn` parancsot.

[A Maven beállításai IntelliJ IDEA-ban](https://www.jetbrains.com/help/idea/maven-support.html) · [OpenJFX és Maven](https://openjfx.io/openjfx-docs/)

## 3. Gemini-kulcs a Windows felhasználói környezetében

1. Nyisd meg a Google AI Studio **API Keys** oldalát, készíts vagy válassz hozzáféréssel rendelkező authorization key típusú kulcsot, és tartsd meg a saját gépeden. [Google AI Studio API-kulcsok](https://aistudio.google.com/apikey)
2. A Windows Start menüjében keresd a **Fiók környezeti változóinak szerkesztése** lehetőséget. Angol Windowson a neve **Edit environment variables for your account**.
3. A **Felhasználói változók** résznél kattints az **Új** gombra. Névnek add meg a `GOOGLE_API_KEY` értéket. A változó értéke mezőbe másold a saját kulcsodat közvetlenül a gépeden.
4. Mentsd a beállítást, zárd be az IntelliJ IDEA összes ablakát, majd indítsd újra. Az új folyamatok öröklik az új környezeti változót. A projekt a `GEMINI_API_KEY` nevet is elfogadja. Ha mindkettőnek van értéke, a `GOOGLE_API_KEY` élvez elsőbbséget.
5. A változó meglétét egy új PowerShell-ablakban az érték kiírása nélkül ellenőrizheted.

   ```powershell
   [bool]($env:GOOGLE_API_KEY -or $env:GEMINI_API_KEY)
   ```

   A `True` azt jelenti, hogy valamelyik változó be van állítva. A kulcs legyen helyi. A `pom.xml`, a Java-forrás, a GitHub és a beszélgetések kulcs nélkül maradjanak.

Az opcionális `GEMINI_CHAT_MODEL` környezeti változóval kiválaszthatod a `gemini-3.5-flash-lite` chatmodellt. Alapértelmezésben a program a `gemini-3.8-flash` modellt használja. A különálló képalkotási modell a `gemini-3.1-flash-lite-image`. [A Gemini API-kulcsok dokumentációja](https://aistudio.google.com/docs/api-key)

## 4. A grafikus alkalmazás indítása

1. Az IntelliJ **Maven** eszközablakában válaszd az **Execute Maven Goal** lehetőséget, írd be, hogy `javafx:run`, és indítsd el.
2. Telepített parancssori Maven esetén ugyanez a projekt gyökérmappájából elérhető.

   ```powershell
   mvn javafx:run
   ```

3. Az IDE-ben külön futtatási konfigurációt is létrehozhatsz. A **Run ▸ Edit Configurations ▸ + ▸ Application** alatt a **Main class** mezőbe `Launcher` kerüljön. A **JRE** legyen a Project SDK, a modul osztályútvonala pedig a Maven-projekt moduljáé. Ha az IDE közvetlen indítása JavaFX-hibát jelez, térj vissza a `javafx:run` Maven-célhoz.

[Az IntelliJ Application konfigurációja](https://www.jetbrains.com/help/idea/run-debug-configuration-java-application.html)

## 5. JUnit és JaCoCo

- **Egy teszt futtatása.** Nyisd meg például a `src/test/java/GeminiServiceTest.java` fájlt. Kattints a zöld nyílra a tesztmetódus vagy az osztály mellett, majd válaszd a **Run** lehetőséget.
- **A teljes, CI-vel megegyező futtatás.** Az IntelliJ Maven paneljén add ki a `clean test` célt. PowerShellben, külön telepített Maven esetén a megfelelő parancs `mvn clean test`.
- **JaCoCo megnyitása.** A sikeres Maven-futtatás után nyisd meg a `target/site/jacoco/index.html` fájlt böngészőben. A csomagra, az osztályra, majd a metódusokra kattintva a soronkénti lefedettséget is láthatod. A Surefire szöveges és XML-eredményei a `target/surefire-reports` mappában keletkeznek.
- **Ha egy közvetlen IDE-s teszt eltérően viselkedik.** A Maven futtatása hozzáadja a projektben beállított Mockito és JaCoCo ágenseket, ezért a teljes ellenőrzéshez a Maven `clean test` az irányadó.

[IntelliJ JUnit-futtatás](https://www.jetbrains.com/help/idea/performing-tests.html)

## 6. Mentések és kézi ellenőrzés

Az alkalmazás a régi beszélgetéseket is megnyitja, folytatáskor pedig az új formátumba írja át őket. Visszaváltás előtt mentsd el külön a `%APPDATA%\GeminiChat\chats` mappát, mert a régebbi verzió az új mentési formátumot nem olvassa. A helyi mentések titkosítás nélkül tárolódnak.

## 7. Rövid éles próba

Az alábbi lépéseket a saját Windows gépeden végezd. Az éles kérés a Google-projekted kvótáját használja. A projekt aktuális díjszabása és korlátai az AI Studióban láthatók. [Gemini API használati korlátok](https://aistudio.google.com/docs/rate-limits)

1. **Szöveg és stream.** Küldd el ezt a tesztüzenetet: „Írj három rövid mondatot a Balatonról.” Ellenőrizd, hogy a válasz a chatben megjelenik, majd újra elérhető a Küldés gomb. A szolgáltató a rövid választ akár egyetlen részletben is küldheti.
2. **Előzmény.** Ugyanott írd be: „Jegyezd meg, hogy a tesztszavam gesztenye.” Zárd be, indítsd újra az alkalmazást, válaszd ki a mentett beszélgetést, és kérdezd meg: „Mi volt az előző tesztszavam?” A mentett beszélgetések a `%APPDATA%\GeminiChat\chats` mappába kerülnek, a felhasználói könyvtár a tartalék útvonal.
3. **Képgenerálás és natív mentés.** Ha a projekted hozzáfér a képmodellhez, a Képgenerátorban kérj egy kék kerékpárt fehér háttéren. A megjelenő előnézet után nyisd meg a PNG-mentést. Próbáld ki először a **Mégse** gombot, majd ments egy ékezetes nevű tesztmappába, például `C:\Dev\Próba képek`. Nyisd meg a PNG-t a Windows képnézegetőjében.
4. **Ha hibát kapsz.** A hiányzó kulcsnál ellenőrizd a helyi beállítást és indítsd újra az IDE-t. A 403 hozzáférési problémára utalhat. A 404 esetén nézd meg a modellazonosítót és a projekt hozzáférését. A 429 esetén az AI Studio aktív projektkorlátait ellenőrizd.

A GitHub Actions automatizált tesztjeiben a Gemini-válaszokat a tesztkód szolgáltatja. Az éles hozzáférést és a natív mentőablakot ez a kézi próba ellenőrzi.
