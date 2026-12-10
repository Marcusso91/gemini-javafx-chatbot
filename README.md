# Gemini JavaFX Chatbot

[![Maven CI](https://github.com/Marcusso91/gemini-javafx-chatbot/actions/workflows/maven.yml/badge.svg?branch=main)](https://github.com/Marcusso91/gemini-javafx-chatbot/actions/workflows/maven.yml?query=branch%3Amain)
[![License: Apache 2.0](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](LICENSE)

A Java 17 desktop application for chatting with Google Gemini, continuing saved conversations, and generating images. The JavaFX interface displays streamed chat responses with Markdown formatting and supports light and dark themes.

## Demo

[Watch the 42-second MP4](docs/demo/gemini-javafx-demo.mp4)

![JavaFX demo showing a mocked response as it streams](docs/demo/gemini-javafx-preview.gif)

The recording uses the running JavaFX application with its original Hungarian interface and English captions. Chat replies are scripted demo data and the reopened conversations are samples. The image segment shows the matching prompt and a generated fantasy castle sample inside the JavaFX preview. A temporary demo fixture supplied the result in place of a live Gemini response. Live chat and image generation use a Gemini-enabled Google project and a locally configured API key.

## Screenshots

| Dark mode | Light mode |
| --- | --- |
| [![Dark mode with a sample chat](docs/screenshots/dark-mode.png)](docs/screenshots/dark-mode.png) | [![Light mode with a sample chat](docs/screenshots/light-mode.png)](docs/screenshots/light-mode.png) |

| Streaming response | Markdown and Java code |
| --- | --- |
| [![Mocked reply streaming into the actual chat](docs/screenshots/streaming.png)](docs/screenshots/streaming.png) | [![Formatted sample reply with a Java code block](docs/screenshots/markdown.png)](docs/screenshots/markdown.png) |

| Saved conversations | Image generator with a demo result |
| --- | --- |
| [![Sample JUnit chat reopened from local history](docs/screenshots/history.png)](docs/screenshots/history.png) | [![Actual JavaFX image preview showing a generated castle sample loaded by a demo fixture](docs/screenshots/image-interface.png)](docs/screenshots/image-interface.png) |

## Features

- Stream Gemini responses as they arrive, with a copy control after completion.
- Save conversations locally, reopen them with their context, and delete them from the history sidebar.
- Render Markdown headings, lists, and fenced code in chat.
- Generate images, preview them and export them as PNG files.
- Select the chat model and set a local daily message target through environment variables.

## Technology and architecture

The project uses Java 17, JavaFX 17.0.21, Google GenAI Java SDK 2.8.0 and Maven. JUnit 5, Mockito and TestFX exercise the application through Maven Surefire. JaCoCo records coverage.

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

The release suite contains 110 tests, including four regression tests for stream recovery and conversation storage. The release candidate passed all 110 on Linux and Windows using mocked Gemini requests. Live Gemini API communication and native Windows PNG saving have not been manually verified. The screenshots below record the earlier 106-test baseline. [Linux and Windows CI](https://github.com/Marcusso91/gemini-javafx-chatbot/actions/workflows/maven.yml)

| JaCoCo scope (local v1.0.0 RC run) | Line coverage | Branch coverage |
| --- | ---: | ---: |
| Seven application classes in the original test scope | 98.4% | 92.3% |
| All 12 production classes | 75.3% | 70.8% |

Surefire results are generated under `target/surefire-reports/`. Open `target/site/jacoco/index.html` for line-level coverage. GitHub Actions runs the same test command on pushes and pull requests, then uploads both output directories as workflow artifacts. The CI job uses no Gemini credentials.

| JUnit test results | JaCoCo coverage |
| --- | --- |
| [![Windows Surefire XML summary with 106 passed tests](docs/screenshots/junit-results.png)](docs/screenshots/junit-results.png) | [![JaCoCo report rendered from the Windows CI artifact](docs/screenshots/jacoco-coverage.png)](docs/screenshots/jacoco-coverage.png) |

- [Original baseline test report](verification/TEST-REPORT.md)
- [Original baseline JaCoCo class counters](verification/jacoco.csv)
- [Project review and development recommendations](PROJECT-REVIEW.md)

## Known limitations

- The daily counter tracks local chat send attempts and resets at local midnight. Gemini enforces its own project quotas.
- Conversations are stored as unencrypted UTF-8 files under `GeminiChat/chats` in Windows `APPDATA` or the user's home directory. The app reads legacy conversations and upgrades them when you continue them. Keep a backup before using an older release with the same history directory.
- The Markdown renderer supports a subset of Markdown. The native PNG save dialog and the full-screen image viewer have limited automated coverage.

## Hungarian guides

- [IntelliJ IDEA and Windows setup](docs/INTELLIJ-WINDOWS-HU.md)
- [Learning Git, JUnit, Mockito and CI with this project](docs/GIT-JUNIT-HU.md)

## Release and license

- [v1.0.0 release notes](docs/v1.0.0-release-notes.md)
- [Apache License 2.0](LICENSE)
- [Third-party notices and demonstration media provenance](THIRD-PARTY-NOTICES.md)

The GitHub release provides source archives. Maven downloads dependencies during the build.
