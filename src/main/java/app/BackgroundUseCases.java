package app;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Consumer;

/**
 * Runs use cases off the JavaFX thread, so the window keeps responding while
 * an interactor waits for the LLM or the database. {@link #wrap} puts a
 * use case's input boundary behind a proxy: each call to a {@code void}
 * method is queued on one worker thread and the proxy returns at once; any
 * other method runs straight away on the caller's thread.
 *
 * <p>There is one worker, so use cases run one at a time in the order they
 * were asked for. Two use cases therefore never change the same topic at once.
 * Presenters run on the worker; views already hand every redraw to the JavaFX
 * thread. An exception a use case lets escape is logged and passed to the
 * handler given to the constructor, so the views can end their loading states.
 */
public final class BackgroundUseCases {

    /** The one background thread the use cases run on, in order. */
    private final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "irminsul-use-cases");
        thread.setDaemon(true);
        return thread;
    });
    /** Called with anything a use case throws that it did not handle itself. */
    private final Consumer<Throwable> onUnexpectedError;

    /**
     * Creates the worker.
     *
     * @param onUnexpectedError told of every exception a use case lets
     *                          escape; called on the worker thread
     */
    public BackgroundUseCases(Consumer<Throwable> onUnexpectedError) {
        this.onUnexpectedError = onUnexpectedError;
    }

    /**
     * Returns an input boundary whose {@code void} methods run on the worker.
     *
     * @param boundary   the input boundary's interface
     * @param interactor the interactor implementing it
     * @param <T>        the interface's type
     * @return a proxy implementing the interface
     */
    public <T> T wrap(Class<T> boundary, T interactor) {
        Object proxy = Proxy.newProxyInstance(boundary.getClassLoader(), new Class<?>[] {boundary},
                (self, method, args) -> {
                    if (method.getDeclaringClass() == Object.class || method.getReturnType() != void.class) {
                        return call(method, interactor, args);
                    }
                    submit(() -> {
                        try {
                            call(method, interactor, args);
                        } catch (Throwable e) {
                            report(e);
                        }
                    });
                    return null;
                });
        return boundary.cast(proxy);
    }

    /**
     * Runs a task on the worker once every use case asked for so far has
     * finished, so after their presenters have updated the view models. Views
     * use it to end a loading state when their request is done, whatever
     * the result.
     *
     * @param task what to run, on the worker thread
     */
    public void afterQueued(Runnable task) {
        submit(() -> {
            try {
                task.run();
            } catch (RuntimeException e) {
                report(e);
            }
        });
    }

    /**
     * Stops the worker. A use case that is running is interrupted, and those
     * still queued never run. Safe to call more than once.
     */
    public void shutdown() {
        worker.shutdownNow();
    }

    /**
     * Queues a task on the worker. Drops it silently if the worker has already been
     * shut down, since the app is closing.
     *
     * @param task what to run, on the worker thread
     */
    private void submit(Runnable task) {
        try {
            worker.execute(task);
        } catch (RejectedExecutionException e) {
            // The app is shutting down: the use case is dropped.
        }
    }

    /**
     * Logs a failure a use case let escape and passes it to the handler given to the
     * constructor. A failure in the handler itself is only printed.
     *
     * @param e what the use case threw
     */
    private void report(Throwable e) {
        System.err.println("A use case failed unexpectedly:");
        e.printStackTrace();
        try {
            onUnexpectedError.accept(e);
        } catch (RuntimeException handlerFailure) {
            System.err.println("Couldn't report the failure: " + handlerFailure.getMessage());
        }
    }

    /**
     * Calls the interactor's method, passing on what the method itself threw.
     *
     * @param method     the method to call
     * @param interactor the object to call it on
     * @param args       the arguments to pass
     * @return what the method returned
     * @throws Throwable whatever the method threw
     */
    private static Object call(Method method, Object interactor, Object[] args) throws Throwable {
        try {
            return method.invoke(interactor, args);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }
}
