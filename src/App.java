//importing javafx tools
import javafx.application.Application;
import javafx.scene.layout.BorderPane;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.Priority;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.stage.Stage;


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
            "-fx-text-fill: #000000;"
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

        Label homeDescription = new Label("<temp description text>");
        Button backButton = new Button("Back to Welcome");

        VBox homeContent = new VBox(15, homeDescription, backButton);
        homeContent.setAlignment(Pos.CENTER);

        BorderPane homeScreen = new BorderPane();
        homeScreen.setPadding(new Insets(20));
        homeScreen.setTop(homeTitle);
        homeScreen.setCenter(homeContent);

        BorderPane.setAlignment(homeTitle, Pos.TOP_LEFT);


        //Tutorial Screen
        Label tutorialTitle = new Label("Tutorial");
        tutorialTitle.setStyle(
            "fx-font-size: 54px;" +
            "-fx-font-weight: bold;"
        );

        Label tutorialDescription = new Label("<temp description text>");

        VBox tutorialContent = new VBox(15, tutorialTitle, tutorialDescription);
        tutorialContent.setAlignment(Pos.CENTER);

        BorderPane tutorialScreen = new BorderPane();
        tutorialScreen.setPadding(new Insets(20));
        tutorialScreen.setTop(tutorialTitle);
        tutorialScreen.setCenter(tutorialContent);

        BorderPane.setAlignment(tutorialTitle, Pos.TOP_LEFT);


        //Mounting Screen
        //TODO: Make & edit config files
        
        Label mountingTitle = new Label("Mount a Drive");
        mountingTitle.setStyle(
            "fx-font-size: 24px;" +
            "-fx-font-weight: bold;"
        );

        Label mountingDescription = new Label("<temp description text>");

        VBox mountingContent = new VBox(15, mountingTitle, mountingDescription);
        mountingContent.setAlignment(Pos.CENTER);

        BorderPane mountingScreen = new BorderPane();
        mountingScreen.setPadding(new Insets(20));
        mountingScreen.setTop(mountingTitle);
        mountingScreen.setCenter(mountingContent);

        BorderPane.setAlignment(mountingTitle, Pos.TOP_LEFT);

        //sidebar Menu
        //button layout: Button <example> = new Button("<text>");
        Button homeButton = new Button("Home");
        Button tutorialButton = new Button("Tutorial");
        Button mountingButton = new Button("Mount a Drive");
        Button exitButton = new Button("Exit");

        homeButton.setMaxWidth(Double.MAX_VALUE);
        tutorialButton.setMaxWidth(Double.MAX_VALUE);
        mountingButton.setMaxWidth(Double.MAX_VALUE);
        exitButton.setMaxWidth(Double.MAX_VALUE);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox sidebar = new VBox(10, homeButton, tutorialButton, mountingButton, spacer, exitButton);
        sidebar.setPadding(new Insets(15));
        sidebar.setPrefWidth(130);
        sidebar.setStyle("-fx-background-color: #616061dc");

        //Navigation
        homeButton.setOnAction(event -> root.setCenter(homeScreen));
        tutorialButton.setOnAction(event -> root.setCenter(tutorialScreen));
        mountingButton.setOnAction(event -> root.setCenter(mountingScreen));
        exitButton.setOnAction(event -> primaryStage.close());

        startButton.setOnAction(event -> {
            root.setCenter(homeScreen); 
            root.setLeft(sidebar);
        });
        backButton.setOnAction(event -> {
            root.setCenter(welcomeScreen); 
            root.setLeft(null);
        });


        //show welcome screen on startup
        root.setLeft(null);
        root.setCenter(welcomeScreen);

        Scene scene = new Scene(root, 500, 300);
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}