import java.util.List;
import java.util.concurrent.TimeUnit;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.Stage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.util.WaitForAsyncUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(ApplicationExtension.class)
class MarkdownRendererTest {
    private VBox root;

    @Start
    void start(Stage stage) {
        root = new VBox();
        stage.setScene(new Scene(root, 640, 480));
        stage.show();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\r\n\t"})
    void nullEmptyAndWhitespaceRenderNoNodes(String markdown, FxRobot robot) {
        robot.interact(() -> assertTrue(MarkdownRenderer.render(markdown, false).getChildren().isEmpty()));
    }

    @Test
    void rendersHeadingLevelsParagraphsAndMixedLineEndings(FxRobot robot) {
        robot.interact(() -> {
            VBox rendered = MarkdownRenderer.render("# Első\r\n## Második\r### Harmadik\n\n"
                    + "Árvíztűrő\r\ntükörfúrógép\r\n\n    # literal", false);

            assertEquals(5, rendered.getChildren().size());
            for (int i = 0; i < 3; i++) {
                Text heading = parts(flowAt(rendered, i)).get(0);
                assertEquals(List.of("Első", "Második", "Harmadik").get(i), heading.getText());
                assertTrue(heading.getStyle().contains(List.of("22px", "19px", "17px").get(i)));
                assertTrue(heading.getStyle().contains("font-weight: bold"));
            }
            assertEquals("Árvíztűrő tükörfúrógép", content(flowAt(rendered, 3)));
            assertEquals("# literal", content(flowAt(rendered, 4)));
        });
    }

    @Test
    void rendersListMarkersBlockquoteAndHorizontalRule(FxRobot robot) {
        robot.interact(() -> {
            VBox rendered = MarkdownRenderer.render("- egy\n+ kettő\n* három\n"
                    + "12. tizenkettő\n13) tizenhárom\n  > idézet\n---", true);

            assertEquals(7, rendered.getChildren().size());
            var markers = List.of("•", "•", "•", "12.", "13)");
            var bodies = List.of("egy", "kettő", "három", "tizenkettő", "tizenhárom");
            for (int i = 0; i < markers.size(); i++) {
                HBox row = assertInstanceOf(HBox.class, rendered.getChildren().get(i));
                assertEquals(markers.get(i), ((Label) row.getChildren().get(0)).getText());
                assertEquals(bodies.get(i), content((TextFlow) row.getChildren().get(1)));
            }
            TextFlow quote = flowAt(rendered, 5);
            assertEquals("idézet", content(quote));
            assertTrue(quote.getStyle().contains("#343434"));
            Region rule = assertInstanceOf(Region.class, rendered.getChildren().get(6));
            assertEquals(1, rule.getPrefHeight());
        });
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void rendersInlineStylesInBothThemesAndPreservesUnclosedSyntax(boolean dark, FxRobot robot) {
        robot.interact(() -> {
            var runs = parts(flowAt(MarkdownRenderer.render(
                    "A **bold** __erős__ *italic* _dőlt_ `a < b` **unclosed", dark), 0));

            assertEquals("A bold erős italic dőlt a < b **unclosed",
                    String.join("", runs.stream().map(Text::getText).toList()));
            assertTrue(runs.get(0).getStyle().contains(dark ? "#f3f3f3" : "#191919"));
            assertTrue(runs.get(1).getStyle().contains("font-weight: bold"));
            assertTrue(runs.get(3).getStyle().contains("font-weight: bold"));
            assertTrue(runs.get(5).getStyle().contains("font-style: italic"));
            assertTrue(runs.get(7).getStyle().contains("font-style: italic"));
            assertTrue(runs.get(9).getStyle().contains("Consolas"));
        });
    }

    @Test
    void rendersBothFenceTypesAndAnUnclosedStreamingFence(FxRobot robot) {
        robot.interact(() -> {
            VBox rendered = MarkdownRenderer.render(
                    "~~~java\n  int x = 1;\n\n  int y = 2;\n~~~\n"
                            + "```\n**literal**\r\n  still streaming", false);
            VBox first = assertInstanceOf(VBox.class, rendered.getChildren().get(0));
            VBox second = assertInstanceOf(VBox.class, rendered.getChildren().get(1));

            assertEquals("java", language(first));
            assertEquals("  int x = 1;\n\n  int y = 2;", content(flowAt(first, 1)));
            assertEquals("Kód", language(second));
            assertEquals("**literal**\n  still streaming", content(flowAt(second, 1)));
        });
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void copyButtonSendsExactCodeAndOnlyConfirmsSuccess(boolean success, FxRobot robot) throws Exception {
        String code = "  System.out.println(\"Árvíz\");\n  // comments";
        robot.interact(() -> root.getChildren().setAll(
                MarkdownRenderer.render("```java\n" + code + "\n```", false)));
        Button copy = robot.lookup("Másolás").queryButton();
        robot.interact(() -> {
            Clipboard clipboard = mock(Clipboard.class);
            when(clipboard.setContent(any())).thenAnswer(call -> {
                ClipboardContent data = call.getArgument(0);
                assertEquals(code, data.getString());
                return success;
            });
            try (var systemClipboard = mockStatic(Clipboard.class)) {
                systemClipboard.when(Clipboard::getSystemClipboard).thenReturn(clipboard);
                copy.fire();
                verify(clipboard).setContent(any());
                assertEquals(success ? "✓ Másolva!" : "Másolás", copy.getText());
            }
        });
        if (success) {
            WaitForAsyncUtils.waitFor(5, TimeUnit.SECONDS, () -> WaitForAsyncUtils.asyncFx(
                    () -> copy.getText().equals("Másolás")).get());
        }
    }

    private static String language(VBox block) {
        HBox heading = (HBox) block.getChildren().get(0);
        return ((Label) heading.getChildren().get(0)).getText();
    }

    private static TextFlow flowAt(VBox box, int index) {
        return assertInstanceOf(TextFlow.class, box.getChildren().get(index));
    }

    private static List<Text> parts(TextFlow flow) {
        return flow.getChildren().stream().map(Text.class::cast).toList();
    }

    private static String content(TextFlow flow) {
        return String.join("", parts(flow).stream().map(Text::getText).toList());
    }
}
