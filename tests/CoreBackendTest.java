import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Standalone integration checks; uses Python fixtures without rclone or cloud access. */
public final class CoreBackendTest {
    private static final String FAKE_CORE = """
        import json, pathlib, sys, time
        session = pathlib.Path(sys.argv[1]).parent
        root = session.parent.parent
        letter = pathlib.Path(sys.argv[2]).read_text().strip()
        preflight = (root / (letter + '.preflight')).exists()
        if not preflight:
            (session / 'mount-control.json').write_text(json.dumps({'letter': letter}))
        (root / (letter + '.started')).write_text('started')
        exit_file = root / (letter + '.exit')
        while not exit_file.exists():
            time.sleep(0.02)
        if exit_file.read_text() != '0':
            if preflight:
                print('Mount failed: Drive Z: is already in use. Please pick a different drive letter.', flush=True)
            else:
                print('Mount failed: Remote storage is unavailable. No drive was mounted.', flush=True)
        sys.exit(int(exit_file.read_text()))
        """;
    private static final String FAKE_UNMOUNT = """
        import json, pathlib, sys
        control = pathlib.Path(sys.argv[2])
        root = control.parent.parent.parent
        letter = json.loads(control.read_text())['letter']
        (root / (letter + '.ready')).unlink(missing_ok=True)
        (root / (letter + '.exit')).write_text('0')
        """;

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            throw new IllegalArgumentException("Usage: CoreBackendTest <python executable> <scratch directory>");
        }
        Path scratch = Path.of(args[1]).toAbsolutePath();
        Files.createDirectories(scratch);
        try (Fixture test = new Fixture(args[0], scratch)) {
            delayedSuccessAndIndependentMount(test);
        }
        for (int code : new int[] {0, 7}) {
            try (Fixture test = new Fixture(args[0], scratch)) {
                delayedFailureAndRetry(test, code);
            }
        }
        try (Fixture test = new Fixture(args[0], scratch)) {
            preparationFailureReleasesLetter(test);
        }
        try (Fixture test = new Fixture(args[0], scratch)) {
            driveLetterTakenDuringPreflight(test);
        }
        System.out.println("PASS: all CoreBackend regression checks");
    }

    private static void delayedSuccessAndIndependentMount(Fixture test) throws Exception {
        CountDownLatch delayed = new CountDownLatch(1);
        AtomicInteger notifications = new AtomicInteger();
        CompletableFuture<Path> first = test.mount("Z", () -> {
            notifications.incrementAndGet();
            delayed.countDown();
        });
        require(delayed.await(5, TimeUnit.SECONDS), "Slow mount was not reported");
        require(!first.isDone(), "Timeout stopped monitoring the pending mount");
        require(!test.backend.canUnmount("Z"), "Starting drive should not be unmountable yet");
        try {
            test.backend.checkCanStart("Z");
            throw new AssertionError("Duplicate pending mount was allowed");
        } catch (IOException expected) {
            require(expected.getMessage().contains("still starting"), "Wrong duplicate error");
        }
        test.backend.checkCanStart("Y");
        CompletableFuture<Path> second = test.mount("Y", () -> {});
        test.awaitStarted("Y");
        Files.writeString(test.root.resolve("Y.ready"), "ready");
        second.get(5, TimeUnit.SECONDS);
        require(test.backend.canUnmount("Y"), "Second drive did not become manageable");
        require(!first.isDone(), "Second drive ended the first drive's monitoring");
        test.awaitStarted("Z");
        Files.writeString(test.root.resolve("Z.ready"), "ready");
        first.get(5, TimeUnit.SECONDS);
        require(test.backend.canUnmount("Z"), "Late-ready drive cannot be unmounted");
        require(notifications.get() == 1, "Slow mount notification was repeated");
        test.backend.unmount("Z", message -> {});
        test.backend.unmount("Y", message -> {});
        require(!test.backend.canUnmount("Z"), "Unmount left stale ownership");
        test.backend.checkCanStart("Z");
        System.out.println("PASS: late success, independent mount, duplicate protection, and unmount");
    }

    private static void delayedFailureAndRetry(Fixture test, int exitCode) throws Exception {
        CountDownLatch delayed = new CountDownLatch(1);
        CompletableFuture<Path> mount = test.mount("Z", delayed::countDown);
        require(delayed.await(5, TimeUnit.SECONDS), "Slow mount was not reported");
        test.awaitStarted("Z");
        Files.writeString(test.root.resolve("Z.exit"), Integer.toString(exitCode));
        try {
            mount.get(5, TimeUnit.SECONDS);
            throw new AssertionError("Backend exit before readiness was accepted");
        } catch (java.util.concurrent.ExecutionException expected) {
            Throwable cause = expected.getCause();
            require(cause instanceof IOException, "Expected mount failure");
            require(cause.getMessage().contains(exitCode == 0
                ? "exited before drive" : "exited with code 7"), "Wrong failure message");
            if (exitCode != 0) {
                require(cause.getMessage().contains("Remote storage is unavailable. No drive was mounted."),
                    "Remote access failure reason was not passed to the UI");
            }
        }
        require(!test.backend.canUnmount("Z"), "Failed mount remains manageable");
        test.backend.checkCanStart("Z");
        Files.delete(test.root.resolve("Z.exit"));
        Files.delete(test.root.resolve("Z.started"));
        CompletableFuture<Path> retry = test.mount("Z", () -> {});
        test.awaitStarted("Z");
        Files.writeString(test.root.resolve("Z.ready"), "ready");
        retry.get(5, TimeUnit.SECONDS);
        require(test.backend.canUnmount("Z"), "Retry did not become manageable");
        test.backend.unmount("Z", message -> {});
        System.out.println("PASS: late exit " + exitCode + " releases state and allows retry");
    }

    private static void preparationFailureReleasesLetter(Fixture test) throws Exception {
        try {
            test.backend.mount(test.root.resolve("missing.conf"),
                test.root.resolve("missing-letter.conf"), "Z", message -> {});
            throw new AssertionError("Missing configuration was accepted");
        } catch (IOException expected) {
            test.backend.checkCanStart("Z");
        }
        System.out.println("PASS: preparation failure releases drive reservation");
    }

    private static void driveLetterTakenDuringPreflight(Fixture test) throws Exception {
        Files.writeString(test.root.resolve("Z.preflight"), "preflight");
        CountDownLatch delayed = new CountDownLatch(1);
        CompletableFuture<Path> mount = test.mount("Z", delayed::countDown);
        test.awaitStarted("Z");
        // Another application claims the letter while Python is checking the remote.
        Files.writeString(test.root.resolve("Z.ready"), "another application's drive");
        require(delayed.await(5, TimeUnit.SECONDS), "Foreign drive was accepted before backend checks finished");
        require(!mount.isDone(), "Foreign drive was reported as a successful mount");
        Files.writeString(test.root.resolve("Z.exit"), "1");
        try {
            mount.get(5, TimeUnit.SECONDS);
            throw new AssertionError("Taken letter was accepted");
        } catch (java.util.concurrent.ExecutionException expected) {
            require(expected.getCause() instanceof IOException, "Expected mount failure");
            require(expected.getCause().getMessage().contains("pick a different drive letter"),
                "User was not told to choose another letter");
        }
        require(!test.backend.canUnmount("Z"), "Foreign drive was treated as owned by this app");
        require(Files.exists(test.root.resolve("Z.ready")), "Foreign drive was modified");
        test.backend.checkCanStart("Y");
        Files.delete(test.root.resolve("Z.ready"));
        test.backend.checkCanStart("Z");
        System.out.println("PASS: occupied letter during preflight is rejected with a retry message");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class Fixture implements AutoCloseable {
        final Path root;
        final CoreBackend backend;
        final ExecutorService workers = Executors.newCachedThreadPool();

        Fixture(String python, Path scratch) throws IOException {
            root = Files.createTempDirectory(scratch, "mount-test-");
            Path core = root.resolve("core.py");
            Files.writeString(core, FAKE_CORE);
            Files.writeString(root.resolve("runtime.py"), FAKE_UNMOUNT);
            backend = new CoreBackend(root, core, python, Duration.ofMillis(250),
                letter -> Files.exists(root.resolve(letter + ".ready")));
        }

        CompletableFuture<Path> mount(String letter, Runnable delayed) throws IOException {
            Path config = root.resolve(letter + ".conf");
            Path letters = root.resolve(letter + "-letter.conf");
            Files.writeString(config, "[test]\ntype=s3\n");
            Files.writeString(letters, letter + "\n");
            return CompletableFuture.supplyAsync(() -> {
                try {
                    return backend.mount(config, letters, letter, message -> {}, delayed);
                } catch (IOException error) {
                    throw new CompletionException(error);
                }
            }, workers);
        }

        void awaitStarted(String letter) throws Exception {
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            while (!Files.exists(root.resolve(letter + ".started"))) {
                if (System.nanoTime() > deadline) throw new AssertionError("Fixture did not start");
                Thread.sleep(20);
            }
        }

        @Override
        public void close() throws Exception {
            // Stop only fixture processes, including any left behind by a failed assertion.
            for (String letter : new String[] {"Y", "Z"}) {
                Files.writeString(root.resolve(letter + ".exit"), "0");
                Files.deleteIfExists(root.resolve(letter + ".ready"));
            }
            workers.shutdown();
            if (!workers.awaitTermination(5, TimeUnit.SECONDS)) {
                workers.shutdownNow();
                throw new AssertionError("Fixture workers did not stop");
            }
        }
    }
}
