# Gemini Chat test execution and coverage

Run completed December 9, 2026 on Linux with Azul OpenJDK 17.0.14 and Apache Maven 3.9.9.

```shell
mvn clean test
```

**Build successful. 105 tests discovered and executed. 105 passed, 0 failed, 0 errors, 0 skipped.**

Every Gemini API request in the suite was intercepted at the client service or SDK transport boundary. One test runs the real SDK chat history and SSE parser over an in-memory response. TestFX exercised JavaFX controls on Linux with Monocle. File tests set up temporary directories and separate JVM environments where appropriate. No actual Gemini endpoint or account access was used.

| Test class | Passed | Failed | Errors | Skipped |
| --- | ---: | ---: | ---: | ---: |
| `ApiConfigTest` | 8 | 0 | 0 | 0 |
| `AppPathsTest` | 4 | 0 | 0 | 0 |
| `ChatMessageTest` | 6 | 0 | 0 | 0 |
| `ConversationSaverTest` | 8 | 0 | 0 | 0 |
| `GeminiSdkHistoryTest` | 1 | 0 | 0 | 0 |
| `GeminiServiceTest` | 27 | 0 | 0 | 0 |
| `ImageGeneratorServiceTest` | 11 | 0 | 0 | 0 |
| `ImageGeneratorViewTest` | 1 | 0 | 0 | 0 |
| `MainStreamingUiTest` | 1 | 0 | 0 | 0 |
| `MarkdownRendererTest` | 11 | 0 | 0 | 0 |
| `UsageCounterTest` | 27 | 0 | 0 | 0 |

## JaCoCo coverage

| Scope | Lines | Branches | Instructions |
| --- | ---: | ---: | ---: |
| Seven requested classes | 99.0% (393/397) | 94.5% (155/164) | 98.4% (1502/1527) |
| Requested classes plus API configuration and error handling | 98.1% (413/421) | 95.2% (179/188) | 97.3% (1575/1619) |
| All 12 production classes | 74.1% (690/931) | 70.3% (204/290) | 76.2% (2817/3695) |

| Requested class | Lines | Branches |
| --- | ---: | ---: |
| `AppPaths` | 100.0% (12/12) | 100.0% (4/4) |
| `ChatMessage` | 100.0% (2/2) | — |
| `ConversationSaver` | 100.0% (88/88) | 100.0% (24/24) |
| `GeminiService` | 95.0% (38/40) | 100.0% (20/20) |
| `ImageGeneratorService` | 91.7% (22/24) | 100.0% (18/18) |
| `MarkdownRenderer` | 100.0% (165/165) | 89.7% (70/78) |
| `UsageCounter` | 100.0% (66/66) | 95.0% (19/20) |

The 80% target is met in the requested scope for both line and branch coverage. The all-class report includes the JavaFX UI and the launcher. The complete JaCoCo HTML site includes source-line drilldown and class counters.

## Verification boundaries

- Windows JavaFX, native image-save dialogs and the live Gemini API were outside the executed checks.
- The Maven log includes JavaFX classpath and OpenJFX effective-model warnings. The file-error messages are intentional fault-injection cases in the storage tests.
- The first development run exposed Mockito self-attachment failure in this environment. Surefire now loads the Mockito agent at JVM startup. TestFX row visibility and SDK SSE fixtures were corrected in later development runs. The totals above come from the final clean build.

See [the project review](../PROJECT-REVIEW.md) for the production changes, the bug list and future improvements.
