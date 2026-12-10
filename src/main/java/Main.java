import java.util.*;
import java.nio.file.*;
import javafx.geometry.*;
import javafx.animation.*;
import javafx.scene.*;
import javafx.stage.*;
import javafx.application.*;
import javafx.scene.layout.*;
import javafx.scene.control.*;
import javafx.scene.input.*;


import javafx.util.Duration;

public class Main extends Application {

    private GeminiService geminiService;

    private VBox messagesBox;
    private VBox chatHistoryBox;
    private TextField inputField;
    private Button sendButton;
    private Button newChatButton;
    private Button scrollBottomButton;
    private UsageCounter usageCounter;
    private ConversationSaver conversationSaver;
    private Label counterLabel;
    private ProgressBar usageProgressBar;
    private boolean sidebarOpen = false;
    private Timeline sidebarAnimation;
    private ScrollPane scrollPane;
    private boolean darkMode = false;

    @Override
    public void start(Stage stage) {

        usageCounter = new UsageCounter();
        conversationSaver = new ConversationSaver();

        int remaining = usageCounter.getRemaining();
        counterLabel = new Label(
                "Helyi napi üzenetcélból hátra: "
                        + remaining
                        + " / "
                        + usageCounter.getDailyTarget()
        );

        newChatButton = new Button("+ Új beszélgetés");
        Button sidebarToggleButton = new Button("☰");
        sidebarToggleButton.getStyleClass().add("toolbar-button");
        sidebarToggleButton.setTooltip(
                new Tooltip("Beszélgetéslista megnyitása / bezárása")
        );
        Button themeButton = new Button("🌙 Sötét mód");
        themeButton.setPrefWidth(120);
        themeButton.setMinWidth(120);
        themeButton.setMaxWidth(120);

        Label titleLabel = new Label("Gemini Chat");

        HBox toolbar = new HBox();
        toolbar.setAlignment(Pos.CENTER);
        toolbar.setPadding(new Insets(10, 15, 10, 15));

        Region spacerLeft = new Region();
        Region spacerRight = new Region();

        HBox.setHgrow(spacerLeft, Priority.ALWAYS);
        HBox.setHgrow(spacerRight, Priority.ALWAYS);

        toolbar.getChildren().addAll(
                sidebarToggleButton,
                spacerLeft,
                titleLabel,
                spacerRight,
                themeButton
        );
        HBox.setMargin(sidebarToggleButton, new Insets(0, 12, 0, 0));

        HBox.setHgrow(
                counterLabel,
                Priority.ALWAYS
        );


        usageProgressBar = new ProgressBar(
                (double) remaining / usageCounter.getDailyTarget()
        );
        usageProgressBar.setMaxWidth(Double.MAX_VALUE);
        usageProgressBar.setPrefHeight(17);
        usageProgressBar.setMinHeight(17);


        messagesBox = new VBox(10);
        messagesBox.setPadding(new Insets(15));

        scrollPane = new ScrollPane(messagesBox);
        scrollPane.setFitToWidth(true);

        // Ugras a legaljara gomb
        scrollBottomButton = new Button("↓");

        scrollBottomButton.getStyleClass().add(
                "scroll-bottom-button"
        );

        scrollBottomButton.setVisible(false);
        scrollBottomButton.setManaged(true);


        scrollBottomButton.setOnAction(e -> {
            scrollPane.setVvalue(1.0);
        });

        //létrehozunk egy StackPane-t, hogy a gomb a chatfelület fölött lebegjen
        StackPane chatStack = new StackPane(
                scrollPane,
                scrollBottomButton
        );
        scrollBottomButton.setMinSize(40, 40);
        scrollBottomButton.setPrefSize(40, 40);
        scrollBottomButton.setMaxSize(40, 40);

        chatStack.setPickOnBounds(false);

        StackPane.setAlignment(
                scrollBottomButton,
                Pos.BOTTOM_CENTER
        );

        StackPane.setMargin(
                scrollBottomButton,
                new Insets(0, 0, 15, 0)
        );

        // Görgetést figyeljük
        scrollPane.vvalueProperty().addListener(
                (observable, oldValue, newValue) -> {
                    updateScrollButton();
                }
        );

        scrollPane.vmaxProperty().addListener(
                (observable, oldValue, newValue) -> {
                    updateScrollButton();
                }
        );


        inputField = new TextField();
        inputField.setPromptText("Írj egy üzenetet...");

        sendButton = new Button("Küldés");
        sendButton
                .getStyleClass()
                .add("send-button");

        toolbar.getStyleClass().add("toolbar");
        titleLabel.getStyleClass().add("toolbar-title");

        newChatButton.getStyleClass().add("sidebar-action-button");
        themeButton.getStyleClass().add("toolbar-button");

        VBox usageBox = new VBox(
                5,
                counterLabel,
                usageProgressBar
        );

        usageBox.setPadding(
                new Insets(0, 15, 5, 15)
        );

        HBox inputBox = new HBox(10, inputField, sendButton);
        inputBox.setPadding(new Insets(10));

        HBox.setHgrow(
                inputField,
                Priority.ALWAYS
        );

        inputField.setMaxWidth(
                Double.MAX_VALUE
        );

        // Oldalsáv

        Label historyTitle =
                new Label("Beszélgetések");

        historyTitle
                .getStyleClass()
                .add("history-title");

        chatHistoryBox =
                new VBox(6);

        chatHistoryBox.setPadding(
                new Insets(8)
        );

        ScrollPane historyScroll =
                new ScrollPane(chatHistoryBox);

        historyScroll.setFitToWidth(true);

        // Új beszélgetés gomb
        newChatButton.setMaxWidth(Double.MAX_VALUE);

// Képgenerátor gomb
        Button imageGeneratorButton = new Button("🖼 Képgenerátor");
        imageGeneratorButton.getStyleClass().add("sidebar-action-button");
        imageGeneratorButton.setMaxWidth(Double.MAX_VALUE);

// Egyelőre kikapcsoljuk, később aktiváljuk
        imageGeneratorButton.setDisable(false);

        imageGeneratorButton.setTooltip(
                new Tooltip("Hamarosan elérhető")
        );

// Oldalsáv elrendezése
        VBox sidebar = new VBox(
                10,
                newChatButton,
                imageGeneratorButton,
                historyTitle,
                historyScroll
        );

        sidebar.setMinWidth(0);
        sidebar.setPrefWidth(0);
        sidebar.setMaxWidth(0);
        sidebar.setClip(new javafx.scene.shape.Rectangle());

        javafx.scene.shape.Rectangle sidebarClip =
                (javafx.scene.shape.Rectangle) sidebar.getClip();

        sidebarClip.widthProperty().bind(sidebar.widthProperty());
        sidebarClip.heightProperty().bind(sidebar.heightProperty());

        sidebar
                .getStyleClass()
                .add("sidebar");

        VBox.setVgrow(
                historyScroll,
                Priority.ALWAYS
        );

        // Fő ablak

        VBox chatArea = new VBox(
                10,
                toolbar,
                usageBox,
                chatStack,
                inputBox
        );

        VBox.setVgrow(chatStack, Priority.ALWAYS);

        BorderPane root =
                new BorderPane();

        root.setLeft(sidebar);
        root.setCenter(chatArea);
        // Képgenerátor felület létrehozása
        ImageGeneratorView imageGeneratorView =
                new ImageGeneratorView();

// Vissza gomb
        Button backToChatButton =
                new Button("← Vissza a chathez");

// Képgenerátor oldal
        VBox imagePage = new VBox(
                10,
                backToChatButton,
                imageGeneratorView
        );

        imagePage.setPadding(new Insets(15));

// Képgenerátor megnyitása
        imageGeneratorButton.setOnAction(e -> {
            root.setCenter(imagePage);
        });

// Visszatérés a chathez
        backToChatButton.setOnAction(e -> {
            root.setCenter(chatArea);
        });
        sidebarToggleButton.setOnAction(e -> {

            if (sidebarAnimation != null) {
                sidebarAnimation.stop();
            }

            double targetWidth = sidebarOpen ? 0 : 210;

            sidebarAnimation = new Timeline(
                    new KeyFrame(
                            Duration.millis(250),
                            new KeyValue(
                                    sidebar.prefWidthProperty(),
                                    targetWidth,
                                    Interpolator.EASE_BOTH
                            ),
                            new KeyValue(
                                    sidebar.maxWidthProperty(),
                                    targetWidth,
                                    Interpolator.EASE_BOTH
                            )
                    )
            );

            sidebarAnimation.play();

            sidebarOpen = !sidebarOpen;
        });

        newChatButton.setOnAction(
                e -> startNewConversation()
        );

        sendButton.setOnAction(e -> sendMessage());
        inputField.setOnAction(e -> sendMessage());

        Scene scene = new Scene(root, 900, 550);

        String appStylesheet =
                getClass()
                        .getResource("/app.css")
                        .toExternalForm();

        scene.getStylesheets().add(appStylesheet);

        String darkStylesheet =
                getClass()
                        .getResource("/dark.css")
                        .toExternalForm();

        themeButton.setOnAction(e -> {

            darkMode = !darkMode;

            if (darkMode) {
                scene.getStylesheets().add(darkStylesheet);
                themeButton.setText("☀ Világos mód");
            } else {
                scene.getStylesheets().remove(darkStylesheet);
                themeButton.setText("🌙 Sötét mód");
            }

            // Gemini-válaszok újraformázása
            refreshGeminiBubbles();
        });

        stage.setTitle("Gemini Chat");
        stage.setScene(scene);

// A képernyő használható mérete (Windows tálca nélkül)
        Rectangle2D bounds = Screen.getPrimary().getVisualBounds();

// Az ablak kitölti a rendelkezésre álló területet
        stage.setX(bounds.getMinX());
        stage.setY(bounds.getMinY());
        stage.setWidth(bounds.getWidth());
        stage.setHeight(bounds.getHeight());

// Ne lehessen átméretezni
        stage.setResizable(false);

        stage.show();
        refreshChatHistory();
        try {
            geminiService = new GeminiService();
        } catch (Exception e) {
            addMessage("Hiba a Gemini indításakor: " + e.getMessage());
        }
    }

    private void updateScrollButton() {

        boolean canScroll =
                scrollPane.getVmax() > scrollPane.getVmin();

        boolean atBottom =
                scrollPane.getVvalue() >=
                        scrollPane.getVmax() - 0.01;

        scrollBottomButton.setVisible(
                canScroll && !atBottom
        );
    }

    private void scrollToBottom() {

        Platform.runLater(() -> {

            scrollPane.setVvalue(
                    scrollPane.getVmax()
            );

            updateScrollButton();
        });
    }

    private void sendMessage() {

        String message = inputField.getText().trim();

        if (message.isEmpty()) {
            return;
        }

        if (geminiService == null) {
            addMessage("Gemini nincs csatlakoztatva.");
            return;
        }

        int remaining =
                usageCounter.useOne();

        updateUsageDisplay();

        if (remaining > 0 && remaining == usageCounter.getDailyTarget() / 10) {
            addMessage("⚠ A mai helyi célból " + remaining + " üzenet maradt.");
        }

        addBubbleMessage(message, true);
        conversationSaver.saveMessage("TE", message);

        refreshChatHistory();

        inputField.clear();

        sendButton.setDisable(true);
        inputField.setDisable(true);
        newChatButton.setDisable(true);

        Label thinkingLabel = new Label("Gemini ír...");
        thinkingLabel.setStyle("-fx-font-style: italic;");
        messagesBox.getChildren().add(thinkingLabel);
        scrollToBottom();


        Thread thread = new Thread(() -> {

            final Label[] geminiBubble =
                    new Label[1];

            StringBuilder fullResponse =
                    new StringBuilder();

            try {
                boolean completed = geminiService.sendMessageStream(
                        message,
                        chunk -> {

                            // A beérkező szövegrészt csak egyszer adjuk hozzá!
                            fullResponse.append(chunk);

                            // Pillanatnyi teljes válasz
                            String currentResponse = fullResponse.toString();

                            Platform.runLater(() -> {
                                // Első szövegrész érkezett
                                if (geminiBubble[0] == null) {

                                    messagesBox.getChildren().remove(thinkingLabel);

                                    geminiBubble[0] = addBubbleMessage("", false);
                                    HBox copyRow = (HBox) geminiBubble[0]
                                            .getProperties().get("copyRow");

                                    copyRow.setVisible(false);
                                    copyRow.setManaged(false);
                                }

                                // Markdown formázás már streaming közben
                                Label bubble = geminiBubble[0];

    // Eltároljuk az eredeti Markdown-szöveget
                                bubble.setUserData(currentResponse);

                                bubble.setText("");

                                bubble.setGraphic(
                                        MarkdownRenderer.render(currentResponse, darkMode)
                                );

                                bubble.setContentDisplay(
                                        ContentDisplay.GRAPHIC_ONLY
                                );

                                scrollToBottom();
                            });
                        }
                );
                if (completed && !fullResponse.toString().isBlank()) {
                    conversationSaver.saveMessage("GEMINI", fullResponse.toString());
                }
            } catch (RuntimeException failure) {
                Platform.runLater(() -> addMessage("⚠ " + GeminiApiErrors.message(failure)));
            } finally {
                Platform.runLater(() -> {

                    // Biztonságból, ha nem érkezett chunk
                    messagesBox
                            .getChildren()
                            .remove(thinkingLabel);

                    sendButton.setDisable(false);
                    inputField.setDisable(false);
                    newChatButton.setDisable(false);
                    if (geminiBubble[0] != null) {

                        HBox copyRow = (HBox) geminiBubble[0]
                                .getProperties().get("copyRow");

                        copyRow.setManaged(true);
                        copyRow.setVisible(true);
                    }

                    inputField.requestFocus();


                    scrollToBottom();
                });
            }
        });


        thread.setDaemon(true);
        thread.start();
    }

    private void startNewConversation() {

        if (geminiService == null) {
            addMessage(
                    "Gemini nincs csatlakoztatva."
            );
            return;
        }

        // Új Gemini chat
        geminiService.newChat();

        // Új mentési fájl
        conversationSaver.startNewConversation();

        // Régi buborékok törlése
        messagesBox.getChildren().clear();

        addMessage(
                "Új beszélgetés indult."
        );
    }

    private Label addBubbleMessage(String text, boolean userMessage) {

        Label label = new Label(text);

        label.setWrapText(true);
        label.setMaxWidth(
                userMessage ? 450 : Double.MAX_VALUE
        );

        if (userMessage) {

            label.setStyle(
                    "-fx-background-color: #2F80ED;" +
                            "-fx-text-fill: white;" +
                            "-fx-background-radius: 16;" +
                            "-fx-padding: 18 20 18 20;"  +
                            "-fx-font-size: 14px;"
            );

        } else {

            if (darkMode) {
                label.setStyle(
                        "-fx-background-color: #2f2f2f;" +
                                "-fx-text-fill: #f0f0f0;" +
                                "-fx-background-radius: 16;" +
                                "-fx-padding: 18 20 18 20;" +
                                "-fx-font-size: 14px;"
                );
            } else {
                label.setStyle(
                        "-fx-background-color: #EAEAEA;" +
                                "-fx-text-fill: black;" +
                                "-fx-background-radius: 16;" +
                                "-fx-padding: 10 14 10 14;" +
                                "-fx-font-size: 14px;"
                );
            }
        }


        HBox bubbleContainer = new HBox();
        bubbleContainer.setMaxWidth(Double.MAX_VALUE);

        if (userMessage) {
            bubbleContainer.getChildren().add(label);
        }

        if (!userMessage) {

            Button copyButton = new Button("Másolás");

            copyButton.setOnAction(e -> {

                String textToCopy;

                if (label.getUserData() instanceof String markdown) {
                    textToCopy = markdown;
                } else {
                    textToCopy = label.getText();
                }

                ClipboardContent content = new ClipboardContent();
                content.putString(textToCopy);

                boolean success =
                        Clipboard.getSystemClipboard().setContent(content);

                if (success) {
                    copyButton.setText("✓ Másolva!");
                }
            });

            // A Gemini szövege és a Másolás gomb egymás alatt
            VBox answerBox = new VBox(6);
            answerBox.setFillWidth(true);
            answerBox.setMaxWidth(Double.MAX_VALUE);

// A Másolás gombot jobbra igazítjuk
            HBox copyRow = new HBox(copyButton);
            copyRow.setAlignment(Pos.CENTER_RIGHT);
            label.getProperties().put("copyRow", copyRow);

// Szöveg felül, Másolás gomb alul
            answerBox.getChildren().addAll(label, copyRow);

            HBox.setHgrow(answerBox, Priority.ALWAYS);
            bubbleContainer.getChildren().add(answerBox);
        }

        if (userMessage) {
            bubbleContainer.setAlignment(Pos.CENTER_RIGHT);
        } else {
            bubbleContainer.setAlignment(Pos.CENTER_LEFT);
        }

        messagesBox.getChildren().add(bubbleContainer);
        scrollToBottom();

        return label;
    }

    private void refreshGeminiBubbles() {

        for (javafx.scene.Node node : messagesBox.getChildren()) {
            refreshBubbleNode(node);
        }
    }

    private void refreshBubbleNode(javafx.scene.Node node) {

        if (node instanceof Label bubble
                && bubble.getUserData() instanceof String markdown) {

            String background = darkMode
                    ? "#2f2f2f"
                    : "#EAEAEA";

            String textColor = darkMode
                    ? "#f0f0f0"
                    : "#111111";

            bubble.setStyle(
                    "-fx-background-color: " + background + ";" +
                            "-fx-text-fill: " + textColor + ";" +
                            "-fx-background-radius: 16;" +
                            "-fx-padding: 14 18 14 18;"
            );

            bubble.setGraphic(
                    MarkdownRenderer.render(markdown, darkMode)
            );

            bubble.setContentDisplay(
                    ContentDisplay.GRAPHIC_ONLY
            );
        }

        // A belső VBox és HBox elemeket is átvizsgáljuk
        if (node instanceof javafx.scene.Parent parent) {

            for (javafx.scene.Node child :
                    parent.getChildrenUnmodifiable()) {

                refreshBubbleNode(child);
            }
        }
    }


    private void updateUsageDisplay() {

        int remaining =
                usageCounter.getRemaining();

        double progress =
                (double) remaining / usageCounter.getDailyTarget();

        counterLabel.setText(
                "Helyi napi üzenetcélból hátra: "
                        + remaining
                        + " / "
                        + usageCounter.getDailyTarget()
        );

        usageProgressBar.setProgress(progress);

        if (progress >= 0.75) {

            usageProgressBar.setStyle(
                    "-fx-accent: #22c55e;" +
                            "-fx-pref-height: 17;"
            );

        } else if (progress >= 0.35) {

            usageProgressBar.setStyle(
                    "-fx-accent: #facc15;" +
                            "-fx-pref-height: 17;"
            );

        } else {

            usageProgressBar.setStyle(
                    "-fx-accent: #ef4444;" +
                            "-fx-pref-height: 17;"
            );
        }
    }


    private void refreshChatHistory() {

        chatHistoryBox.getChildren().clear();

        for (Path file : conversationSaver.getSavedChats()) {

            Button chatButton = new Button(
                    conversationSaver.getChatTitle(file)
            );

            chatButton.setMinWidth(0);
            chatButton.setMaxWidth(Double.MAX_VALUE);
            chatButton.setTextOverrun(OverrunStyle.ELLIPSIS);
            chatButton.setEllipsisString("...");
            chatButton.setTooltip(
                    new Tooltip(conversationSaver.getChatTitle(file))
            );

            chatButton.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(chatButton, Priority.ALWAYS);

            chatButton.getStyleClass().add("history-button");

            chatButton.setOnAction(
                    e -> loadConversation(file)
            );

            Button deleteButton = new Button("×");
            deleteButton.setMinSize(34, 34);
            deleteButton.setPrefSize(34, 34);
            deleteButton.setMaxSize(34, 34);
            deleteButton.setMinHeight(34);
            deleteButton.setPrefHeight(34);
            deleteButton.getStyleClass().add("delete-chat-button");
            deleteButton.setTooltip(
                    new Tooltip("Beszélgetés törlése")
            );

            deleteButton.setOnAction(
                    e -> confirmDeleteConversation(file)
            );

            HBox row = new HBox(5, chatButton, deleteButton);

            row.setAlignment(Pos.CENTER_LEFT);
            row.setMaxWidth(Double.MAX_VALUE);

            HBox.setHgrow(chatButton, Priority.ALWAYS);

            chatHistoryBox.getChildren().add(row);
        }
    }

    private void confirmDeleteConversation(Path file) {

        if (sendButton.isDisabled()) {
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);

        alert.setTitle("Beszélgetés törlése");
        alert.setHeaderText("Biztosan törlöd ezt a beszélgetést?");
        alert.setContentText(
                conversationSaver.getChatTitle(file)
                        + "\n\nEz a művelet nem vonható vissza."
        );

        Optional<ButtonType> result = alert.showAndWait();

        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }

        boolean deletingCurrentChat =
                file.equals(conversationSaver.getCurrentChatFile());

        if (conversationSaver.deleteConversation(file)) {

            if (deletingCurrentChat) {
                if (geminiService != null) {
                    geminiService.newChat();
                }
                conversationSaver.startNewConversation();

                messagesBox.getChildren().clear();
                addMessage("A beszélgetés törölve.");
            }

            refreshChatHistory();
        } else {
            addMessage("Nem sikerült törölni a beszélgetést.");
        }
    }


    private void loadConversation(Path file) {

        if (sendButton.isDisabled()) {
            return;
        }

        List<ChatMessage> messages =
                conversationSaver
                        .loadConversation(file);

        messagesBox
                .getChildren()
                .clear();

        for (ChatMessage message : messages) {

            Label bubble = addBubbleMessage(
                    message.text(),
                    message.isUser()
            );

            // Csak a Gemini válaszait formázzuk
            if (!message.isUser()) {

                bubble.setUserData(message.text());

                bubble.setText("");

                bubble.setGraphic(
                        MarkdownRenderer.render(
                                message.text(),
                                darkMode
                        )
                );

                bubble.setContentDisplay(
                        ContentDisplay.GRAPHIC_ONLY
                );
            }
        }

        conversationSaver.selectConversation(file);

        // A Gemini is megkapja a régi chat előzményeit
        if (geminiService != null) {
            geminiService.loadConversationHistory(messages);
        }
        scrollToBottom();
    }

    private void addMessage(String text) {

        Label label = new Label(text);
        label.setWrapText(true);
        label.setMaxWidth(580);

        messagesBox.getChildren().add(label);

        scrollToBottom();
    }

    public static void main(String[] args) {
        launch(args);
    }
}