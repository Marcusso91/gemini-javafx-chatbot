import javafx.geometry.*;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import javafx.scene.text.*;
import javafx.animation.PauseTransition;
import javafx.util.Duration;
import java.util.regex.*;

/**
 * Egyszeru, JavaFX-alapu Markdown-megjelenito a Gemini valaszaihoz.
 * Tamogatott: bekezdes, cim, felsorolas, szamozott lista, idezet,
 * felkover/dolt/inline kod, bekeretezett kodblokk es elvalaszto.
 * Nem teljes CommonMark-implementacio.
 */
public final class MarkdownRenderer {

    private static final Pattern HEADING =
            Pattern.compile("^\\s{0,3}(#{1,6})\\s+(.+)$");
    private static final Pattern BULLET =
            Pattern.compile("^\\s{0,3}[-*+]\\s+(.+)$");
    private static final Pattern NUMBERED =
            Pattern.compile("^\\s{0,3}(\\d+[.)])\\s+(.+)$");
    private static final Pattern INLINE = Pattern.compile(
            "(\\*\\*(.+?)\\*\\*|__(.+?)__|`([^`]+)`|\\*([^*\\n]+)\\*|_([^_\\n]+)_)"
    );

    private MarkdownRenderer() { }

    public static VBox render(String markdown, boolean dark) {
        VBox content = new VBox(8);
        content.setFillWidth(true);
        content.setMinWidth(0);
        content.setMaxWidth(Double.MAX_VALUE);

        if (markdown == null || markdown.isEmpty()) {
            return content;
        }

        String normalized = markdown.replace("\r\n", "\n").replace('\r', '\n');
        String[] lines = normalized.split("\n", -1);
        StringBuilder paragraph = new StringBuilder();
        StringBuilder code = new StringBuilder();
        String language = "";
        String fence = null;

        for (String line : lines) {
            String stripped = line.stripLeading();

            if (fence != null) {
                if (stripped.startsWith(fence)) {
                    content.getChildren().add(codeBlock(code.toString(), language, dark));
                    code.setLength(0);
                    fence = null;
                    language = "";
                } else {
                    if (code.length() > 0) code.append('\n');
                    code.append(line);
                }
                continue;
            }

            if (stripped.startsWith("```") || stripped.startsWith("~~~")) {
                flushParagraph(content, paragraph, dark);
                fence = stripped.substring(0, 3);
                language = stripped.substring(3).trim();
                continue;
            }

            if (line.isBlank()) {
                flushParagraph(content, paragraph, dark);
                continue;
            }

            Matcher heading = HEADING.matcher(line);
            Matcher bullet = BULLET.matcher(line);
            Matcher numbered = NUMBERED.matcher(line);

            if (heading.matches()) {
                flushParagraph(content, paragraph, dark);
                int level = heading.group(1).length();
                TextFlow title = inline(heading.group(2), dark,
                        level == 1 ? 22 : level == 2 ? 19 : 17, true);
                VBox.setMargin(title, new Insets(content.getChildren().isEmpty() ? 0 : 8, 0, 2, 0));
                content.getChildren().add(title);
            } else if (bullet.matches()) {
                flushParagraph(content, paragraph, dark);
                content.getChildren().add(listRow("•", bullet.group(1), dark));
            } else if (numbered.matches()) {
                flushParagraph(content, paragraph, dark);
                content.getChildren().add(listRow(numbered.group(1), numbered.group(2), dark));
            } else if (stripped.startsWith("> ")) {
                flushParagraph(content, paragraph, dark);
                TextFlow quote = inline(stripped.substring(2), dark, 15, false);
                quote.setStyle("-fx-background-color: " + (dark ? "#343434" : "#f0f0f0")
                        + "; -fx-padding: 9 12 9 12; -fx-border-color: "
                        + (dark ? "#777777" : "#aaaaaa")
                        + "; -fx-border-width: 0 0 0 3;");
                content.getChildren().add(quote);
            } else if (stripped.matches("(-{3,}|\\*{3,}|_{3,})")) {
                flushParagraph(content, paragraph, dark);
                Region separator = new Region();
                separator.setPrefHeight(1);
                separator.setStyle("-fx-background-color: "
                        + (dark ? "#555555" : "#cccccc") + ";");
                content.getChildren().add(separator);
            } else {
                // A Markdown sima sortoreseit a bekezdesen belul szokozze alakitjuk.
                if (paragraph.length() > 0) paragraph.append(' ');
                paragraph.append(line.trim());
            }
        }

        if (fence != null) {
            // Streaming alatt lehet, hogy a zaró ``` meg nem erkezett meg.
            content.getChildren().add(codeBlock(code.toString(), language, dark));
        }
        flushParagraph(content, paragraph, dark);
        return content;
    }

    private static void flushParagraph(VBox content, StringBuilder paragraph, boolean dark) {
        if (paragraph.length() > 0) {
            content.getChildren().add(inline(paragraph.toString(), dark, 15, false));
            paragraph.setLength(0);
        }
    }

    private static Node listRow(String marker, String body, boolean dark) {
        Label bullet = new Label(marker);
        bullet.setStyle("-fx-text-fill: " + (dark ? "#eeeeee" : "#222222")
                + "; -fx-font-size: 15px; -fx-font-weight: bold;");
        bullet.setMinWidth(18);
        TextFlow text = inline(body, dark, 15, false);
        HBox row = new HBox(6, bullet, text);
        row.setAlignment(Pos.TOP_LEFT);
        row.setMinWidth(0);
        row.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(text, Priority.ALWAYS);
        return row;
    }

    private static TextFlow inline(String input, boolean dark, int fontSize, boolean heading) {
        String color = dark ? "#f3f3f3" : "#191919";
        TextFlow flow = new TextFlow();
        flow.setLineSpacing(4);
        flow.setMinWidth(0);
        flow.setMaxWidth(Double.MAX_VALUE);

        Matcher matcher = INLINE.matcher(input);
        int last = 0;
        while (matcher.find()) {
            addText(flow, input.substring(last, matcher.start()), color, fontSize, heading, false, false);
            String value;
            boolean bold = heading;
            boolean italic = false;
            boolean code = false;
            if (matcher.group(2) != null) {
                value = matcher.group(2);
                bold = true;
            } else if (matcher.group(3) != null) {
                value = matcher.group(3);
                bold = true;
            } else if (matcher.group(4) != null) {
                value = matcher.group(4);
                code = true;
            } else if (matcher.group(5) != null) {
                value = matcher.group(5);
                italic = true;
            } else {
                value = matcher.group(6);
                italic = true;
            }
            addText(flow, value, color, fontSize, bold, italic, code);
            last = matcher.end();
        }
        addText(flow, input.substring(last), color, fontSize, heading, false, false);
        return flow;
    }

    private static void addText(TextFlow flow, String value, String color, int size,
                                boolean bold, boolean italic, boolean code) {
        if (value.isEmpty()) return;
        Text node = new Text(value);
        StringBuilder style = new StringBuilder("-fx-fill: ").append(color)
                .append("; -fx-font-size: ").append(size).append("px;");
        if (bold) style.append(" -fx-font-weight: bold;");
        if (italic) style.append(" -fx-font-style: italic;");
        if (code) style.append(" -fx-font-family: 'Consolas';");
        node.setStyle(style.toString());
        flow.getChildren().add(node);
    }

    private static Node codeBlock(String source, String language, boolean dark) {
        VBox block = new VBox(4);
        block.setMinWidth(0);
        block.setMaxWidth(Double.MAX_VALUE);
        block.setPadding(new Insets(10));
        block.setStyle("-fx-background-color: " + (dark ? "#171717" : "#d1d5db")
                + "; -fx-background-radius: 9;");

        Label languageLabel = new Label(language.isBlank() ? "Kód" : language);
        languageLabel.setStyle("-fx-text-fill: " + (dark ? "#cccccc" : "#555555")
                + "; -fx-font-size: 12px;");
        Button copyButton = new Button("Másolás");
        copyButton.setFocusTraversable(false);
        copyButton.setStyle("-fx-font-size: 11px; -fx-padding: 3 8 3 8;");
        copyButton.setOnAction(e -> {

            ClipboardContent clipboard = new ClipboardContent();
            clipboard.putString(source);

            boolean success =
                    Clipboard.getSystemClipboard().setContent(clipboard);

            if (success) {

                copyButton.setText("✓ Másolva!");

                PauseTransition pause =
                        new PauseTransition(Duration.seconds(2));

                pause.setOnFinished(event -> {
                    copyButton.setText("Másolás");
                });

                pause.play();
            }
        });
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(8, languageLabel, spacer, copyButton);
        header.setAlignment(Pos.CENTER_LEFT);

        Text codeText = new Text(source);
        codeText.setStyle("-fx-font-family: 'Consolas'; -fx-font-size: 13px; -fx-fill: "
                + (dark ? "#e6e6e6" : "#232323") + ";");
        TextFlow codeFlow = new TextFlow(codeText);
        codeFlow.setLineSpacing(3);
        codeFlow.setMinWidth(0);
        codeFlow.setMaxWidth(Double.MAX_VALUE);
        block.getChildren().addAll(header, codeFlow);
        return block;
    }
}