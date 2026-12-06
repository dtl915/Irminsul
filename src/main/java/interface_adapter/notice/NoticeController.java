package interface_adapter.notice;

import interface_adapter.view_model.notice.NoticeViewModel;
import interface_adapter.view_model.notice.NoticeViewState;

/**
 * Controller of the shared notice. Dismissing the notice, and reporting an
 * error that no use case reported, are not use cases, so this controller sets
 * the notice's view model itself, keeping views from setting view-model state
 * directly.
 */
public class NoticeController {

    /** The notice banner's view model. */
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

    /**
     * Shows a message in the notice, such as an error that escaped a use case
     * and so was never reported on its screen.
     *
     * @param message the message to show
     */
    public void report(String message) {
        NoticeViewState notice = noticeVm.getState();
        noticeVm.setState(notice.withMessage(message));
    }
}
