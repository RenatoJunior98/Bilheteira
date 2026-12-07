package application;

import java.io.IOException;

import bilheteira.controllers.MainStageController;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

/**
 * Entry point. Each screen is an FXML file under resources/application/view opened in its own window.
 *
 * @author Ricardo Cruz and Renato Júnior
 */
public class Main extends Application {

	@Override
	public void start(Stage primaryStage) {
		try {
			openWindow("view/MainStage.fxml", new MainStageController());
		} catch (IOException e) {
			Dialogs.unexpected(e);
		}
	}

	public static void main(String[] args) {
		launch(args);
	}

	/** Opens an FXML screen in a new window with the given controller and returns the window. */
	public static Stage openWindow(String fxmlLocation, Object controller) throws IOException {
		FXMLLoader loader = new FXMLLoader(Main.class.getResource(fxmlLocation));
		loader.setController(controller);
		Stage stage = new Stage();
		stage.getIcons().add(new Image(Main.class.getResourceAsStream("18216.png")));
		stage.setTitle("Bilheteira");
		Scene scene = new Scene(loader.load());
		scene.getStylesheets().add(Main.class.getResource("application.css").toExternalForm());
		stage.setScene(scene);
		stage.show();
		return stage;
	}

	/** Closes the window that contains the given control. */
	public static void closeWindowOf(Node node) {
		((Stage) node.getScene().getWindow()).close();
	}
}
