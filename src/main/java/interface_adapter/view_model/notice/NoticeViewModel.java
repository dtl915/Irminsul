package interface_adapter.view_model.notice;

import interface_adapter.view_model.ViewModel;

/** The view model of the notice, shared by every presenter that reports a problem not tied to one screen. */
public class NoticeViewModel extends ViewModel<NoticeViewState> {

    /** Creates the view model with an empty state. */
    public NoticeViewModel() {
        super("notice", NoticeViewState.empty());
    }
}
