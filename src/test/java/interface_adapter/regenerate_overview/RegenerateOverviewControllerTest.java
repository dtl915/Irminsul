package interface_adapter.regenerate_overview;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import use_case.regenerate_overview.RegenerateOverviewInputData;

/** Tests that UC-4's controller passes the node id to the interactor. */
class RegenerateOverviewControllerTest {

    @Test
    void executePassesNodeIdToInteractor() {
        List<RegenerateOverviewInputData> received = new ArrayList<>();
        RegenerateOverviewController controller = new RegenerateOverviewController(received::add);

        controller.execute("n1");

        assertEquals(List.of(new RegenerateOverviewInputData("n1")), received);
    }
}
