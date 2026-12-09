import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TextArea;
import javafx.stage.Stage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
class ImageGeneratorViewTest {
    @Start
    void start(Stage stage) {
        stage.setScene(new Scene(new ImageGeneratorView(), 640, 520));
        stage.show();
    }

    @Test
    void blankPromptShowsValidationAndLeavesSavingDisabled(FxRobot robot) {
        TextArea prompt = robot.lookup(".text-area").queryAs(TextArea.class);
        Button generate = robot.lookup("Kép generálása").queryButton();
        Button save = robot.lookup("💾 Kép mentése (PNG)").queryButton();

        robot.interact(() -> {
            assertTrue(save.isDisabled());
            prompt.setText("   ");
            generate.fire();
            assertFalse(generate.isDisabled());
            assertTrue(save.isDisabled());
        });
        assertTrue(robot.lookup("Először írj be egy képleírást!").tryQuery().isPresent());
    }
}
