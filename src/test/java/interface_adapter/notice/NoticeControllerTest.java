package interface_adapter.notice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import interface_adapter.view_model.notice.NoticeViewModel;
import interface_adapter.view_model.notice.NoticeViewState;

/** Tests for {@link NoticeController}. */
class NoticeControllerTest {

    /** Dismissing a missing-settings notice clears it and tells the listeners. */
    @Test
    void dismissClearsTheNotice() {
        NoticeViewModel noticeVm = new NoticeViewModel();
        noticeVm.setState(NoticeViewState.empty().withMissingSettings());
        List<Object> heard = new ArrayList<>();
        noticeVm.addPropertyChangeListener(e -> heard.add(e.getNewValue()));

        new NoticeController(noticeVm).dismiss();

        assertEquals(NoticeViewState.empty(), noticeVm.getState());
        assertEquals(List.of(NoticeViewState.empty()), heard);
    }

    /** Reporting an error shows it without offering the settings. */
    @Test
    void reportShowsTheMessage() {
        NoticeViewModel noticeVm = new NoticeViewModel();

        new NoticeController(noticeVm).report("Something went wrong.");

        assertEquals(new NoticeViewState("Something went wrong.", false), noticeVm.getState());
    }
}
