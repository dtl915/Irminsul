package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class BackgroundUseCasesTest {

    /** A small input boundary: one void method and one that returns a value. */
    interface Boundary {
        void execute(String input);

        String name();
    }

    /** Every unexpected error reported. */
    private final List<Throwable> errors = new CopyOnWriteArrayList<>();
    /** Counts down when an unexpected error is reported. */
    private final CountDownLatch errorReported = new CountDownLatch(1);
    /** The runner under test. */
    private final BackgroundUseCases background = new BackgroundUseCases(error -> {
        errors.add(error);
        errorReported.countDown();
    });

    @AfterEach
    void stop() {
        background.shutdown();
    }

    @Test
    void voidMethodsRunOnTheWorkerInOrder() throws InterruptedException {
        List<String> calls = new CopyOnWriteArrayList<>();
        List<Thread> threads = new CopyOnWriteArrayList<>();
        CountDownLatch done = new CountDownLatch(2);
        Boundary wrapped = background.wrap(Boundary.class, new Boundary() {
            @Override
            public void execute(String input) {
                calls.add(input);
                threads.add(Thread.currentThread());
                done.countDown();
            }

            @Override
            public String name() {
                return "x";
            }
        });

        wrapped.execute("first");
        wrapped.execute("second");

        assertTrue(done.await(5, TimeUnit.SECONDS));
        assertEquals(List.of("first", "second"), calls);
        assertNotEquals(Thread.currentThread(), threads.get(0));
        assertSame(threads.get(0), threads.get(1));
    }

    @Test
    void afterQueuedRunsOnceEarlierUseCasesHaveFinished() throws InterruptedException {
        List<String> calls = new CopyOnWriteArrayList<>();
        CountDownLatch done = new CountDownLatch(1);
        Boundary wrapped = background.wrap(Boundary.class, new Boundary() {
            @Override
            public void execute(String input) {
                calls.add(input);
            }

            @Override
            public String name() {
                return "x";
            }
        });

        wrapped.execute("use case");
        background.afterQueued(() -> {
            calls.add("after");
            done.countDown();
        });

        assertTrue(done.await(5, TimeUnit.SECONDS));
        assertEquals(List.of("use case", "after"), calls);
    }

    @Test
    void methodsReturningAValueRunOnTheCaller() {
        Boundary wrapped = background.wrap(Boundary.class, new Boundary() {
            @Override
            public void execute(String input) {
            }

            @Override
            public String name() {
                return Thread.currentThread().getName();
            }
        });

        assertEquals(Thread.currentThread().getName(), wrapped.name());
    }

    @Test
    void anEscapedExceptionIsReported() throws InterruptedException {
        IllegalStateException failure = new IllegalStateException("boom");
        Boundary wrapped = background.wrap(Boundary.class, new Boundary() {
            @Override
            public void execute(String input) {
                throw failure;
            }

            @Override
            public String name() {
                return "x";
            }
        });

        wrapped.execute("anything");

        assertTrue(errorReported.await(5, TimeUnit.SECONDS));
        assertEquals(List.of(failure), errors);
    }

    @Test
    void callsAfterShutdownAreDropped() {
        Boundary wrapped = background.wrap(Boundary.class, new Boundary() {
            @Override
            public void execute(String input) {
                throw new AssertionError("should not run");
            }

            @Override
            public String name() {
                return "x";
            }
        });
        background.shutdown();

        wrapped.execute("late");

        assertTrue(errors.isEmpty());
    }
}
