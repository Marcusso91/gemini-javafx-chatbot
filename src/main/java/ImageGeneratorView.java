
import javafx.geometry.*;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.application.Platform;

import java.io.ByteArrayInputStream;

import javafx.stage.*;

import javax.imageio.*;
import java.awt.image.*;
import java.io.*;

import javafx.scene.*;
import javafx.scene.Cursor;

public class ImageGeneratorView extends VBox {

    private final TextArea promptField = new TextArea();
    private final Button generateButton =
            new Button("Kép generálása");
    private final Button saveButton =
            new Button("💾 Kép mentése (PNG)");
    private final ImageView imagePreview = new ImageView();
    private final Label info =
            new Label("Itt fog megjelenni a generált kép.");
    private byte[] lastGeneratedImage;

    public ImageGeneratorView() {

        super(15);
        setPadding(new Insets(20));

        Label title = new Label("Képgenerátor");
        title.setStyle(
                "-fx-font-size: 22px; -fx-font-weight: bold;"
        );

        promptField.setPromptText(
                "Írd le, milyen képet szeretnél..."
        );
        promptField.setWrapText(true);
        promptField.setPrefRowCount(4);

        imagePreview.setPreserveRatio(true);
        imagePreview.setFitWidth(500);
        imagePreview.setFitHeight(350);

        // Kattintásra megnyitjuk a képet nagy méretben
        imagePreview.setOnMouseClicked(e -> showLargeImage());

        // Az API-t később kötjük be
        generateButton.setOnAction(e -> generateImage());
        saveButton.setDisable(true);

        saveButton.setOnAction(e -> saveImage());

        getChildren().addAll(
                title,
                promptField,
                generateButton,
                imagePreview,
                saveButton,
                info
        );
    }

    private void generateImage() {

        String prompt = promptField.getText().trim();

        if (prompt.isEmpty()) {
            info.setText("Először írj be egy képleírást!");
            return;
        }

        generateButton.setDisable(true);

// Új generálás kezdetén a régi kép mentését letiltjuk
        saveButton.setDisable(true);
        lastGeneratedImage = null;

        info.setText("Kép generálása folyamatban...");

        Thread thread = new Thread(() -> {

            try {
                ImageGeneratorService service =
                        new ImageGeneratorService();

                byte[] imageBytes = service.generateImage(prompt);

                Platform.runLater(() -> {

                    Image image = new Image(
                            new ByteArrayInputStream(imageBytes)
                    );

                    if (image.isError()) {
                        info.setText("Nem sikerült megjeleníteni a képet.");
                    } else {
                        lastGeneratedImage = imageBytes;
                        imagePreview.setImage(image);
                        imagePreview.setCursor(Cursor.HAND);
                        info.setText("A kép elkészült! Kattints rá a nagyításhoz.");
                        saveButton.setDisable(false);
                    }

                    generateButton.setDisable(false);

                });

            } catch (Exception exception) {

                Platform.runLater(() -> {

                    info.setText(
                            "Hiba: " + exception.getMessage()
                    );

                    generateButton.setDisable(false);
                });
            }
        });

        thread.setDaemon(true);
        thread.start();
    }


    private void saveImage() {

        if (lastGeneratedImage == null) {
            info.setText("Még nincs menthető kép!");
            return;
        }

        FileChooser fileChooser = new FileChooser();

        fileChooser.setTitle("Kép mentése");

        fileChooser.setInitialFileName("gemini-kep.png");

        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "PNG képek (*.png)",
                        "*.png"
                )
        );

        File file = fileChooser.showSaveDialog(
                saveButton.getScene().getWindow()
        );

        // Ha a felhasználó a Mégse gombra kattint
        if (file == null) {
            return;
        }

        try {

            BufferedImage image = ImageIO.read(
                    new ByteArrayInputStream(lastGeneratedImage)
            );

            if (image == null) {
                throw new IOException("Nem támogatott képformátum.");
            }

            boolean saved = ImageIO.write(
                    image,
                    "png",
                    file
            );

            if (!saved) {
                throw new IOException("Nem sikerült PNG-be menteni.");
            }

            info.setText("✓ Kép sikeresen elmentve!");

        } catch (IOException e) {

            info.setText("Mentési hiba: " + e.getMessage());
        }
    }

    private void showLargeImage() {

        // Ha még nincs kép, nem nyitunk új ablakot
        if (imagePreview.getImage() == null) {
            return;
        }

        // Ugyanazt a képet jelenítjük meg nagy méretben
        ImageView largeImage = new ImageView(
                imagePreview.getImage()
        );

        largeImage.setPreserveRatio(true);
        largeImage.setSmooth(true);

        // Sötét háttér
        StackPane root = new StackPane(largeImage);
        root.setStyle("-fx-background-color: #202020;");

        // A kép alkalmazkodik az ablak méretéhez
        largeImage.fitWidthProperty().bind(
                root.widthProperty().subtract(30)
        );

        largeImage.fitHeightProperty().bind(
                root.heightProperty().subtract(30)
        );

        Scene scene = new Scene(root, 1000, 700);

        Stage imageWindow = new Stage();

        imageWindow.setTitle("Gemini Chat - Kép megtekintése");
        imageWindow.setScene(scene);

        // A nagyítóablak maximalizálva nyílik meg
        imageWindow.setMaximized(true);

        imageWindow.show();
    }

}
