package bilheteira.models;

/** An authenticated user. Never holds the password or its hash. */
public record User(int id, String username, Role role) {

	public boolean isAdmin() {
		return role == Role.ADMIN;
	}
}
