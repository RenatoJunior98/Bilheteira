package bilheteira;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;

import bilheteira.db.Database;
import bilheteira.models.Role;
import bilheteira.models.User;
import bilheteira.security.Passwords;

/** Fresh in-memory H2 database (MySQL mode) loaded with the real db/01-schema.sql. */
public final class DatabaseTestSupport {

	public static final String PASSWORD = "demo1234";
	private static final String HASH = Passwords.hash(PASSWORD);

	public static final User ADMIN = new User(1, "admin", Role.ADMIN);
	public static final User ANA = new User(2, "ana", Role.USER);
	public static final User BRUNO = new User(3, "bruno", Role.USER);

	/** Event 1 is in the future, event 2 already happened. */
	public static final int EVENTO_FUTURO = 1;
	public static final int EVENTO_PASSADO = 2;

	private DatabaseTestSupport() {
	}

	public static void resetDatabase() throws SQLException, IOException {
		Database.configure("jdbc:h2:mem:bilheteira;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
		String schema = Files.readString(Path.of("db", "01-schema.sql"), StandardCharsets.UTF_8);
		try (Connection conn = Database.getConnection(); Statement st = conn.createStatement()) {
			st.execute("DROP ALL OBJECTS");
			for (String sql : schema.replaceAll("(?m)^--.*$", "").split(";")) {
				if (!sql.isBlank()) {
					st.execute(sql);
				}
			}
			st.execute("INSERT INTO estadio (estadioID) VALUES (1)");
			// zone 1: 3 seats, rate 1.5 | zone 2: 100 seats, rate 1.0 | zone 3: 50 seats, rate 1.25
			st.execute("""
					INSERT INTO zona (zonaID, portao, taxa, lugaresTotalZona, estadioID_zona) VALUES
					(1, 1, 1.5, 3, 1), (2, 2, 1.0, 100, 1), (3, 3, 1.25, 50, 1)""");
			st.execute("INSERT INTO utilizador (userID, username, email, passHash, role) VALUES "
					+ "(1, 'admin', 'a@x.pt', '" + HASH + "', 'ADMIN'), "
					+ "(2, 'ana', 'b@x.pt', '" + HASH + "', 'USER'), "
					+ "(3, 'bruno', 'c@x.pt', '" + HASH + "', 'USER')");
		}
		insertEvent(EVENTO_FUTURO, LocalDateTime.now().plusDays(30), 3);
		insertEvent(EVENTO_PASSADO, LocalDateTime.now().minusDays(1), null);
	}

	/** Inserts an event with all zones attached; closedZone (nullable) is closed for this event. */
	private static void insertEvent(int id, LocalDateTime dia, Integer closedZone) throws SQLException {
		try (Connection conn = Database.getConnection(); Statement st = conn.createStatement()) {
			st.execute("INSERT INTO evento (eventoID, nome, dia, precoBase) VALUES (" + id + ", 'Evento " + id + "', '"
					+ Timestamp.valueOf(dia) + "', 10.00)");
			for (int zona = 1; zona <= 3; zona++) {
				boolean closed = closedZone != null && closedZone == zona;
				st.execute("INSERT INTO evento_zona (eventoID_ev_zon, zonaID_ev_zon, isIndisponivel) VALUES (" + id
						+ ", " + zona + ", " + closed + ")");
			}
		}
	}

	/** Adds a sold ticket directly (used to set up tickets for past events). */
	public static void insertTicket(String codigo, int userID, int eventoID, int zonaID) throws SQLException {
		try (Connection conn = Database.getConnection(); Statement st = conn.createStatement()) {
			st.execute("INSERT INTO bilhete (codigo, userID_bilhete, eventoZonaID_bilhete) "
					+ "SELECT '" + codigo + "', " + userID + ", eventoZonaID FROM evento_zona "
					+ "WHERE eventoID_ev_zon = " + eventoID + " AND zonaID_ev_zon = " + zonaID);
		}
	}
}
