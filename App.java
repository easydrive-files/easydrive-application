//importing tools & utils used
import javafx.application.Application;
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
import java.util.TreeSet;
import java.util.Locale;


public class App extends Application{
    
    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("EasyDrive");

        //Main Layout
        BorderPane root= new BorderPane();


        //Welcome Screen
        Label welcomeLabel = new Label("Welcome to EasyDrive!");
        welcomeLabel.setStyle(
            "-fx-font-size: 24px;" +
            "-fx-font-weight: bold;" +
            "-fx-text-fill: #d31e1e;"
        );

        Button startButton = new Button("Enter");
        startButton.setPrefWidth(140);
        startButton.setStyle("-fx-font-size: 16px;");

        VBox welcomeScreen = new VBox(15, welcomeLabel, startButton);
        welcomeScreen.setAlignment(Pos.CENTER);


        //Home Screen
        Label homeTitle = new Label("EasyDrive Home");
        homeTitle.setStyle(
            "-fx-font-size: 24px;" +
            "-fx-font-weight: bold;"
        );

        Button hsTutorialButton = new Button("Tutorial");
        Button hsMountButton = new Button("Mount a Drive");

        HBox homeContent = new HBox(10, hsTutorialButton, hsMountButton);
        homeContent.setPadding(new Insets(20));
        homeContent.setPrefWidth(130);
        homeContent.setAlignment(Pos.CENTER);

        BorderPane homeScreen = new BorderPane();
        homeScreen.setPadding(new Insets(20));
        homeScreen.setTop(homeTitle);
        homeScreen.setCenter(homeContent);

        BorderPane.setAlignment(homeTitle, Pos.TOP_LEFT);

        //tutorial Screen
        Label tutorialTitle = new Label("Tutorial");
        tutorialTitle.setStyle(
            "-fx-font-size: 24px;" +
            "-fx-font-weight: bold;"
        );

        Label tutorialDescription = new Label("<temp description text>");

        VBox tutorialContent = new VBox(15, tutorialDescription);
        tutorialContent.setAlignment(Pos.CENTER);

        BorderPane tutorialScreen = new BorderPane();
        tutorialScreen.setPadding(new Insets(20));
        tutorialScreen.setTop(tutorialTitle);
        tutorialScreen.setCenter(tutorialContent);

        BorderPane.setAlignment(tutorialTitle, Pos.TOP_LEFT);


        //Mounting Screen
        //to do: Make & edit config files
        
        Label mountingTitle = new Label("Mount a Drive");
        mountingTitle.setStyle(
            "-fx-font-size: 24px;" +
            "-fx-font-weight: bold;"
        );

        Label mountingDescription = new Label("What type of Drive would you like to mount?");

        //Drive Options
        Button testDriveButton = new Button("Test Drive");
        testDriveButton.setPrefWidth(100);
        testDriveButton.setPrefHeight(100);

        Button googleDriveButton = new Button("Google Drive");
        googleDriveButton.setPrefWidth(100);
        googleDriveButton.setPrefHeight(100);
        

        HBox driveOptions = new HBox(10, testDriveButton, googleDriveButton);
        driveOptions.setAlignment(Pos.CENTER);

        //Inputs for the user, changes based on what Drive option the user chooses
        GridPane mountGrid = new GridPane();
        mountGrid.setPadding(new Insets(10,10,10,10));
        mountGrid.setVgap(5);
        mountGrid.setHgap(5);

        ObservableList<String> driveLetters = FXCollections.observableArrayList();

        final ComboBox<String> driveLetter = new ComboBox<>(driveLetters);
        final TextField driveName = new TextField();
        final TextField accessKeyField = new TextField();
        final PasswordField secretKeyField = new PasswordField();
        final TextField endpointField = new TextField();
        final Label googleLabel = new Label("You have selected the Google Drive Option");
        googleLabel.setVisible(false);
        googleLabel.managedProperty().bind(googleLabel.visibleProperty());

        Button saveButton = new Button("Save Configuration");
        Label saveStatus = new Label();

        //grouping fields that will dissapear on the google drive page as a single node
        javafx.scene.Node[] s3Fields = { accessKeyField, secretKeyField, endpointField};
        for (javafx.scene.Node field : s3Fields){
            field.managedProperty().bind(field.visibleProperty());
        }
        
        driveLetter.setPromptText("Drive Letter");
        driveName.setPromptText("Drive Name");
        accessKeyField.setPromptText("Access Key ID");
        secretKeyField.setPromptText("Secret Access Key");
        endpointField.setPromptText("http://IP:8333");

        driveName.setPrefColumnCount(10);
        
        driveName.getText();

        GridPane.setConstraints(driveLetter, 0, 0);
        GridPane.setConstraints(driveName, 0, 1);
        GridPane.setConstraints(accessKeyField, 0, 2);
        GridPane.setConstraints(secretKeyField, 0, 3);
        GridPane.setConstraints(endpointField, 0, 4);
        GridPane.setConstraints(saveButton, 0, 5);
        GridPane.setConstraints(googleLabel, 1, 6);

        mountGrid.getChildren().add(driveLetter);
        mountGrid.getChildren().add(driveName);
        mountGrid.getChildren().add(googleLabel);
        mountGrid.getChildren().add(accessKeyField);
        mountGrid.getChildren().add(secretKeyField);
        mountGrid.getChildren().add(endpointField);
        mountGrid.getChildren().add(saveButton);
        mountGrid.add(saveStatus, 1, 7, 2, 1);


        saveButton.setOnAction(event -> {
            String mountName = driveName.getText().trim();
            String accessKey = accessKeyField.getText().trim();
            String secretKey = secretKeyField.getText();
            String endpoint = endpointField.getText().trim();
            String selectedLetter = driveLetter.getValue();

            if (selectedLetter == null) {
                saveStatus.setText("Please select an available drive letter.");
                return;
            }

            if (mountName.isEmpty()) {
                saveStatus.setText("Please enter a drive name.");
                return;
            }

            //preventing the mountName from breaking the configuration format
            if (mountName.contains("[") || mountName.contains("]") || mountName.contains("\n") || mountName.contains("\r")) {
                saveStatus.setText("Drive name cannot contain brackets or line breaks.");
                return;
            }

            String config =
                "[" + mountName + "]\n" +
                "type = s3\n" +
                "provider = Other\n" +
                "access_key_id = " + accessKey + "\n" +
                "secret_access_key = " + secretKey + "\n" +
                "endpoint = http://IP:" + endpoint + "\n";

            Path outputFile = Path.of("mount-config.txt");

            try {
                Files.writeString(outputFile, config);
                saveStatus.setText(
                    "Saved to: " + outputFile.toAbsolutePath()
                );
            } catch (IOException exception) {
                saveStatus.setText(
                    "Could not save configuration: " + exception.getMessage()
                );
            }
        });
        

        //Button Navigation for Mounting Screen
        testDriveButton.setOnAction(event -> {
            for (javafx.scene.Node field : s3Fields){
                field.setVisible(true);
            }
            googleLabel.setVisible(false);
            saveStatus.setText("");
            root.setCenter(mountGrid);
        });
        googleDriveButton.setOnAction(event -> {
            for (javafx.scene.Node field :s3Fields){
                field.setVisible(false);
            }
            googleLabel.setVisible(true); 
            saveStatus.setText("");
            root.setCenter(mountGrid);
        });

        VBox mountingContent = new VBox(15, mountingDescription, driveOptions);
        mountingContent.setAlignment(Pos.CENTER);

        BorderPane mountingScreen = new BorderPane();
        mountingScreen.setPadding(new Insets(20));
        mountingScreen.setTop(mountingTitle);
        mountingScreen.setCenter(mountingContent);

        BorderPane.setAlignment(mountingTitle, Pos.TOP_LEFT);


        //top menu buttons
        Button homeButton = new Button("Home");
        Button tutorialButton = new Button("Tutorial");
        Button mountingButton = new Button("Mount a Drive");
        Button exitButton = new Button("Exit");

        //spacer that pushes the exit button all the way to the right
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox topMenu = new HBox(10, homeButton, tutorialButton, mountingButton, spacer, exitButton);
        topMenu.setPadding(new Insets(15));
        topMenu.setAlignment(Pos.CENTER_LEFT);
        topMenu.setStyle("-fx-background-color: #008db8dc;");

        //setting Shared button actions
        EventHandler<ActionEvent> openTutorial = event -> {root.setCenter(tutorialScreen);};
        EventHandler<ActionEvent> openMounting = event -> {root.setCenter(mountingScreen); googleLabel.setVisible(false); loadDriveLetters(driveLetter, saveStatus);};

        //other Navigation Actions
        homeButton.setOnAction(event -> root.setCenter(homeScreen));
        tutorialButton.setOnAction(openTutorial);
        hsTutorialButton.setOnAction(openTutorial);
        mountingButton.setOnAction(openMounting);
        hsMountButton.setOnAction(openMounting);
        exitButton.setOnAction(event -> primaryStage.close());

        startButton.setOnAction(event -> {root.setCenter(homeScreen); root.setTop(topMenu);});

        //show welcome screen without the menu on startup
        root.setTop(null);
        root.setCenter(welcomeScreen);

        Scene scene = new Scene(root, 1500, 900);
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    //method that reads from driveLetters.txt & provides the options within for the drive lettr dropdown
    private void loadDriveLetters(ComboBox<String> dropdown, Label statusLabel) {

        Path lettersFile = Path.of("driveLetters.txt");

        //clearing dropdown menu
        dropdown.getSelectionModel().clearSelection();
        dropdown.setValue(null);
        dropdown.getItems().clear();
        dropdown.setDisable(true);
        
        try {
            String contents = Files.readString(lettersFile);

            //sorting & removing duplicates
            TreeSet<String> letters = new TreeSet<>();

            for (String entry : contents.toUpperCase(Locale.ROOT).split("[,\\s]+")) {
                if (entry.matches("[A-Z]")) {
                    letters.add(entry);
                }
            }

            dropdown.getItems().setAll(letters);

            if (letters.isEmpty()) {
                statusLabel.setText("No drive letters available.");
            } else {
                dropdown.setDisable(false);
                dropdown.getSelectionModel().selectLast();
                statusLabel.setText("");
            }

        } 
        
        catch (IOException exception) {
            statusLabel.setText(
                "Could not read: " + lettersFile.toAbsolutePath()
            );
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}