package bilheteira.controllers;

import java.io.IOException;

import application.Dialogs;
import application.Main;
import bilheteira.models.User;
import bilheteira.security.Session;
import javafx.fxml.FXML;

/** Main menu: buy tickets, create events (admins only), refund tickets. */
public class MainStageController {

	@FXML
	public void onViewEvents() {
		withLogin(user -> Main.openWindow("view/ViewEvents.fxml", new ViewEventsController()));
	}

	@FXML
	public void onCreateEvent() {
		withLogin(user -> {
			if (!user.isAdmin()) {
				Dialogs.error("Só administradores podem criar eventos.");
				return;
			}
			Main.openWindow("view/CreateEvent.fxml", new CreateEventController());
		});
	}

	@FXML
	public void onRefound() {
		withLogin(user -> Main.openWindow("view/Refund.fxml", new RefundController()));
	}

	@FunctionalInterface
	interface ScreenAction {
		void open(User user) throws IOException;
	}

	/** Runs the action now if someone is logged in, otherwise after a successful login. */
	private static void withLogin(ScreenAction action) {
		Runnable run = () -> {
			try {
				action.open(Session.currentUser().orElseThrow());
			} catch (IOException e) {
				Dialogs.unexpected(e);
			}
		};
		if (Session.currentUser().isPresent()) {
			run.run();
			return;
		}
		try {
			Main.openWindow("view/Login.fxml", new LoginController(run));
		} catch (IOException e) {
			Dialogs.unexpected(e);
		}
	}
}
