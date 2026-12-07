package bilheteira.controllers;

import java.sql.SQLException;
import java.util.Optional;

import application.Dialogs;
import application.Main;
import bilheteira.dao.UserDAO;
import bilheteira.models.User;
import bilheteira.security.Session;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/** Username + password login (replaces the old shared hardcoded passwords). */
public class LoginController {

	private static final int MAX_ATTEMPTS = 5;

	@FXML
	private TextField username;
	@FXML
	private PasswordField password;
	@FXML
	private Button enterButton;

	private final Runnable onSuccess;
	private int failedAttempts;

	public LoginController(Runnable onSuccess) {
		this.onSuccess = onSuccess;
	}

	@FXML
	public void onEnterButtonClicked() {
		try {
			Optional<User> user = UserDAO.authenticate(username.getText(), password.getText());
			password.clear();
			if (user.isEmpty()) {
				failedAttempts++;
				if (failedAttempts >= MAX_ATTEMPTS) {
					Dialogs.error("Demasiadas tentativas falhadas.");
					Main.closeWindowOf(enterButton);
				} else {
					Dialogs.error("Username ou password incorretos.");
				}
				return;
			}
			Session.login(user.get());
			Main.closeWindowOf(enterButton);
			onSuccess.run();
		} catch (SQLException e) {
			Dialogs.unexpected(e);
		}
	}
}
