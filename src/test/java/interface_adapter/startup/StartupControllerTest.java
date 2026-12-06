package interface_adapter.startup;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import use_case.startup.StartupInputBoundary;
import use_case.startup.StartupInputData;

class StartupControllerTest {

    /** The calls the controller made, in order. */
    private final List<String> calls = new ArrayList<>();
    /** The controller under test, with a recording interactor. */
    private final StartupController controller = new StartupController(new StartupInputBoundary() {
        @Override
        public void execute(StartupInputData inputData) {
            calls.add("execute:" + inputData);
        }

        @Override
        public void shutdown() {
            calls.add("shutdown");
        }
    });

    @Test
    void startExecutesUseCase() {
        controller.start();
        assertEquals(List.of("execute:" + new StartupInputData()), calls);
    }

    @Test
    void shutdownCallsUseCaseShutdown() {
        controller.shutdown();
        assertEquals(List.of("shutdown"), calls);
    }
}
