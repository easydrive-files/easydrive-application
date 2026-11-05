//importing tools & utils used
import javafx.application.Application;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.Priority;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.event.EventHandler;
import javafx.event.ActionEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;
import javafx.scene.control.PasswordField;
import java.util.ArrayDeque;
import java.util.Deque;
import javafx.scene.Node;
import java.nio.file.StandardCopyOption;
import java.nio.file.DirectoryStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Collections;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


public class App extends Application{

    private static final String NEW_CONFIG = "New configuration";
    
    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("EasyDrive");

        //Root Layout
        BorderPane root= new BorderPane();
        Deque<Node> screenHistory = new ArrayDeque<>();
        Path savedConfigsDir = Path.of("savedConfigs").toAbsolutePath();


        //Welcome Screen
        Label welcomeLabel = createTitle("Welcome to EasyDrive!");

        Button startButton = new Button("Enter");
        startButton.setPrefWidth(140);
        startButton.setStyle("-fx-font-size: 16px;");

        VBox welcomeScreen = new VBox(15, welcomeLabel, startButton);
        welcomeScreen.setAlignment(Pos.CENTER);


        //Home Screen
        Label homeTitle = createTitle("EasyDrive Home");

        Button hsTutorialButton = new Button("Tutorial");
        Button hsMountButton = new Button("Mount a Drive");
        Button hsMountedButton = new Button("Mounted Drives");

        HBox homeContent = new HBox(10, hsTutorialButton, hsMountButton, hsMountedButton);
        homeContent.setPadding(new Insets(20));
        homeContent.setPrefWidth(130);
        homeContent.setAlignment(Pos.CENTER);

        BorderPane homeScreen = new BorderPane();
        homeScreen.setPadding(new Insets(20));
        homeScreen.setTop(homeTitle);
        homeScreen.setCenter(homeContent);

        BorderPane.setAlignment(homeTitle, Pos.TOP_LEFT);

        //tutorial Screen
        Label tutorialTitle = createTitle("Tutorial");

        Label tutorialDescription = new Label("<temp description text>");

        VBox tutorialContent = new VBox(15, tutorialDescription);
        tutorialContent.setAlignment(Pos.CENTER);

        BorderPane tutorialScreen = new BorderPane();
        tutorialScreen.setPadding(new Insets(20));
        tutorialScreen.setTop(tutorialTitle);
        tutorialScreen.setCenter(tutorialContent);

        BorderPane.setAlignment(tutorialTitle, Pos.TOP_LEFT);


        //Mounting Screen
        Label mountingTitle = createTitle("Mount a Drive");

        Label mountingDescription = new Label("What type of Drive would you like to mount?");

        //drive Options
        Button testDriveButton = new Button("Test Drive");
        testDriveButton.setPrefWidth(100);
        testDriveButton.setPrefHeight(100);

        Button googleDriveButton = new Button("Google Drive");
        googleDriveButton.setPrefWidth(100);
        googleDriveButton.setPrefHeight(100);

        StringProperty configFileName = new SimpleStringProperty("example");
        

        HBox driveOptions = new HBox(10, testDriveButton, googleDriveButton);
        driveOptions.setAlignment(Pos.CENTER);

        //inputs for the user, changes based on what Drive option the user chooses
        GridPane mountGrid = new GridPane();
        mountGrid.setPadding(new Insets(10,10,10,10));
        mountGrid.setVgap(5);
        mountGrid.setHgap(5);
        mountGrid.setAlignment(Pos.CENTER);

        ObservableList<String> driveLetters = FXCollections.observableArrayList();

        final ComboBox<String> driveLetter = new ComboBox<>(driveLetters);
        final TextField driveName = new TextField();
        final TextField accessKeyField = new TextField();
        final PasswordField secretKeyField = new PasswordField();
        final TextField endpointField = new TextField();
        final Label googleLabel = new Label("You have selected the Google Drive Option");
        googleLabel.setVisible(false);
        googleLabel.managedProperty().bind(googleLabel.visibleProperty());

        Label dlLabel = new Label("The letter this Drive will be assigned to");
        Label dnLabel = new Label("Name of the network Drive");
        Label akLabel = new Label("Access Key for the Drive");
        Label skLabel = new Label("Secret Key for the Drive");
        Label epLabel = new Label("IP Address of the drivee (http://IP: not needed)");

        Button mountButton = new Button("Mount Drive");
        Label saveStatus = new Label();
        Button saveConfigButton = new Button("Save Configuration");

        ComboBox<String> savedConfigDropdown = new ComboBox<>();
        savedConfigDropdown.getItems().add(NEW_CONFIG);
        savedConfigDropdown.getSelectionModel().selectFirst();
        savedConfigDropdown.setPrefWidth(280);

        //saved config files provide info, lets user select the drive letter
        savedConfigDropdown.valueProperty().addListener(
            (observable, oldValue, newValue) -> {
                boolean usingSavedConfig =
                    newValue != null && !NEW_CONFIG.equals(newValue);

                driveName.setDisable(usingSavedConfig);
                accessKeyField.setDisable(usingSavedConfig);
                secretKeyField.setDisable(usingSavedConfig);
                endpointField.setDisable(usingSavedConfig);
                saveConfigButton.setDisable(usingSavedConfig);
                saveStatus.setText("");
            }
        );

        //grouping fields that will dissapear on the google drive page as a single node
        javafx.scene.Node[] s3Fields = {akLabel, accessKeyField, skLabel, secretKeyField, epLabel, endpointField};
        for (javafx.scene.Node field : s3Fields){
            field.managedProperty().bind(field.visibleProperty());
        }
        
        driveLetter.setPromptText("Drive Letter");
        driveName.setPromptText("Drive Name");
        accessKeyField.setPromptText("Access Key ID");
        secretKeyField.setPromptText("Secret Access Key");
        endpointField.setPromptText("http://IP:8333");

        driveName.setPrefColumnCount(10);

        HBox formButtons = new HBox(10, saveConfigButton, mountButton);
        formButtons.setAlignment(Pos.CENTER_LEFT);

        mountGrid.addRow(0, new Label("Saved configuration:"), savedConfigDropdown);
        mountGrid.addRow(1, dlLabel, driveLetter);
        mountGrid.addRow(2, dnLabel, driveName);
        mountGrid.addRow(3, akLabel, accessKeyField);
        mountGrid.addRow(4, skLabel, secretKeyField);
        mountGrid.addRow(5, epLabel, endpointField);
        mountGrid.addRow(6, googleLabel);
        mountGrid.addRow(7, formButtons);
        mountGrid.add(saveStatus, 0, 8, 2, 1);
        saveStatus.setWrapText(true);

        //save Configuration -> savedConfigs/[driveName]-config.conf
        EventHandler<ActionEvent> prepareConfig = event -> {
            boolean savingProfile = event.getSource() == saveConfigButton;
            String selectedLetter = driveLetter.getValue();
            String selectedConfig = savedConfigDropdown.getValue();
            String expectedType =
                "test-mount-config.conf".equals(configFileName.get())
                    ? "s3" : "drive";

            //saving a reusable profile does not require a free drive letter.
            if (!savingProfile && selectedLetter == null) {
                saveStatus.setText("Please select an available drive letter.");
                return;
            }

            //saved profile is copied unchanged, preserving tokens and other settings that are not represented by the manual form fields.
            if (!savingProfile && selectedConfig != null
                    && !NEW_CONFIG.equals(selectedConfig)) {
                try {
                    Path sourceFile = savedConfigsDir.resolve(selectedConfig);
                    Path destination = copySavedConfig(sourceFile, expectedType);
                    saveStatus.setText(
                        "Configuration prepared: " + destination.getFileName()
                    );
                } catch (IOException exception) {
                    saveStatus.setText(
                        "Could not load configuration: " + exception.getMessage()
                    );
                }
                return;
            }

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
                saveStatus.setText(
                    "Drive name cannot contain brackets or line breaks."
                );
                return;
            }

            if (savingProfile && !mountName.matches("[A-Za-z0-9_-]+")) {
                saveStatus.setText(
                    "Saved config names can contain letters, numbers, - and _."
                );
                return;
            }

            //keep each setting on a single line in the config file.
            if (accessKey.contains("\n") || accessKey.contains("\r")
                    || secretKey.contains("\n") || secretKey.contains("\r")
                    || endpoint.contains("\n") || endpoint.contains("\r")) {
                saveStatus.setText("Configuration values cannot contain line breaks.");
                return;
            }

            String config;

            if ("s3".equals(expectedType)) {
                config =
                    "[" + mountName + "]\n" +
                    "type = s3\n" +
                    "provider = Other\n" +
                    "access_key_id = " + accessKey + "\n" +
                    "secret_access_key = " + secretKey + "\n" +
                    "endpoint = http://IP:" + endpoint + "\n";
            } else {
                config =
                    "[" + mountName + "]\n" +
                    "type = drive\n" +
                    "scope = drive\n" +
                    "metadata_labels = read,write\n" +
                    "secret_access_key = Google Drive\n" +
                    "token = \n" +
                    "team_drive = \n" +
                    "client_id = ";
            }

            Path outputFile = savingProfile
                ? savedConfigsDir.resolve(mountName + "-config.conf")
                : Path.of(configFileName.get()).toAbsolutePath();

            try {
                if (savingProfile) {
                    Files.createDirectories(savedConfigsDir);
                }
                Files.writeString(outputFile, config);

                if (savingProfile) {
                    refreshSavedConfigs(
                        savedConfigDropdown, savedConfigsDir,
                        expectedType, saveStatus
                    );
                    String refreshMessage = saveStatus.getText();
                    saveStatus.setText("Saved profile: " + outputFile
                        + (refreshMessage.isEmpty() ? "" : "\n" + refreshMessage));
                } else {
                    saveStatus.setText("Configuration prepared: " + outputFile);
                }
            } catch (IOException exception) {
                saveStatus.setText(
                    "Could not save configuration: " + exception.getMessage()
                );
            }
        };

        mountButton.setOnAction(prepareConfig);
        saveConfigButton.setOnAction(prepareConfig);

        //runnable that cleares out all user inputs
        Runnable clearMountInputs = () ->{
            driveName.clear();
            accessKeyField.clear();
            secretKeyField.clear();
            endpointField.clear();

            //resetting driveLetter
            driveLetter.getSelectionModel().clearSelection();
            driveLetter.setValue(null);

            if(!driveLetter.getItems().isEmpty()){
                driveLetter.getSelectionModel().selectLast();
            }

            savedConfigDropdown.getSelectionModel().select(NEW_CONFIG);
            saveStatus.setText("");
        };

        //button Navigation for Mounting Screen
        testDriveButton.setOnAction(event -> {
            clearMountInputs.run();
            for (javafx.scene.Node field : s3Fields){
                field.setVisible(true);
            }
            googleLabel.setVisible(false);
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
            googleLabel.setVisible(true); 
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


        //Mounted Drives Screen
        mountedDriveViewer mountedScreen = new mountedDriveViewer();


        //top menu buttons
        Button homeButton = new Button("Home");
        Button tutorialButton = new Button("Tutorial");
        Button mountingButton = new Button("Mount a Drive");
        Button mountedButton = new Button("Mounted Drives");
        Button backButton = new Button("Back");
        Button exitButton = new Button("Exit");

        backButton.setDisable(true);
        root.centerProperty().addListener((observable, oldScreen, newScreen) -> {backButton.setDisable(screenHistory.isEmpty());});

        //spacer that pushes the exit button all the way to the right
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox topMenu = new HBox(10, homeButton, tutorialButton, mountingButton, mountedButton, spacer, backButton, exitButton);
        topMenu.setPadding(new Insets(15));
        topMenu.setAlignment(Pos.CENTER_LEFT);
        topMenu.setStyle("-fx-background-color: #008db8dc;");

        //setting Shared button actions
        EventHandler<ActionEvent> openTutorial = event -> {navigateTo(root, tutorialScreen, screenHistory);};
        EventHandler<ActionEvent> openMounting = event -> {
            clearMountInputs.run();
            googleLabel.setVisible(false);

            driveLetter.getSelectionModel().clearSelection();
            driveLetter.setValue(null);
            driveLetter.getItems().clear();
            driveLetter.setDisable(true);

            try {
                driveLetter.getItems().setAll(driveLetterTest.getAvailableDriveLetters());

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

        //other Navigation Actions
        homeButton.setOnAction(event -> navigateTo(root, homeScreen, screenHistory));
        tutorialButton.setOnAction(openTutorial);
        hsTutorialButton.setOnAction(openTutorial);
        mountingButton.setOnAction(openMounting);
        hsMountButton.setOnAction(openMounting);
        mountedButton.setOnAction(openMounted);
        hsMountedButton.setOnAction(openMounted);
        backButton.setOnAction(event -> {
            goBack(root, screenHistory);

            // Welcome has no top menu
            if (root.getCenter() == welcomeScreen) {
                root.setTop(null);
            }
        });
        exitButton.setOnAction(event -> primaryStage.close());

        startButton.setOnAction(event -> {navigateTo(root, homeScreen, screenHistory); root.setTop(topMenu);});

        //show welcome screen without the menu on startup
        root.setTop(null);
        root.setCenter(welcomeScreen);

        Scene scene = new Scene(root, 1500, 900);
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private void navigateTo(BorderPane root, Node nextScreen, Deque<Node> history){
        Node currentScreen = root.getCenter();

        //avoiding duplicating the current screen
        if(currentScreen == nextScreen){
            return;
        }

        if(currentScreen != null){
            history.push(currentScreen);
        }

        root.setCenter(nextScreen);
    }

    private void goBack(BorderPane root, Deque<Node> history){
        if(!history.isEmpty()){
            root.setCenter(history.pop());
        }
    }

    //method for creating screen titles
    private Label createTitle(String text){
        Label title = new Label(text);
        title.setStyle(
            "-fx-font-size: 24px;" +
            "-fx-font-weight: bold;"
        );

        return title;
    }

    //accept one supported drive section per saved file.
    private String readConfigType(Path source) throws IOException {
        String contents = Files.readString(source);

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

    private Path copySavedConfig(Path source, String expectedType) throws IOException {
        String type = readConfigType(source);
        if (!expectedType.equals(type)) {
            throw new IOException("This config does not match the selected drive type.");
        }

        Path destination = Path.of(
            "s3".equals(type)
                ? "test-mount-config.conf" : "google-mount-config.conf"
        ).toAbsolutePath();

        if (!Files.exists(destination) || !Files.isSameFile(source, destination)) {
            Files.copy(source, destination, StandardCopyOption.REPLACE_EXISTING);
        }
        return destination;
    }


    public static void main(String[] args) {
        launch(args);
    }
}