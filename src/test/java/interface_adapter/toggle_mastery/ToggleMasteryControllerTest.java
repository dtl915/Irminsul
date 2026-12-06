package interface_adapter.toggle_mastery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import use_case.toggle_mastery.ToggleMasteryInputBoundary;
import use_case.toggle_mastery.ToggleMasteryInputData;

/** Tests for {@link ToggleMasteryController}. */
class ToggleMasteryControllerTest {

    @Test
    void passesNodeIdToTheInteractor() {
        List<ToggleMasteryInputData> received = new ArrayList<>();
        ToggleMasteryInputBoundary recording = received::add;

        new ToggleMasteryController(recording).execute("c");

        assertEquals(List.of(new ToggleMasteryInputData("c")), received);
    }
}
