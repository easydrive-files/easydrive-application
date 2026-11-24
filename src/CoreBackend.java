//====================[Imports]====================
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.concurrent.TimeUnit;
//==================================================

public final class CoreBackend {
    private final Path projectDirectory;
    private final Path coreScript;
    private final String pythonExecutable;
    private final Duration mountTimeout;
    private final Predicate<String> driveIsReady;
    private final Map<String, Process> processes = new ConcurrentHashMap<>();
    private final Set<String> pendingMounts = ConcurrentHashMap.newKeySet();
    private final Map<String, Path> mountSessions = new ConcurrentHashMap<>();
    private final Set<String> pendingUnmounts = ConcurrentHashMap.newKeySet();

    public CoreBackend(Path projectDirectory) {
        this(projectDirectory,
            Path.of(System.getProperty("easydrive.core", "../python-and-scripting/core.py")),
            System.getProperty("easydrive.python", "python"),
            Duration.ofSeconds(Long.getLong("easydrive.mountTimeoutSeconds", 300L)),
            letter -> Files.isDirectory(Path.of(letter + ":\\")));
    }

    CoreBackend(Path projectDirectory, Path coreScript, String pythonExecutable,
            Duration mountTimeout, Predicate<String> driveIsReady) {
        this.projectDirectory = projectDirectory.toAbsolutePath().normalize();
        this.coreScript = (coreScript.isAbsolute() ? coreScript
            : this.projectDirectory.resolve(coreScript)).normalize();
        this.pythonExecutable = pythonExecutable;
        this.mountTimeout = mountTimeout;
        this.driveIsReady = driveIsReady;
        if (mountTimeout.isNegative() || mountTimeout.isZero()) {
            throw new IllegalArgumentException("Mount timeout must be positive.");
        }
    }

    //Check before overwriting the shared backend configuration files
    public void checkCanStart(String letter) throws IOException {
        validateLetter(letter);
        if (!Files.isDirectory(projectDirectory)) {
            throw new IOException("Project directory not found: " + projectDirectory);
        }
        if (!Files.isRegularFile(coreScript)) {
            throw new IOException("core.py not found: " + coreScript);
        }

        if (pendingMounts.contains(letter)) {
            throw new IOException("A backend mount request is still starting for "
                + letter + ":. Check core-" + letter + ".log before retrying.");
        }
        if (driveIsReady.test(letter)) {
            throw new IOException("Drive " + letter
                + ": is already in use. Please pick a different drive letter.");
        }
        Process previous = processes.get(letter);
        if (previous != null && previous.isAlive()) {
            throw new IOException("A backend process is already running for " + letter + ":.");
        }
    }

    public Path mount(Path config, Path letterConfig, String letter,
        Consumer<String> status) throws IOException {
        return mount(config, letterConfig, letter, status, () -> {});
    }

    // The timeout releases the foreground UI, not ownership of the mount.
    // Keep this worker monitoring until Python fails or the drive appears.
    public Path mount(Path config, Path letterConfig, String letter,
        Consumer<String> status, Runnable takingLonger) throws IOException {
        synchronized (this) {
            checkCanStart(letter);
            pendingMounts.add(letter);
        }
        try {
            return startMount(config, letterConfig, letter, status, takingLonger);
        } finally {
            pendingMounts.remove(letter);
        }
    }

    private Path startMount(Path config, Path letterConfig, String letter,
        Consumer<String> status, Runnable takingLonger) throws IOException {
        Path configPath = config.toAbsolutePath().normalize();
        Path letterPath = letterConfig.toAbsolutePath().normalize();
        if (!Files.isRegularFile(configPath) || !Files.isRegularFile(letterPath)) {
            throw new IOException("Both configuration files must exist before starting Python.");
        }
        if (!letter.equals(Files.readString(letterPath).trim())) {
            throw new IOException("driveLetter.conf does not match the selected letter.");
        }

        Path sessions = projectDirectory.resolve("mount-sessions");
        Files.createDirectories(sessions);

        Path session = Files.createTempDirectory(sessions, letter + "-");
        Path sessionConfig = session.resolve("mount-config.conf");
        Path sessionLetter = session.resolve("driveLetter.conf");

        Files.copy(configPath, sessionConfig);
        Files.copy(letterPath, sessionLetter);

        Path log = projectDirectory.resolve("core-" + letter + ".log");
        List<String> command = new ArrayList<>();
        command.add(pythonExecutable);
        command.add("-u");
        command.add(coreScript.toString());
        command.add(sessionConfig.toString());
        command.add(sessionLetter.toString());

        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(projectDirectory.toFile());
        builder.redirectErrorStream(true);
        builder.redirectOutput(log.toFile());
        builder.environment().put("PYTHONUTF8", "1");

        status.accept("Starting Python backend...");
        Process process;
        try {
            process = builder.start();
        } catch (IOException exception) {
            throw new IOException("Could not start Python executable \""
                + pythonExecutable + "\". " + exception.getMessage(), exception);
        }
        mountSessions.put(letter, session);
        processes.put(letter, process);
        status.accept("Running core.py; waiting for " + letter + ":\\. Log: " + log.getFileName());
        long started = System.nanoTime();
        boolean delayReported = false;

        while (true) {
            if (!process.isAlive() && process.exitValue() != 0) {
                processes.remove(letter, process);
                mountSessions.remove(letter, session);
                throw new IOException("core.py exited with code " + process.exitValue()
                    + ". " + mountFailureDetails(log) + "See " + log);
            }
            // Until Python launches rclone, an appearing drive may belong to
            // another application. Let the backend's final letter check finish.
            if (Files.isRegularFile(session.resolve("mount-control.json"))
                    && driveIsReady.test(letter)) {
                status.accept("Drive " + letter + ":\\ is available.");
                return log;
            }
            if (!process.isAlive()) {
                processes.remove(letter, process);
                mountSessions.remove(letter, session);

                throw new IOException(
                    "core.py exited before drive " + letter
                    + ": became available. See " + log
                );
            }
            if (!delayReported && System.nanoTime() - started >= mountTimeout.toNanos()) {
                delayReported = true;
                status.accept("Drive " + letter
                    + ": is taking longer than expected; still waiting. "
                    + "You can mount another drive letter. Log: " + log.getFileName());
                takingLonger.run();
            }
            try {
                Thread.sleep(200);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IOException("Stopped waiting for the mount. The backend was not terminated. See "
                    + log, exception);
            }
        }
    }

    public boolean canUnmount(String letter) {
    if (letter == null || !letter.matches("[A-Z]")
            || pendingMounts.contains(letter)
            || pendingUnmounts.contains(letter)) {
        return false;
    }

    Process process = processes.get(letter);
    Path session = mountSessions.get(letter);

    return process != null
        && process.isAlive()
        && session != null
        && Files.isRegularFile(session.resolve("mount-control.json"));
}

    public void unmount(String letter, Consumer<String> status)
            throws IOException {

        validateLetter(letter);

        if (!canUnmount(letter) || !pendingUnmounts.add(letter)) {
            throw new IOException(
                "Drive " + letter
                + ": is not an available EasyDrive mount from this app session."
            );
        }

        Process process = processes.get(letter);
        Path session = mountSessions.get(letter);

        try {
            Path helper = coreScript.getParent().resolve("runtime.py");

            if (!Files.isRegularFile(helper)) {
                throw new IOException("runtime.py not found: " + helper);
            }

            Path log = projectDirectory.resolve("unmount-" + letter + ".log");

            ProcessBuilder builder = new ProcessBuilder(
                pythonExecutable,
                "-u",
                helper.toString(),
                "unmount",
                session.resolve("mount-control.json").toString()
            );

            builder.directory(projectDirectory.toFile());
            builder.environment().put("PYTHONUTF8", "1");
            builder.redirectErrorStream(true);
            builder.redirectOutput(log.toFile());

            status.accept("Checking pending uploads for " + letter + ":...");

            Process request = builder.start();

            if (!request.waitFor(25, TimeUnit.SECONDS)) {
                // Stops only the control helper, not the mounted drive.
                request.destroy();
                throw new IOException(
                    "Unmount request timed out. See " + log
                );
            }

            if (request.exitValue() != 0) {
                String details = Files.readString(log).trim();

                if (details.length() > 2000) {
                    details = details.substring(0, 2000);
                }

                throw new IOException(
                    details.isEmpty()
                        ? "Unmount failed. See " + log
                        : details
                );
            }

            status.accept(
                "Waiting for drive " + letter + ": to disappear..."
            );

            long deadline =
                System.nanoTime() + Duration.ofSeconds(20).toNanos();

            while (process.isAlive() || driveIsReady.test(letter)) {
                if (System.nanoTime() >= deadline) {
                    throw new IOException(
                        "Shutdown was requested, but drive " + letter
                        + ": or its backend is still present. "
                        + "Refresh and check " + log
                    );
                }

                Thread.sleep(200);
            }

            processes.remove(letter, process);
            mountSessions.remove(letter, session);
            pendingMounts.remove(letter);

            status.accept("Drive " + letter + ": was unmounted.");

        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();

            throw new IOException(
                "Stopped waiting for unmount; refresh the drive list.",
                error
            );

        } finally {
            pendingUnmounts.remove(letter);
        }
    }

    private static void validateLetter(String letter) throws IOException {
        if (letter == null || !letter.matches("[A-Z]")) {
            throw new IOException("Select a drive letter from A to Z.");
        }
    }

    private static String mountFailureDetails(Path log) {
        // Read only the tail, since verbose rclone logs can grow large. The
        // CLI's final error is suitable for display; retain raw diagnostics in the log.
        try (SeekableByteChannel channel = Files.newByteChannel(log)) {
            channel.position(Math.max(0, channel.size() - 4096));
            ByteBuffer bytes = ByteBuffer.allocate(4096);
            while (bytes.hasRemaining() && channel.read(bytes) > 0) {
                // Fill the bounded tail buffer.
            }
            bytes.flip();
            String tail = StandardCharsets.UTF_8.decode(bytes).toString();
            int start = tail.lastIndexOf("Mount failed: ");
            if (start >= 0) {
                String message = tail.substring(start).lines().findFirst().orElse("");
                return message.substring(0, Math.min(message.length(), 1000)) + " ";
            }
        } catch (IOException ignored) {
            // Preserve the original exit status if the log cannot be read.
        }
        return "";
    }
}
