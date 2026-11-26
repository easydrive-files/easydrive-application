//==========Java Util Imports==========
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.ArrayList;
import java.util.List;
import java.util.Collections;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
//=====================================

//==========Other Java Imports==========
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javafx.scene.Node;
import java.nio.file.DirectoryStream;
//======================================

import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
//============JavaFX imports============
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.concurrent.Task;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Separator;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.Priority;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.event.EventHandler;
import javafx.event.ActionEvent;
import javafx.scene.control.PasswordField;
import javafx.util.Duration;
//================================================


// Main Application Class
public class App extends Application{
    
    // Creating .conf file paths
    private static final String NEW_CONFIG = "New configuration";
    private static final Path ACTIVE_CONFIG = Path.of("mount-config.conf").toAbsolutePath();
    private static final Path DRIVE_LETTER_CONFIG = Path.of("driveLetter.conf").toAbsolutePath();
    private final CoreBackend coreBackend = new CoreBackend(ACTIVE_CONFIG.getParent());
    
    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("EasyDrive");

        // Root Screen Layout
        BorderPane root= new BorderPane();
        Deque<Node> screenHistory = new ArrayDeque<>();
        Path savedConfigsDir = Path.of("savedConfigs").toAbsolutePath();
        BooleanProperty mountInProgress = new SimpleBooleanProperty(false);
        ObjectProperty<Task<Path>> activeMount = new SimpleObjectProperty<>();
        VBox mountRequests = new VBox(4);

        // Creating Mounting Screen progress bar 
        ProgressBar mountProgress = new ProgressBar(0);
        mountProgress.setMaxWidth(Double.MAX_VALUE);
        Label mountProgressStatus = new Label();
        mountProgressStatus.setWrapText(true);
        Button continueButton = new Button("Continue");
        continueButton.setDisable(true);
        HBox progressActions = new HBox(15, mountProgressStatus, continueButton);
        progressActions.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(mountProgressStatus, Priority.ALWAYS);
        VBox mountProgressFooter = new VBox(8, mountProgress, progressActions, mountRequests);
        mountProgressFooter.setPadding(new Insets(15));
        mountProgressFooter.setStyle("-fx-background-color: #eeeeee;");
        mountProgressFooter.setVisible(false);
        mountProgressFooter.managedProperty().bind(mountProgressFooter.visibleProperty());
        root.setBottom(mountProgressFooter);

        // Creating the Mounting Screen early so the Continue button can refer to this screen.
        DriveManager.MountedDriveView mountedScreen = new DriveManager.MountedDriveView(coreBackend);
        continueButton.setOnAction(event -> {
            mountProgressFooter.setVisible(false);
            navigateTo(root, mountedScreen, screenHistory);
            mountedScreen.refresh();
        });


        //==========[WELCOME SCREEN]==========
        
        Label welcomeLabel = createTitle("Welcome to EasyDrive!");

        Button startButton = new Button("Get Started");
        startButton.setPrefWidth(180);
        startButton.setPrefHeight(45);

        styleOtherButton(startButton);

        VBox welcomeScreen = new VBox(25, welcomeLabel, startButton);
        welcomeScreen.setAlignment(Pos.CENTER);
        welcomeScreen.setPadding(new Insets(40));
        welcomeScreen.setStyle("-fx-background-color: #F1F5F9;");
        welcomeScreen.setOpacity(0);
        welcomeScreen.setTranslateY(30);

        startButton.setScaleX(0.8);
        startButton.setScaleY(0.8);

        FadeTransition fade = new FadeTransition(
            Duration.millis(1000), welcomeScreen
        );
        fade.setFromValue(0);
        fade.setToValue(1);

        TranslateTransition slide = new TranslateTransition(
            Duration.millis(800), welcomeScreen
        );
        slide.setFromY(30);
        slide.setToY(0);

        ParallelTransition entrance = new ParallelTransition(
            fade, slide
        );

        ScaleTransition buttonPop = new ScaleTransition(
            Duration.millis(400), startButton
        );
        buttonPop.setFromX(0.8);
        buttonPop.setFromY(0.8);
        buttonPop.setToX(1.0);
        buttonPop.setToY(1.0);

        SequentialTransition fullAnimation =
            new SequentialTransition(entrance, buttonPop);

        fullAnimation.play();


        //==========[HOME SCREEN]==========
        Label homeTitle = createTitle("EasyDrive Home");

        Button hsTutorialButton = new Button("Tutorial");
        Button hsMountButton = new Button("Mount a Drive");
        Button hsMountedButton = new Button("Mounted Drives");

        styleOtherButton(hsTutorialButton);
        styleOtherButton(hsMountButton);
        styleOtherButton(hsMountedButton);

        HBox homeContent = new HBox(10, hsTutorialButton, hsMountButton, hsMountedButton);
        homeContent.setPadding(new Insets(20));
        homeContent.setPrefWidth(130);
        homeContent.setAlignment(Pos.CENTER);

        BorderPane homeScreen = new BorderPane();
        homeScreen.setPadding(new Insets(20));
        homeScreen.setTop(homeTitle);
        homeScreen.setCenter(homeContent);

        BorderPane.setAlignment(homeTitle, Pos.TOP_LEFT);

        //==========[TUTORIAL SCREEN]==========
        Label tutorialTitle = createTitle("Tutorial");

        Label tutorialDescription = new Label("<temp description text>");

        VBox tutorialContent = new VBox(15, tutorialDescription);
        tutorialContent.setAlignment(Pos.CENTER);

        BorderPane tutorialScreen = new BorderPane();
        tutorialScreen.setPadding(new Insets(20));
        tutorialScreen.setTop(tutorialTitle);
        tutorialScreen.setCenter(tutorialContent);

        BorderPane.setAlignment(tutorialTitle, Pos.TOP_LEFT);


        //==========[MOUNTING SCREEN]==========
        Label mountingTitle = createTitle("Mount a Drive");

        Label mountingDescription = new Label("What type of Drive would you like to mount?");
        mountingDescription.setStyle(
            "-fx-text-fill: black;" +
            "-fx-font-size: 24px;" +
            "-fx-font-weight: bold;"
        );

        // Drive option buttons
        Button testDriveButton = new Button("S3 Drive");
        styleOtherButton(testDriveButton);
        testDriveButton.setPrefWidth(150);
        testDriveButton.setPrefHeight(100);

        Button googleDriveButton = new Button("Google Drive");
        styleOtherButton(googleDriveButton);
        googleDriveButton.setPrefWidth(150);
        googleDriveButton.setPrefHeight(100);

        StringProperty configFileName = new SimpleStringProperty("example");
        

        HBox driveOptions = new HBox(10, testDriveButton, googleDriveButton);
        driveOptions.setAlignment(Pos.CENTER);

        // Inputs for the user, changes based on what Drive option the user chooses
        GridPane mountGrid = new GridPane();
        mountGrid.setPadding(new Insets(30));
        mountGrid.setVgap(16);
        mountGrid.setHgap(20);
        mountGrid.setAlignment(Pos.CENTER);
        mountGrid.setMaxWidth(680);

        // Styling for grid
        mountGrid.setStyle(
            "-fx-background-color: white;" +
            "-fx-background-radius: 14px;" +
            "-fx-border-color: #e2e8f0;" +
            "-fx-border-radius: 14px;" +
            "-fx-border-width: 1px;"
        );

        ObservableList<String> driveLetters = FXCollections.observableArrayList();

        final ComboBox<String> driveLetter = new ComboBox<>(driveLetters);
        final TextField driveName = new TextField();
        final TextField accessKeyField = new TextField();
        final PasswordField secretKeyField = new PasswordField();
        final TextField endpointField = new TextField();

        // Form fields styling 
        driveLetter.setStyle(
            "-fx-pref-height: 38px;" +
            "-fx-background-color: #ffffff;" +
            "-fx-border-color: #cbd5e1;" +
            "-fx-border-radius: 6px;" +
            "-fx-background-radius: 6px;" +
            "-fx-padding: 7px 10px;" +
            "-fx-text-fill: #1e293b;" +
            "-fx-prompt-text-fill: #94a3b8;" +
            "-fx-max-width: 80px;"
        );
        driveName.setStyle(
            "-fx-pref-height: 38px;" +
            "-fx-background-color: #ffffff;" +
            "-fx-border-color: #cbd5e1;" +
            "-fx-border-radius: 6px;" +
            "-fx-background-radius: 6px;" +
            "-fx-padding: 7px 10px;" +
            "-fx-text-fill: #1e293b;" +
            "-fx-prompt-text-fill: #94a3b8;"
        );
        accessKeyField.setStyle(
            "-fx-pref-height: 38px;" +
            "-fx-background-color: #ffffff;" +
            "-fx-border-color: #cbd5e1;" +
            "-fx-border-radius: 6px;" +
            "-fx-background-radius: 6px;" +
            "-fx-padding: 7px 10px;" +
            "-fx-text-fill: #1e293b;" +
            "-fx-prompt-text-fill: #94a3b8;"
        );
        secretKeyField.setStyle(
            "-fx-pref-height: 38px;" +
            "-fx-background-color: #ffffff;" +
            "-fx-border-color: #cbd5e1;" +
            "-fx-border-radius: 6px;" +
            "-fx-background-radius: 6px;" +
            "-fx-padding: 7px 10px;" +
            "-fx-text-fill: #1e293b;" +
            "-fx-prompt-text-fill: #94a3b8;"
        );
        endpointField.setStyle(
            "-fx-pref-height: 38px;" +
            "-fx-background-color: #ffffff;" +
            "-fx-border-color: #cbd5e1;" +
            "-fx-border-radius: 6px;" +
            "-fx-background-radius: 6px;" +
            "-fx-padding: 7px 10px;" +
            "-fx-text-fill: #1e293b;" +
            "-fx-prompt-text-fill: #94a3b8;"
        );

        Label dlLabel = new Label("Letter assigned to Drive");
        Label dnLabel = new Label("Name of the network Drive");
        Label akLabel = new Label("Access Key for the Drive");
        Label skLabel = new Label("Secret Key for the Drive");
        Label epLabel = new Label("Endpoint URL");
        Label endpointHint = new Label("Include http:// or https://");

        // Styling labels
        styleLabel(dlLabel);
        styleLabel(dnLabel);
        styleLabel(akLabel);
        styleLabel(skLabel);
        styleLabel(epLabel);

        endpointHint.setStyle(
            "-fx-font-size: 11px;" +
            "-fx-text-fill: #94a3b8;" +
            "-fx-padding: 0 0 0 2px;"
        );

        Button mountButton = new Button("Mount Drive");
        Label saveStatus = new Label();
        Button saveConfigButton = new Button("Save Configuration");

        ComboBox<String> savedConfigDropdown = new ComboBox<>();
        savedConfigDropdown.getItems().add(NEW_CONFIG);
        savedConfigDropdown.getSelectionModel().selectFirst();
        savedConfigDropdown.setPrefWidth(280);
        Button deleteConfigButton = new Button("Delete");
        deleteConfigButton.setDisable(true);

        // Styling for buttons and last form field
        styleOtherButton(mountButton);
        styleOtherButton(saveConfigButton);
        styleOtherButton(deleteConfigButton);

        savedConfigDropdown.setStyle(
            "-fx-pref-height: 38px;" +
            "-fx-background-color: #ffffff;" +
            "-fx-border-color: #cbd5e1;" +
            "-fx-border-radius: 6px;" +
            "-fx-background-radius: 6px;" +
            "-fx-padding: 7px 10px;" +
            "-fx-text-fill: #1e293b;" +
            "-fx-prompt-text-fill: #94a3b8;"
        );

        StringProperty loadedConfigText = new SimpleStringProperty("");

        // Load saved values into the existing form and keep them editable.
        savedConfigDropdown.valueProperty().addListener(
            (observable, oldValue, newValue) -> {
                boolean usingSavedConfig =
                    newValue != null && !NEW_CONFIG.equals(newValue);

                loadedConfigText.set("");
                driveName.clear();
                accessKeyField.clear();
                secretKeyField.clear();
                endpointField.clear();
                saveStatus.setText("");
                saveConfigButton.setText(usingSavedConfig ? "Save Changes" : "Save Configuration");
                saveConfigButton.setDisable(false);
                mountButton.setDisable(false);
                deleteConfigButton.setDisable(!usingSavedConfig);

                if (usingSavedConfig) {
                    try {
                        String contents = Files.readString(savedConfigsDir.resolve(newValue));
                        String expectedType = "test-mount-config.conf".equals(configFileName.get())
                            ? "s3" : "drive";
                        requireConfigType(contents, expectedType);
                        loadedConfigText.set(contents);
                        driveName.setText(readConfigName(contents));
                        accessKeyField.setText(readConfigValue(contents, "access_key_id"));
                        secretKeyField.setText(readConfigValue(contents, "secret_access_key"));
                        endpointField.setText(readConfigValue(contents, "endpoint"));
                    } catch (IOException exception) {
                        saveConfigButton.setDisable(true);
                        mountButton.setDisable(true);
                        saveStatus.setText("Could not load configuration: " + exception.getMessage());
                    }
                }
            }
        );

        // Grouping fields that will disapPear on the google drive page as a single node
        javafx.scene.Node[] s3Fields = {akLabel, accessKeyField, skLabel, secretKeyField, epLabel, endpointField};
        for (javafx.scene.Node field : s3Fields){
            field.managedProperty().bind(field.visibleProperty());
        }
        
        driveLetter.setPromptText("Drive Letter");
        driveName.setPromptText("Drive Name");
        accessKeyField.setPromptText("Access Key ID");
        secretKeyField.setPromptText("Secret Access Key");
        endpointField.setPromptText("http://192.168.1.10:8333");

        driveName.setPrefColumnCount(20);

        driveLetter.setMaxWidth(Double.MAX_VALUE);
        driveName.setMaxWidth(Double.MAX_VALUE);
        accessKeyField.setMaxWidth(Double.MAX_VALUE);
        secretKeyField.setMaxWidth(Double.MAX_VALUE);
        endpointField.setMaxWidth(Double.MAX_VALUE);

        // Form styling and building
        HBox savedConfigControls = new HBox(10, savedConfigDropdown, deleteConfigButton);
        savedConfigControls.setAlignment(Pos.CENTER_LEFT);

        HBox formButtons = new HBox(12, saveConfigButton, mountButton);
        formButtons.setAlignment(Pos.CENTER_RIGHT);

        Label configLabel = new Label("SAVED CONFIGURATION");
        configLabel.setStyle(
            "-fx-font-size: 11px;" +
            "-fx-font-weight: bold;" +
            "-fx-text-fill: #64748b;" +
            "-fx-letter-spacing: 0.5px;"
        );

        Label formTitle = new Label("Network Drive Settings");
        formTitle.setStyle(
            "-fx-font-size: 22px;" +
            "-fx-font-weight: bold;" +
            "-fx-text-fill: #172554;"
        );

        Label formSubtitle = new Label("Configure your network storage connection.");
        formSubtitle.setStyle(
            "-fx-font-size: 13px;" +
            "-fx-text-fill: #64748b;"
        );

        VBox header = new VBox(5, formTitle, formSubtitle);

        VBox endpointContainer = new VBox(5, endpointField, endpointHint);

        Separator separator = new Separator();
        separator.setStyle(
            "-fx-border-color: #e2e8f0;" +
            "-fx-border-width: 0.7px;"
        );

        mountGrid.add(configLabel, 0, 0);
        mountGrid.add(savedConfigControls, 1, 0);

        mountGrid.add(header, 0, 1, 2, 1);
        mountGrid.add(separator, 0, 2, 2, 1);

        mountGrid.addRow(3, dlLabel, driveLetter);
        mountGrid.addRow(4, dnLabel, driveName);
        mountGrid.addRow(5, akLabel, accessKeyField);
        mountGrid.addRow(6, skLabel, secretKeyField);
        mountGrid.add(epLabel, 0, 7);
        mountGrid.add(endpointContainer, 1, 7);

        // This is needed to canter the epLabel back with its input field
        epLabel.setTranslateY(-10);

        mountGrid.add(formButtons, 0, 8, 2, 1);
        mountGrid.add(saveStatus, 0, 9, 2, 1);

        saveStatus.setWrapText(true);
        saveStatus.setStyle(
            "-fx-font-size: 12px;" +
            "-fx-text-fill: #475569;" +
            "-fx-padding: 8px 0 0 0;"
        );

        ColumnConstraints labelColumn = new ColumnConstraints();
        labelColumn.setMinWidth(155);
        labelColumn.setPrefWidth(180);

        ColumnConstraints inputColumn = new ColumnConstraints();
        inputColumn.setHgrow(Priority.ALWAYS);
        inputColumn.setFillWidth(true);

        mountGrid.getColumnConstraints().addAll(
                labelColumn, inputColumn
        );

        // Keep the form stable while the Python backend prepares the mount.
        mountGrid.disableProperty().bind(mountInProgress);
        root.centerProperty().addListener((observable, oldScreen, newScreen) -> {
            if (newScreen != mountGrid && !mountInProgress.get()) {
                mountProgressFooter.setVisible(false);
            }
        });


        deleteConfigButton.setOnAction(event -> {
            String selected = savedConfigDropdown.getValue();
            if (selected == null || NEW_CONFIG.equals(selected)) {
                return;
            }
            Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION,
                "Delete saved profile \"" + selected + "\"?",
                ButtonType.OK, ButtonType.CANCEL
            );
            confirmation.initOwner(primaryStage);
            confirmation.setHeaderText("Delete saved configuration?");
            if (!confirmation.showAndWait().filter(ButtonType.OK::equals).isPresent()) {
                return;
            }
            try {
                deleteSavedConfig(savedConfigsDir.resolve(selected));
                String expectedType = "test-mount-config.conf".equals(configFileName.get())
                    ? "s3" : "drive";
                refreshSavedConfigs(
                    savedConfigDropdown, savedConfigsDir, expectedType, saveStatus
                );
                saveStatus.setText("Deleted saved profile: " + selected);
            } catch (IOException exception) {
                saveStatus.setText("Could not delete configuration: " + exception.getMessage());
            }
        });

        // Configuration & Mount Drive buttons
        EventHandler<ActionEvent> prepareConfig = event -> {
            if (mountInProgress.get()) {
                return;
            }
            boolean savingProfile = event.getSource() == saveConfigButton;
            String selectedLetter = driveLetter.getValue();
            String selectedConfig = savedConfigDropdown.getValue();
            String expectedType = "test-mount-config.conf".equals(configFileName.get())
                ? "s3" : "drive";

            if (!savingProfile && (selectedLetter == null
                    || !selectedLetter.matches("[A-Z]"))) {
                saveStatus.setText("Please select an available drive letter.");
                return;
            }

            boolean usingSavedConfig = selectedConfig != null
                && !NEW_CONFIG.equals(selectedConfig);
            String config;
            String mountName = driveName.getText().trim();

            String accessKey = accessKeyField.getText().trim();
            String secretKey = secretKeyField.getText();
            String endpoint = endpointField.getText().trim();

            if (mountName.isEmpty()) {
                saveStatus.setText("Please enter a drive name.");
                return;
            }
            if (mountName.contains("[") || mountName.contains("]")
                    || mountName.contains("\n") || mountName.contains("\r")) {
                saveStatus.setText("Drive name cannot contain brackets or line breaks.");
                return;
            }
            if (savingProfile && !usingSavedConfig
                    && !mountName.matches("[A-Za-z0-9_-]+")) {
                saveStatus.setText("Saved config names can contain letters, numbers, - and _.");
                return;
            }
            if (accessKey.contains("\n") || accessKey.contains("\r")
                    || secretKey.contains("\n") || secretKey.contains("\r")
                    || endpoint.contains("\n") || endpoint.contains("\r")) {
                saveStatus.setText("Configuration values cannot contain line breaks.");
                return;
            }

            try {
                String original;
                if (usingSavedConfig) {
                    original = loadedConfigText.get();
                    requireConfigType(original, expectedType);
                } else if ("s3".equals(expectedType)) {
                    original = "[" + mountName + "]\n"
                        + "type = s3\n"
                        + "provider = Other\n"
                        + "access_key_id = \n"
                        + "secret_access_key = \n"
                        + "endpoint = \n";
                } else {
                    original = "[" + mountName + "]\n"
                        + "type = drive\n"
                        + "scope = drive\n"
                        + "metadata_labels = read,write\n"
                        + "secret_access_key = Google Drive\n"
                        + "token = \n"
                        + "team_drive = \n"
                        + "client_id = ";
                }
                
                // Update only the settings represented by this drive's fields.
                config = updateConfigFromFields(
                    original, expectedType, mountName, accessKey, secretKey, endpoint
                );
            } catch (IOException exception) {
                saveStatus.setText("Could not prepare configuration: " + exception.getMessage());
                return;
            }

            if (savingProfile) {
                // Editing the section name does not rename the saved file.
                Path outputFile = usingSavedConfig
                    ? savedConfigsDir.resolve(selectedConfig)
                    : savedConfigsDir.resolve(mountName + "-config.conf");
                try {
                    Files.createDirectories(savedConfigsDir);
                    saveEditedConfig(outputFile, config, expectedType);
                    refreshSavedConfigs(
                        savedConfigDropdown, savedConfigsDir, expectedType, saveStatus
                    );
                    // Reload the saved result so subsequent edits use the latest values.
                    savedConfigDropdown.getSelectionModel().select(
                        outputFile.getFileName().toString()
                    );
                    saveStatus.setText((usingSavedConfig ? "Updated profile: " : "Saved profile: ")
                        + outputFile);
                } catch (IOException exception) {
                    saveStatus.setText("Could not save configuration: " + exception.getMessage());
                }
                return;
            }

            mountProgressFooter.setVisible(true);
            saveStatus.setText("");
            applyMountStatus(
                mountProgress, mountProgressStatus, continueButton, mountInProgress,
                ProgressBar.INDETERMINATE_PROGRESS,
                "Preparing configuration and drive letter...", false
            );

            final String configToMount = config;
            Label requestStatus = new Label("Drive " + selectedLetter + ": preparing mount...");
            requestStatus.setWrapText(true);
            mountRequests.getChildren().add(requestStatus);
            Task<Path> preparation = new Task<Path>() {
                @Override
                protected Path call() throws IOException {
                    // Check before replacing the shared backend files.
                    coreBackend.checkCanStart(selectedLetter);
                    updateMessage("Preparing configuration and drive letter...");
                    Path configPath = prepareMountFiles(
                        configToMount, expectedType, selectedLetter
                    );
                    coreBackend.mount(
                        configPath, DRIVE_LETTER_CONFIG, selectedLetter, this::updateMessage,
                        () -> Platform.runLater(() -> {
                            if (activeMount.get() == this && isRunning()) {
                                mountInProgress.set(false);
                            }
                        })
                    );
                    return configPath;
                }
            };
            activeMount.set(preparation);
            preparation.messageProperty().addListener(
                (observable, oldMessage, newMessage) -> {
                    requestStatus.setText("Drive " + selectedLetter + ": " + newMessage);
                    if (activeMount.get() == preparation) {
                        mountProgressStatus.setText(newMessage);
                    }
                }
            );
            preparation.setOnSucceeded(done -> {
                mountProgressFooter.setVisible(true);
                requestStatus.setText("Drive " + selectedLetter + ":\\ is available.");
                if (activeMount.get() == preparation) {
                    applyMountStatus(
                        mountProgress, mountProgressStatus, continueButton, mountInProgress,
                        1.0, "Drive " + selectedLetter + ":\\ is available. Click Continue.", true
                    );
                }
                if (root.getCenter() == mountedScreen) {
                    mountedScreen.refresh();
                }
            });

            preparation.setOnFailed(failed -> {
                mountProgressFooter.setVisible(true);
                requestStatus.setText("Drive " + selectedLetter + ": mount failed: "
                    + preparation.getException().getMessage());
                if (activeMount.get() != preparation) {
                    return;
                }
                mountProgress.setProgress(0);
                mountProgressStatus.setText(
                    "Mount failed: " + preparation.getException().getMessage()
                );
                continueButton.setDisable(true);
                mountInProgress.set(false);
            });

            Thread worker = new Thread(preparation, "python-mount-backend");
            worker.setDaemon(true);
            worker.start();
        };

        mountButton.setOnAction(prepareConfig);
        saveConfigButton.setOnAction(prepareConfig);

        // Runnable that cleares out all user inputs
        Runnable clearMountInputs = () ->{
            driveName.clear();
            accessKeyField.clear();
            secretKeyField.clear();
            endpointField.clear();

            // Resetting driveLetter
            driveLetter.getSelectionModel().clearSelection();
            driveLetter.setValue(null);

            if(!driveLetter.getItems().isEmpty()){
                driveLetter.getSelectionModel().selectLast();
            }

            savedConfigDropdown.getSelectionModel().select(NEW_CONFIG);
            saveStatus.setText("");
        };

        // Button Navigation for Mounting Screen
        testDriveButton.setOnAction(event -> {
            clearMountInputs.run();
            for (javafx.scene.Node field : s3Fields){
                field.setVisible(true);
            }
            saveStatus.setText("");
            configFileName.set("test-mount-config.conf");
            refreshSavedConfigs(
                savedConfigDropdown, savedConfigsDir, "s3", saveStatus
            );
            navigateTo(root, mountGrid, screenHistory);
        });
        googleDriveButton.setOnAction(event -> {
            clearMountInputs.run();
            for (javafx.scene.Node field :s3Fields){
                field.setVisible(false);
            }
            saveStatus.setText("");
            configFileName.set("google-mount-config.conf");
            refreshSavedConfigs(
                savedConfigDropdown, savedConfigsDir, "drive", saveStatus
            );
            navigateTo(root, mountGrid, screenHistory);
        });

        VBox mountingContent = new VBox(15, mountingDescription, driveOptions);
        mountingContent.setAlignment(Pos.CENTER);

        BorderPane mountingScreen = new BorderPane();
        mountingScreen.setPadding(new Insets(20));
        mountingScreen.setTop(mountingTitle);
        mountingScreen.setCenter(mountingContent);

        BorderPane.setAlignment(mountingTitle, Pos.TOP_LEFT);


        //==========[MOUNTED DRIVES SCREEN]==========

        //Top menu buttons
        Button homeButton = new Button("Home");
        Button tutorialButton = new Button("Tutorial");
        Button mountingButton = new Button("Mount a Drive");
        Button mountedButton = new Button("Mounted Drives");
        Button backButton = new Button("Back");
        Button exitButton = new Button("Exit");

        styleTopButton(homeButton);
        styleTopButton(tutorialButton);
        styleTopButton(mountingButton);
        styleTopButton(mountedButton);
        styleTopButton(backButton);
        styleTopButton(exitButton);

        backButton.setDisable(true);
        root.centerProperty().addListener((observable, oldScreen, newScreen) -> {backButton.setDisable(screenHistory.isEmpty());});

        // spacer that pushes the exit button all the way to the right
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox topMenu = new HBox(10, homeButton, tutorialButton, mountingButton, mountedButton, spacer, backButton, exitButton);
        topMenu.setPadding(new Insets(15));
        topMenu.setAlignment(Pos.CENTER_LEFT);
        topMenu.setStyle("-fx-background-color: #008db8dc;");
        topMenu.disableProperty().bind(mountInProgress);

        // Setting Shared button actions
        EventHandler<ActionEvent> openTutorial = event -> {navigateTo(root, tutorialScreen, screenHistory);};
        EventHandler<ActionEvent> openMounting = event -> {
            clearMountInputs.run();

            driveLetter.getSelectionModel().clearSelection();
            driveLetter.setValue(null);
            driveLetter.getItems().clear();
            driveLetter.setDisable(true);

            try {
                driveLetter.getItems().setAll(DriveManager.getAvailableDriveLetters());

                if (driveLetter.getItems().isEmpty()) {
                    saveStatus.setText("No drive letters available.");
                } else {
                    driveLetter.setDisable(false);
                    driveLetter.getSelectionModel().selectLast();
                }

            } catch (IOException exception) {
                saveStatus.setText(
                    "Could not load drive letters: " + exception.getMessage()
                );
            }

            navigateTo(root, mountingScreen, screenHistory);
        };
        
        EventHandler<ActionEvent> openMounted = event -> {
            clearMountInputs.run();
            navigateTo(root, mountedScreen, screenHistory);
            mountedScreen.refresh();
        };

        // Other Navigation Actions
        homeButton.setOnAction(event -> navigateTo(root, homeScreen, screenHistory));
        tutorialButton.setOnAction(openTutorial);
        hsTutorialButton.setOnAction(openTutorial);
        mountingButton.setOnAction(openMounting);
        hsMountButton.setOnAction(openMounting);
        mountedButton.setOnAction(openMounted);
        hsMountedButton.setOnAction(openMounted);
        backButton.setOnAction(event -> {
            goBack(root, screenHistory);

            // welcome screen has no top menu
            if (root.getCenter() == welcomeScreen) {
                root.setTop(null);
            }
        });
        exitButton.setOnAction(event -> primaryStage.close());

        startButton.setOnAction(event -> {navigateTo(root, homeScreen, screenHistory); root.setTop(topMenu);});

        // Show welcome screen without the menu on startup
        root.setTop(null);
        root.setCenter(welcomeScreen);

        Scene scene = new Scene(root, 1050, 630);
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    // Method for button navigation
    private void navigateTo(BorderPane root, Node nextScreen, Deque<Node> history){
        Node currentScreen = root.getCenter();

        // Avoiding duplicating the current screen
        if(currentScreen == nextScreen){
            return;
        }

        if (currentScreen != null) {
            history.push(currentScreen);

            // Fade out current screen
            FadeTransition fadeOut = new FadeTransition(
                    Duration.millis(200), currentScreen
            );

            fadeOut.setFromValue(1.0);
            fadeOut.setToValue(0.0);

            fadeOut.setOnFinished(event -> {

                // Replace screen after fade out
                root.setCenter(nextScreen);

                // Reset opacity
                nextScreen.setOpacity(0.0);

                // Fade in new screen
                FadeTransition fadeIn = new FadeTransition(
                        Duration.millis(300), nextScreen
                );

                fadeIn.setFromValue(0.0);
                fadeIn.setToValue(1.0);

                fadeIn.play();
            });

            fadeOut.play();

        } else {
            // First screen: no transition needed
            root.setCenter(nextScreen);
            nextScreen.setOpacity(1.0);
        }
    }

    // Method that enables functionality of the back button
    private void goBack(BorderPane root, Deque<Node> history){
        if(!history.isEmpty()){
            Node currentScreen = root.getCenter();
            Node previousScreen = history.pop();

            // Fade out current screen
            FadeTransition fadeOut = new FadeTransition(
                    Duration.millis(200), currentScreen
            );

            fadeOut.setFromValue(1.0);
            fadeOut.setToValue(0.0);

            fadeOut.setOnFinished(event -> {

                // Replace screen after fade out
                root.setCenter(previousScreen);

                // Reset opacity
                previousScreen.setOpacity(0.0);

                // Fade in new screen
                FadeTransition fadeIn = new FadeTransition(
                        Duration.millis(300), previousScreen
                );

                fadeIn.setFromValue(0.0);
                fadeIn.setToValue(1.0);

                fadeIn.play();
            });

            fadeOut.play();
        }
    }

    // Method for creating screen titles
    private Label createTitle(String text){
        Label title = new Label(text);
        title.setStyle(
            "-fx-font-size: 24px;" +
            "-fx-font-weight: bold;"
        );

        return title;
    }

    // Accept one supported drive section per saved file.
    private String readConfigType(Path source) throws IOException {
        return parseConfigType(Files.readString(source));
    }

    // Method that determines which drive/config type is being used
    private String parseConfigType(String contents) throws IOException {

        Pattern sectionPattern = Pattern.compile(
            "^\\h*\\[[^\\r\\n\\]]+\\]\\h*$", Pattern.MULTILINE
        );
        Matcher sections = sectionPattern.matcher(contents);
        if (!sections.find() || sections.find()) {
            throw new IOException("The saved config must contain exactly one drive section.");
        }

        Pattern typePattern = Pattern.compile(
            "^\\h*type\\h*=\\h*([^\\r\\n]+?)\\h*$",
            Pattern.MULTILINE | Pattern.CASE_INSENSITIVE
        );
        Matcher matcher = typePattern.matcher(contents);
        if (!matcher.find()) {
            throw new IOException("The config has no type setting.");
        }

        String type = matcher.group(1).trim();
        if (matcher.find()) {
            throw new IOException("The config must contain only one type setting.");
        }
        if ("s3".equalsIgnoreCase(type)) {
            return "s3";
        }
        if ("drive".equalsIgnoreCase(type)) {
            return "drive";
        }
        throw new IOException("Unsupported drive type: " + type);
    }

    // Method that reloads all of the saved configs
    private void refreshSavedConfigs(
            ComboBox<String> dropdown, Path directory,
            String expectedType, Label status) {

        dropdown.getItems().setAll(NEW_CONFIG);
        dropdown.getSelectionModel().selectFirst();
        status.setText("");
        List<String> names = new ArrayList<>();
        int skipped = 0;

        try {
            Files.createDirectories(directory);
            try (DirectoryStream<Path> files = Files.newDirectoryStream(directory)) {
                for (Path file : files) {
                    if (!Files.isRegularFile(file)
                            || !file.getFileName().toString()
                                .toLowerCase(java.util.Locale.ROOT).endsWith(".conf")) {
                        continue;
                    }
                    try {
                        if (expectedType.equals(readConfigType(file))) {
                            names.add(file.getFileName().toString());
                        }
                    } catch (IOException exception) {
                        skipped++;
                    }
                }
            }
            Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
            dropdown.getItems().addAll(names);
            if (skipped > 0) {
                status.setText("Skipped " + skipped + " unreadable or unsupported config(s).");
            }
        } catch (IOException exception) {
            status.setText("Could not read savedConfigs: " + exception.getMessage());
        }
    }

    // Method that makes sure the config matches the selected drive type
    private void requireConfigType(String contents, String expectedType) throws IOException {
        if (!expectedType.equals(parseConfigType(contents))) {
            throw new IOException("This config does not match the selected drive type.");
        }
    }

    // Method saving the edited config file
    private void saveEditedConfig(Path target, String contents, String expectedType)
            throws IOException {
        //validate before overwriting the existing profile.
        requireConfigType(contents, expectedType);
        Files.writeString(target, contents);
    }

    // Method deleting the current config selected
    private void deleteSavedConfig(Path target) throws IOException {
        Files.delete(target);
    }

    // Method prepping both .conf files used in mounting the drives
    private Path prepareMountFiles(String contents, String expectedType, String letter)
            throws IOException {
        requireConfigType(contents, expectedType);
        if (letter == null || !letter.matches("[A-Z]")) {
            throw new IOException("Select a drive letter from A to Z.");
        }

        // Both files are overwritten for every Mount Drive request.
        // DriveLetter.conf contains just the letter plus a newline, e.g. Z\n.
        Files.writeString(ACTIVE_CONFIG, contents);
        Files.writeString(DRIVE_LETTER_CONFIG, letter + "\n");
        return ACTIVE_CONFIG;
    }

    // Method reading the .conf name
    private String readConfigName(String contents) throws IOException {
        Matcher section = Pattern.compile(
            "^\\h*\\[([^\\r\\n\\]]+)\\]\\h*$", Pattern.MULTILINE
        ).matcher(contents);
        if (!section.find()) {
            throw new IOException("The config has no drive section.");
        }
        return section.group(1).trim();
    }

    private Pattern configValuePattern(String key) {
        return Pattern.compile(
            "^\\h*" + Pattern.quote(key) + "\\h*=([^\\r\\n]*)",
            Pattern.MULTILINE | Pattern.CASE_INSENSITIVE
        );
    }

    private String readConfigValue(String contents, String key) {
        Matcher setting = configValuePattern(key).matcher(contents);
        String value = "";
        
        // If a key is duplicated, show the final value. An edit updates all copies.
        while (setting.find()) {
            value = setting.group(1).replaceFirst("^\\h*", "");
        }
        return value;
    }

    private String replaceConfigValue(String contents, String key, String value) {
        if (value.equals(readConfigValue(contents, key))) {
            return contents;
        }
        Matcher setting = configValuePattern(key).matcher(contents);
        String replacement = key + " = " + value;
        if (setting.find()) {
            return setting.replaceAll(Matcher.quoteReplacement(replacement));
        }
        String lineBreak = contents.contains("\r\n") ? "\r\n" : "\n";
        String separator = contents.endsWith("\n") || contents.endsWith("\r")
            ? "" : lineBreak;
        return contents + separator + replacement + lineBreak;
    }

    private String updateConfigFromFields(
            String original, String expectedType, String name,
            String accessKey, String secretKey, String endpoint) throws IOException {
        requireConfigType(original, expectedType);
        if (name.isEmpty() || name.contains("[") || name.contains("]")
                || name.contains("\n") || name.contains("\r")) {
            throw new IOException("Enter a drive name without brackets or line breaks.");
        }
        for (String value : new String[] { accessKey, secretKey, endpoint }) {
            if (value.contains("\n") || value.contains("\r")) {
                throw new IOException("Configuration values cannot contain line breaks.");
            }
        }

        String updated = original;
        if (!name.equals(readConfigName(original))) {
            Matcher section = Pattern.compile(
                "^\\h*\\[[^\\r\\n\\]]+\\]\\h*$", Pattern.MULTILINE
            ).matcher(updated);
            updated = section.replaceFirst(Matcher.quoteReplacement("[" + name + "]"));
        }
        if ("s3".equals(expectedType)) {
            updated = replaceConfigValue(updated, "access_key_id", accessKey);
            updated = replaceConfigValue(updated, "secret_access_key", secretKey);
            // A loaded endpoint is already a complete URL; never prepend it again.
            updated = replaceConfigValue(updated, "endpoint", endpoint);
        }
        requireConfigType(updated, expectedType);
        return updated;
    }

    // Progress remains indeterminate until the selected drive appears in Windows.
    private void applyMountStatus(ProgressBar bar, Label messageLabel, Button continueButton, BooleanProperty inProgress, double fraction, String message, boolean complete) {
        bar.setProgress(complete ? 1.0 : (fraction < 0 ? ProgressBar.INDETERMINATE_PROGRESS : Math.max(0, Math.min(1, fraction))));
        messageLabel.setText(message);
        continueButton.setDisable(!complete);
        inProgress.set(!complete);
    }

    //Applies style to a button given to it (this is for top bar buttons)
    private void styleTopButton(Button button) {
        button.setStyle(
            "-fx-background-color: #FFFFFF;" +
            "-fx-text-fill: black;" +
            "-fx-font-size: 16px;" +
            "-fx-font-weight: bold;" +
            "-fx-background-radius: 10px;" +
            "-fx-max-height: Infinity" +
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
                "-fx-background-color: #DDDDDD;" +
                "-fx-text-fill: black;" +
                "-fx-font-size: 16px;" +
                "-fx-font-weight: bold;" +
                "-fx-background-radius: 10px;" +
                "-fx-max-height: Infinity" +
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
                "-fx-background-color: #FFFFFF;" +
                "-fx-text-fill: black;" +
                "-fx-font-size: 16px;" +
                "-fx-font-weight: bold;" +
                "-fx-background-radius: 10px;" +
                "-fx-max-height: Infinity" +
                "-fx-cursor: hand;"
            );
        });
    }

    //Applies style to a button given to it (this is for all other buttons)
    private void styleOtherButton(Button button) {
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

    private void styleLabel(Label label) {
        label.setStyle(
            "-fx-font-size: 13px;" +
            "-fx-font-weight: bold;" +
            "-fx-text-fill: #334155;"
        );
    }

    public static void main(String[] args) {
        launch(args);
    }
}
