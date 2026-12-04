package interface_adapter.notice;

import interface_adapter.view_model.notice.NoticeViewModel;
import interface_adapter.view_model.notice.NoticeViewState;

/**
 * Controller of the shared notice. Dismissing the notice is a UI-only action:
 * no use case is involved, so this controller clears the notice's view model
 * itself, keeping views from setting view-model state directly.
 */
public class NoticeController {

    private final NoticeViewModel noticeVm;

    /**
     * Creates the controller.
     *
     * @param noticeVm the shared view model of the notice
     */
    public NoticeController(NoticeViewModel noticeVm) {
        this.noticeVm = noticeVm;
    }

    /** Clears the notice: when the user closes it, or once the settings are saved. */
    public void dismiss() {
        NoticeViewState notice = noticeVm.getState();
        noticeVm.setState(notice.cleared());
    }
}
