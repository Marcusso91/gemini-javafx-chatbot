# Gemini JavaFX Chatbot

A Java 17 desktop application for chatting with Google Gemini, continuing saved conversations, and generating images. The JavaFX interface displays streamed chat responses with Markdown formatting and supports light and dark themes.

## Features

- Stream Gemini responses as they arrive, with a copy control after completion.
- Save conversations locally, reopen them with their context, and delete them from the history sidebar.
- Render Markdown headings, lists, and fenced code in chat.
- Generate images, preview them and export them as PNG files.
- Select the chat model and set a local daily message target through environment variables.

## Technology and architecture

The project uses Java 17, JavaFX 17.0.2, Google GenAI Java SDK 2.8.0 and Maven. JUnit 5, Mockito and TestFX exercise the application through Maven Surefire. JaCoCo records coverage.

| Area | Main classes |
| --- | --- |
| JavaFX interface and entry point | `Main`, `Launcher`, `ImageGeneratorView`, `MarkdownRenderer` |
| Gemini integration and configuration | `GeminiService`, `ImageGeneratorService`, `ApiConfig`, `GeminiApiErrors` |
| Local persistence and data | `ConversationSaver`, `UsageCounter`, `AppPaths`, `ChatMessage` |

Application code and CSS are in `src/main/java` and `src/main/resources`. Automated tests are in `src/test/java`.

## Installation and execution

Install a JDK 17 distribution and Apache Maven 3.9.9 or newer. Confirm that `mvn -version` reports Java 17, then clone the repository or extract the source and open its root directory.

For API-backed features, set one Gemini API key variable in the environment of the application process. In IntelliJ IDEA, open `pom.xml` as a Maven project, select JDK 17, and set the variable under **Environment variables** in the `Launcher` run configuration. Keep the key in local configuration.

| Environment variable | Purpose | Default |
| --- | --- | --- |
| `GOOGLE_API_KEY` or `GEMINI_API_KEY` | Gemini Developer API authentication. If both have a value, `GOOGLE_API_KEY` takes precedence. | Supply locally |
| `GEMINI_CHAT_MODEL` | Chat model for new and resumed conversations. Set `gemini-3.5-flash-lite` to use Flash-Lite. | `gemini-3.8-flash` |
| `GEMINI_LOCAL_DAILY_TARGET` | Positive integer for the local daily chat indicator | `500` |

The image feature uses `gemini-3.1-flash-lite-image`. Model access and provider quotas depend on the Gemini project. [Google AI Studio rate limits](https://aistudio.google.com/docs/rate-limits)

Run the application from the project root after setting the key. Maven can also build the project without a key.

```shell
mvn javafx:run
mvn clean package
```

## Automated testing and coverage

```shell
mvn clean test
```

The test suite mocks Gemini API requests. One integration test drives the real SDK's chat and streaming logic with an in-memory server-sent event response. TestFX runs JavaFX checks headlessly on Linux via Monocle. File-based tests use temporary directories.

The verified Java 17 and Linux baseline recorded **105 passed, 0 failed, 0 errors and 0 skipped**. This run verified the mocked integration and the covered UI flows. Live Gemini calls and Windows JavaFX were outside the run.

| JaCoCo scope | Line coverage | Branch coverage |
| --- | ---: | ---: |
| Seven application classes in the original test scope | 99.0% | 94.5% |
| Original scope plus API configuration and error handling | 98.1% | 95.2% |
| All 12 production classes | 74.1% | 70.3% |

Surefire results are generated under `target/surefire-reports/`. Open `target/site/jacoco/index.html` for line-level coverage. GitHub Actions runs the same test command on pushes and pull requests, then uploads both output directories as workflow artifacts. The CI job uses no Gemini credentials.

- [Verified test execution and coverage](verification/TEST-REPORT.md)
- [JaCoCo class counters from the verified run](verification/jacoco.csv)
- [Project review and development recommendations](PROJECT-REVIEW.md)

## Known limitations

- The daily counter tracks local chat send attempts and resets at local midnight. Gemini enforces its own project quotas.
- Conversations are stored as plaintext under `GeminiChat/chats` in the Windows `APPDATA` directory or the user's home directory. A literal sender tag in a message can be misread by the legacy format.
- The Markdown renderer supports a subset of Markdown. The native PNG save dialog and the full-screen image viewer have limited automated coverage.

## Hungarian guides

- [IntelliJ IDEA and Windows setup](docs/INTELLIJ-WINDOWS-HU.md)
- [Learning Git, JUnit, Mockito and CI with this project](docs/GIT-JUNIT-HU.md)
