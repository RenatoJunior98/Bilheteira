package application;

import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;

/** Message boxes, so errors are shown to the user instead of crashing the app. */
public final class Dialogs {

	private static final Logger LOG = Logger.getLogger(Dialogs.class.getName());

	private Dialogs() {
	}

	public static void error(String message) {
		show(AlertType.ERROR, message);
	}

	public static void info(String message) {
		show(AlertType.INFORMATION, message);
	}

	/** Logs the technical details and shows the user a generic message. */
	public static void unexpected(Exception e) {
		LOG.log(Level.SEVERE, "Unexpected error", e);
		error("Ocorreu um erro inesperado. Verifique a ligação à base de dados e tente novamente.");
	}

	private static void show(AlertType type, String message) {
		Alert alert = new Alert(type, message);
		alert.setHeaderText(null);
		alert.setTitle("Bilheteira");
		alert.showAndWait();
	}
}
