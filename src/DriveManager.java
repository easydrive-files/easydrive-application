//====================[Imports]====================
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.filechooser.FileSystemView;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import java.util.Objects;
import java.util.Locale;
import javafx.util.Duration;

import javafx.animation.ScaleTransition;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
//==================================================

/** Drive discovery and the mounted-drive screen used by the application. */
public final class DriveManager {

    private DriveManager() {
    }

    public static ArrayList<String> getAvailableDriveLetters() throws IOException {

        //creating aray for the available drive letters
        ArrayList<String> availableLetters = new ArrayList<>();

        //adding available letters to the availableLetters array
        for (char letter = 'A'; letter <= 'Z'; letter++) {
            availableLetters.add(String.valueOf(letter));
        }

        //lists all of the drives currently on the system
        File[] roots = File.listRoots();

        //throws error if no drives can be found
        if (roots == null) {
            throw new IOException("Could not read the system drives.");
        }

        //removes any drive letters already in use on the system
        for (File root : roots) {
            String usedLetter = String.valueOf(
                Character.toUpperCase(root.getPath().charAt(0))
            );

            availableLetters.remove(usedLetter);
        }

        return availableLetters;
    }

    /** Displays mounted drives and refreshes their storage information. */
    public static class MountedDriveView extends BorderPane {

        private final VBox driveCards = new VBox(15);
        Button refreshButton = new Button("Refresh");
        private final Label status = new Label();
        private final CoreBackend coreBackend;
        private final BooleanProperty unmountInProgress = new SimpleBooleanProperty(false);
    

        public MountedDriveView(CoreBackend coreBackend) {
            this.coreBackend = Objects.requireNonNull(coreBackend);

            setPadding(new Insets(20));

            Label title = new Label("Mounted Drives");
            title.setStyle(
                "-fx-font-size: 24px;" +
                "-fx-font-weight: bold;"
            );

            styleButton(refreshButton);
            HBox header = new HBox(20, title, refreshButton);
            header.setAlignment(Pos.CENTER_LEFT);

            driveCards.setPadding(new Insets(15));

            ScrollPane scroll = new ScrollPane(driveCards);
            scroll.setFitToWidth(true);

            setTop(header);
            setCenter(scroll);
            setBottom(status);

            BorderPane.setMargin(scroll, new Insets(15, 0, 15, 0));

            refreshButton.setOnAction(event -> refresh());
        }

        public void refresh() {
            // Prevent overlapping refreshes
            if (refreshButton.isDisabled() || unmountInProgress.get()) {
                return;
            }

            refreshButton.setDisable(true);
            status.setText("Reading drives...");

            // Read drive information away from the UI thread
            Task<List<DriveInfo>> task = new Task<List<DriveInfo>>() {
                @Override
                protected List<DriveInfo> call() throws IOException {
                    File[] roots = File.listRoots();

                    if (roots == null) {
                        throw new IOException("Could not list system drives.");
                    }

                    List<DriveInfo> results = new ArrayList<>();
                    FileSystemView fileSystem =
                        FileSystemView.getFileSystemView();

                    for (File root : roots) {
                        String name = fileSystem.getSystemDisplayName(root);

                        results.add(new DriveInfo(
                            root,
                            name,
                            root.getTotalSpace(),
                            root.getFreeSpace()
                        ));
                    }

                    return results;
                }
            };

            task.setOnSucceeded(event -> {
                driveCards.getChildren().clear();

                for (DriveInfo drive : task.getValue()) {
                    driveCards.getChildren().add(createCard(drive));
                }

                status.setText(
                    task.getValue().isEmpty() ? "No drives found." : ""
                );
                refreshButton.setDisable(false);
            });

            task.setOnFailed(event -> {
                status.setText(
                    "Could not refresh drives: " +
                    task.getException().getMessage()
                );
                refreshButton.setDisable(false);
            });

            Thread worker = new Thread(task, "drive-information");
            worker.setDaemon(true);
            worker.start();
        }

        private HBox createCard(DriveInfo drive) {
            String path = drive.root.getAbsolutePath();

            String name = drive.name;
            if (name == null || name.isBlank()) {
                name = "Unnamed drive";
            }
            else
            {
                // This checks to make sure the drive name actually contains a redundant (C:)
                if (name.contains("("))
                {  
                    // This removes the redundant (C:) from the end of the drive names
                    name = name.substring(0, name.length() - 4);
                }
            }

            Label heading = new Label(path + " — " + name);
            heading.setStyle(
                "-fx-font-size: 18px;" +
                "-fx-font-weight: bold;"
            );

            Label usage = new Label();
            ProgressBar storageBar = new ProgressBar(0);
            storageBar.setMaxWidth(Double.MAX_VALUE);

            if (drive.total > 0) {
                long used = Math.max(
                    0, Math.min(drive.total, drive.total - drive.free)
                );

                storageBar.setProgress((double) used / drive.total);

                usage.setText(String.format(
                    "%.1f GB used / %.1f GB total",
                    toGiB(used),
                    toGiB(drive.total)
                ));
            } else {
                usage.setText("Storage information unavailable.");
                storageBar.setVisible(false);
                storageBar.setManaged(false);
            }

            VBox information = new VBox(8, heading, usage, storageBar);
            HBox.setHgrow(information, Priority.ALWAYS);

            HBox card = new HBox(20, information);
            card.setAlignment(Pos.CENTER_LEFT);
            card.setPadding(new Insets(20));
            card.setStyle(
                "-fx-background-color: #f4f4f4;" +
                "-fx-border-color: #cccccc;" +
                "-fx-border-radius: 8px;" +
                "-fx-background-radius: 8px;"
            );

            String systemDrive = System.getenv("SystemDrive");

            // Protect C: and the actual Windows system drive
            boolean protectedDrive =
                path.equalsIgnoreCase("C:" + File.separator) ||
                (systemDrive != null &&
                 path.equalsIgnoreCase(systemDrive + File.separator));

            if (protectedDrive) {
                Label systemDriveLabel = new Label("System drive");
                systemDriveLabel.setStyle(
                    "-fx-font-size: 15px;" +
                    "-fx-font-weight: bold;" +
                    "-fx-text-fill: #334155;"
                );
                card.getChildren().add(systemDriveLabel);
            } else {
                Button unmountButton = new Button("Unmount");
                styleButton(unmountButton);

                String letter = drive.root.toPath().toString()
                    .substring(0, 1)
                    .toUpperCase(Locale.ROOT);

                boolean managed = coreBackend.canUnmount(letter);

                if (managed) {
                    unmountButton.disableProperty().bind(
                        unmountInProgress.or(refreshButton.disabledProperty())
                    );
                } else {
                    unmountButton.setDisable(true);
                }

                unmountButton.setTooltip(new Tooltip(
                    managed
                        ? "Close files on this drive before unmounting."
                        : "Only drives mounted by this EasyDrive app session "
                            + "can be unmounted here."
                ));

                unmountButton.setOnAction(event -> unmountDrive(letter));

                card.getChildren().add(unmountButton);
            }

            return card;
        }

        private void unmountDrive(String letter) {
            if (unmountInProgress.get()) {
                return;
            }

            unmountInProgress.set(true);
            status.setText("Unmounting " + letter + ":...");

            Task<Void> task = new Task<Void>() {
                @Override
                protected Void call() throws IOException {
                    coreBackend.unmount(letter, this::updateMessage);
                    return null;
                }
            };

            task.messageProperty().addListener(
                (observable, oldValue, newValue) ->
                    status.setText(newValue)
            );

            task.setOnSucceeded(event -> {
                unmountInProgress.set(false);
                refresh();
            });

            task.setOnFailed(event -> {
                unmountInProgress.set(false);

                status.setText(
                    "Could not unmount " + letter + ": "
                    + task.getException().getMessage()
                );
            });

            Thread worker = new Thread(task, "unmount-" + letter);
            worker.setDaemon(true);
            worker.start();
        }

        private void styleButton(Button button) {
            button.setStyle(
                "-fx-background-color: #008db8dc;" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 16px;" +
                "-fx-font-weight: bold;" +
                "-fx-background-radius: 10px;" +
                "-fx-cursor: hand;"
            );

            button.setOnMouseEntered(e -> {
                ScaleTransition hover = new ScaleTransition(
                    Duration.millis(150), button
                );
                hover.setToX(1.05);
                hover.setToY(1.05);
                hover.play();

                button.setStyle(
                    "-fx-background-color: #016381dc;" +
                    "-fx-text-fill: white;" +
                    "-fx-font-size: 16px;" +
                    "-fx-font-weight: bold;" +
                    "-fx-background-radius: 10px;" +
                    "-fx-cursor: hand;"
                );
            });

            button.setOnMouseExited(e -> {
                ScaleTransition reset = new ScaleTransition(
                    Duration.millis(150), button
                );
                reset.setToX(1.0);
                reset.setToY(1.0);
                reset.play();

                button.setStyle(
                    "-fx-background-color: #008db8dc;" +
                    "-fx-text-fill: white;" +
                    "-fx-font-size: 16px;" +
                    "-fx-font-weight: bold;" +
                    "-fx-background-radius: 10px;" +
                    "-fx-cursor: hand;"
                );
            });
        }

        //converts bytes to GB
        private static double toGiB(long bytes) {
            return bytes / (1024.0 * 1024 * 1024);
        }

        private static class DriveInfo {
            final File root;
            final String name;
            final long total;
            final long free;

            DriveInfo(File root, String name, long total, long free) {
                this.root = root;
                this.name = name;
                this.total = total;
                this.free = free;
            }
        }
    }
}
