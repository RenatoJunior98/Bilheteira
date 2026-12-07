package bilheteira.security;

import java.util.Optional;

import bilheteira.models.User;

/** The user logged in to this desktop session. */
public final class Session {

	private static User currentUser;

	private Session() {
	}

	public static void login(User user) {
		currentUser = user;
	}

	public static void logout() {
		currentUser = null;
	}

	public static Optional<User> currentUser() {
		return Optional.ofNullable(currentUser);
	}
}
