package bilheteira.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Database access. Connection settings come from environment variables
 * (BILHETEIRA_DB_URL, BILHETEIRA_DB_USER, BILHETEIRA_DB_PASSWORD), never from source code.
 * Each operation opens its own connection and closes it with try-with-resources.
 */
public final class Database {

	private static String url = env("BILHETEIRA_DB_URL", "jdbc:mysql://localhost:3306/bilheteira");
	private static String user = env("BILHETEIRA_DB_USER", "bilheteira");
	private static String password = env("BILHETEIRA_DB_PASSWORD", "");

	private Database() {
	}

	private static String env(String name, String fallback) {
		String value = System.getenv(name);
		return value == null || value.isBlank() ? fallback : value;
	}

	/** Used by the tests to point the app at an in-memory database. */
	public static void configure(String url, String user, String password) {
		Database.url = url;
		Database.user = user;
		Database.password = password;
	}

	public static Connection getConnection() throws SQLException {
		return DriverManager.getConnection(url, user, password);
	}

	@FunctionalInterface
	public interface SqlWork<T> {
		T run(Connection connection) throws SQLException;
	}

	/** Runs the work in one transaction: commit on success, rollback on any exception. */
	public static <T> T inTransaction(SqlWork<T> work) throws SQLException {
		try (Connection connection = getConnection()) {
			connection.setAutoCommit(false);
			try {
				T result = work.run(connection);
				connection.commit();
				return result;
			} catch (SQLException | RuntimeException e) {
				connection.rollback();
				throw e;
			}
		}
	}
}
