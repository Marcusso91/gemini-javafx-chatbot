import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.text.Text;
import javafx.stage.Stage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.util.WaitForAsyncUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(ApplicationExtension.class)
class MainStreamingUiTest {
    private final CountDownLatch finishStream = new CountDownLatch(1);
    private final CountDownLatch firstChunkQueued = new CountDownLatch(1);

    @Start
    void start(Stage stage) {
        try (var usage = mockConstruction(UsageCounter.class, (counter, context) -> {
                 when(counter.getDailyTarget()).thenReturn(500);
                 when(counter.getRemaining()).thenReturn(499);
                 when(counter.useOne()).thenReturn(499);
             });
             var conversations = mockConstruction(ConversationSaver.class);
             var gemini = mockConstruction(GeminiService.class, (service, context) ->
                     doAnswer(call -> {
                         Consumer<String> addChunk = call.getArgument(1);
                         addChunk.accept("Első");
                         firstChunkQueued.countDown();
                         if (finishStream.await(10, TimeUnit.SECONDS)) {
                             addChunk.accept(" rész");
                         }
                         return null;
                     }).when(service).sendMessageStream(eq("Tesztkérdés"), any()))) {
            new Main().start(stage);
        }
    }

    @Test
    void firstChunkAppearsDuringStreamingAndCopyButtonEnablesAfterCompletion(FxRobot robot) throws Exception {
        TextField input = robot.lookup(".text-field").queryAs(TextField.class);
        Button send = robot.lookup(".send-button").queryButton();
        robot.interact(() -> {
            input.setText("Tesztkérdés");
            send.fire();
            assertTrue(send.isDisabled());
        });

        try {
            assertTrue(firstChunkQueued.await(5, TimeUnit.SECONDS));
            WaitForAsyncUtils.waitForFxEvents();
            Button copy = robot.lookup("Másolás").queryButton();
            robot.interact(() -> {
                assertTrue(send.isDisabled());
                assertFalse(copy.getParent().isVisible());
                assertTrue(robot.lookup(node -> node instanceof Text text && text.getText().equals("Első"))
                        .tryQuery().isPresent());
            });
        } finally {
            finishStream.countDown();
        }

        WaitForAsyncUtils.waitFor(5, TimeUnit.SECONDS, () -> WaitForAsyncUtils.asyncFx(
                () -> !send.isDisabled()).get());
        assertTrue(robot.lookup(node -> node instanceof Text text && text.getText().equals("Első rész"))
                .tryQuery().isPresent());
        assertTrue(robot.lookup("Másolás").queryButton().getParent().isVisible());
    }
}
