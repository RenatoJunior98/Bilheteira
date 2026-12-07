package bilheteira.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

import bilheteira.db.Database;
import bilheteira.models.Role;
import bilheteira.models.User;
import bilheteira.security.Passwords;

/**
 * Users and authentication. Replaces the old scheme where a shared hardcoded password
 * ("admin") unlocked event creation and the user was looked up by password alone.
 */
public final class UserDAO {

	/** Checked when the username doesn't exist, so failed logins take the same time either way. */
	private static final String DUMMY_HASH = Passwords.hash("timing-equaliser");

	private UserDAO() {
	}

	public static Optional<User> authenticate(String username, String password) throws SQLException {
		if (username == null || password == null || username.isBlank()) {
			return Optional.empty();
		}
		String sql = "SELECT userID, username, passHash, role FROM utilizador WHERE username = ?";
		try (Connection conn = Database.getConnection(); PreparedStatement st = conn.prepareStatement(sql)) {
			st.setString(1, username.trim());
			try (ResultSet rs = st.executeQuery()) {
				if (!rs.next()) {
					Passwords.verify(password, DUMMY_HASH);
					return Optional.empty();
				}
				if (!Passwords.verify(password, rs.getString("passHash"))) {
					return Optional.empty();
				}
				return Optional.of(new User(rs.getInt("userID"), rs.getString("username"), Role.valueOf(rs.getString("role"))));
			}
		}
	}

	/** Creates a user with a bcrypt-hashed password; returns the new ID. */
	public static int create(String username, String email, String password, Role role) throws SQLException {
		String sql = "INSERT INTO utilizador (username, email, passHash, role) VALUES (?, ?, ?, ?)";
		try (Connection conn = Database.getConnection();
				PreparedStatement st = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
			st.setString(1, username);
			st.setString(2, email);
			st.setString(3, Passwords.hash(password));
			st.setString(4, role.name());
			st.executeUpdate();
			try (ResultSet keys = st.getGeneratedKeys()) {
				keys.next();
				return keys.getInt(1);
			}
		}
	}
}
