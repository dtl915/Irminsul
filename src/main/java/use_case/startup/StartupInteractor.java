package use_case.startup;

import java.util.List;

import use_case.exceptions.RepositoryException;
import use_case.gateway.StorageSession;
import use_case.gateway.TopicRepository;
import use_case.gateway.TopicSummary;

public class StartupInteractor implements StartupInputBoundary {

    private final StorageSession session;
    private final TopicRepository topicRepo;
    private final StartupOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param session   the instance lock
     * @param presenter told the outcome
     * @param topicRepo where the saved topics are listed from
     */
    public StartupInteractor(StorageSession session, StartupOutputBoundary presenter, TopicRepository topicRepo) {
        this.session = session;
        this.presenter = presenter;
        this.topicRepo = topicRepo;
    }

    @Override
    public void execute(StartupInputData inputData) {
        boolean acquiredSession;
        try {
            acquiredSession = session.acquireInstanceLock();
        } catch (RepositoryException e) {
            presenter.prepareFailView("Irminsul couldn't start: its data folder can't be opened");
            return;
        }

        if (!acquiredSession) {
            presenter.prepareInstanceExistView();
            return;
        }
        List<TopicSummary> summaries;
        try {
            summaries = topicRepo.listTopics();
        } catch (RepositoryException e) {
            presenter.prepareFailView("Irminsul couldn't read your saved topics");
            return;
        }

        presenter.prepareSuccessView(new StartupOutputData(summaries));

    }

    @Override
    public void shutdown() {
        try {
            session.releaseInstanceLock();
        } catch (RepositoryException e) {
            // nothing to show at exit
        }

    }
}
