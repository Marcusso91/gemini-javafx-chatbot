# Gemini Chat project review

Reviewed the uploaded Maven POM, all 11 original Java classes and both JavaFX stylesheets. The updated project adds a shared Gemini API error mapper. The class review below describes the supplied architecture and changes tested in the updated build.

## Class and dependency review

| File | Responsibility and dependencies | Test focus or review finding |
| --- | --- | --- |
| `pom.xml` | Java 17 release target, OpenJFX, Google GenAI SDK, JavaFX launch and exported runtime dependencies | Added test-scoped JUnit Jupiter, Mockito and TestFX, Surefire with explicit Mockito agent, and JaCoCo. SDK upgraded from 1.73.0 to 2.8.0. |
| `ApiConfig` | Credential and model settings from process environment and construction of the Gemini Developer API client | Default, override, precedence, blank configuration and missing credentials. |
| `AppPaths` | Windows `APPDATA` or home fallback, local paths and directory creation | Each environment scenario runs in an isolated JVM pointed at a fresh temporary directory. |
| `ChatMessage` | Sender and text record, user classification by the exact `TE` tag | Record equality, Unicode, case and empty and null boundaries. |
| `ConversationSaver` | UTF-8 chat files, title extraction, last-modified sorting, selection and deletion | Round-trip, multiline, legacy CRLF, missing/corrupt files, I/O failures, deletion boundaries and title truncation. |
| `GeminiService` | SDK chat lifecycle, streamed chunks, synchronous messages and restored conversation context | Both model configurations, SDK history roles, second-turn continuity, malformed prompts, structured errors, interruption, recovery and stream closure. |
| `GeminiApiErrors` | Typed SDK errors and user-facing Hungarian messages shared by chat and images | HTTP 400, 401, 403, 404, 429, 5xx including 529, transport errors and suppression of raw provider response text. |
| `ImageGeneratorService` | Requests IMAGE modality, extracts image data from SDK parts | First suitable inline payload, empty or absent parts, non-image payloads, invalid prompts and HTTP/transport failure. |
| `ImageGeneratorView` | Runs image requests off the FX thread, displays preview and exports PNG through ImageIO | TestFX verifies blank prompt validation. PNG chooser and full-screen preview checked by source review. |
| `Launcher` | Entry point delegating to `Main.main` | Straight delegation checked by source review. |
| `Main` | Builds the JavaFX UI and wires storage, chat streaming, Markdown, settings and image page | TestFX verifies first streamed text, copy-row visibility and re-enabled sending when the stream completes. The two CSS files are byte-for-byte identical to the upload. |
| `MarkdownRenderer` | Renders a Markdown subset to JavaFX nodes and handles copying fenced code | Headings, paragraphs, line endings, lists, quotes, rules, themes, inline styles, open and closed fences, and clipboard success and failure. |
| `UsageCounter` | Stores a local daily target and remaining send attempts | Persistence, counter clamps, midnight in the selected time zone, changed target, truncated/corrupt file, and inaccessible storage. |

## Fixed during modernization

| Finding in the original | Change |
| --- | --- |
| The key placeholder in source overrode real environment configuration and startup text referenced a variable the app did not use. | Both services use environment-backed credential resolution. A missing key produces a setup message. |
| The chat model was embedded in several code paths and reopened chat used a hand-built history only in the streaming method. | Both modes use a single configured model and the SDK chat session can be initialized with saved turns. The app closes the stream and recreates the session from the last usable history if streaming fails. |
| API errors were inferred from free-form exception text. A 429 was always presented as exhaustion of a free allowance, and other errors could include raw provider details. | The shared mapper handles typed SDK HTTP errors and shows safe messages. |
| The hardcoded 500 shown by the app looked like a provider quota although the counter was local and sending continued at zero. | The existing indicator identifies itself as a configurable local daily target and retains the original behavior at zero. |
| The streaming UI accessed a copy row that had never been attached to the label's properties. | The row is registered when the bubble is created. The first chunk renders while the row is hidden, and the row is shown on completion. |
| Opening saved chat history or deleting the selected chat could dereference a missing service after failed SDK startup. | The local history actions handle an unavailable Gemini service. |
| An image response without a candidate could raise a null pointer exception and a non-image or empty inline payload could be treated as an image. | The service handles missing candidates and selects a populated payload with a compatible MIME type. Payloads with no declared type still pass to the existing JavaFX decoder. |

## Remaining findings and recommendations

| Priority | Finding | Suggested change |
| --- | --- | --- |
| High | In `ConversationSaver`, a literal `[TE]` or `[GEMINI]` line inside an answer is parsed as a sender marker. The loader also trims leading and trailing whitespace. | Introduce a structured UTF-8 format and retain a reader for legacy text files. Add fixtures that include role-marker lines and whitespace-sensitive code. |
| High | `Main` persists an interrupted reply and its error message as a model message. On later reload the error can become part of the chat context. The app also queues a complete Markdown rerender for every text fragment. | Represent request errors separately from saved messages and coalesce JavaFX updates during streaming. |
| Medium | `ConversationSaver.getSavedChats()` leaves the `Files.list()` stream open and matches directory names ending in `.txt`. Millisecond-only filenames can collide if two conversations start within the same tick. | Use try-with-resources, filter regular files and allocate unique filenames. Harden root and null handling in file selection and deletion. |
| Medium | `UsageCounter` and conversation storage write directly to the destination and report I/O failures via standard output. Multiple app instances may overwrite the usage state. A local target change cannot reconstruct use beyond a previously exhausted target. | Write usage snapshots atomically, isolate concurrent writes and record consumed attempts independently of the local target. Surface save failures in the UI when appropriate. |
| Medium | Each image request creates an SDK client, and the service lifecycle is not tied to JavaFX shutdown. A failed new image request can leave the old image on screen with saving disabled. | Reuse the image client, close the SDK clients on shutdown and maintain consistent image-preview state on failure. |
| Low | `MarkdownRenderer` drops leading blank lines in fenced code and accepts a fence prefix with trailing text as a closing fence. `ChatMessage.isUser()` throws on a null sender. | Tighten Markdown fence handling and explicitly define how invalid message records are handled. |
| Low | The theme resets on startup despite the defined settings path. History sidebar rendering reads each file twice for the same title. | Persist the theme and reuse the extracted chat title for the button and tooltip. |
| Low | The large `Main` controller combines layout, persistence and streaming state. | Extract a controller when a future feature requires broader UI changes. Extend TestFX coverage to restored history, theme and image export. |

## Official references checked on December 9, 2026

- [Gemini 3.8 Flash model](https://aistudio.google.com/docs/models/gemini-3.8-flash)
- [Gemini 3.5 Flash-Lite model](https://aistudio.google.com/docs/models/gemini-3.5-flash-lite)
- [Gemini 3.1 Flash-Lite Image model](https://aistudio.google.com/docs/models/gemini-3.1-flash-lite-image)
- [Gemini API keys](https://aistudio.google.com/docs/api-key)
- [Google AI Studio rate limits](https://aistudio.google.com/docs/rate-limits)
- [Gemini API troubleshooting](https://aistudio.google.com/docs/troubleshooting)
- [Google GenAI Java SDK releases](https://github.com/googleapis/java-genai/releases)
