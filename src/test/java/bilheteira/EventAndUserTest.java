package bilheteira;

import static bilheteira.DatabaseTestSupport.ADMIN;
import static bilheteira.DatabaseTestSupport.ANA;
import static bilheteira.DatabaseTestSupport.EVENTO_FUTURO;
import static bilheteira.DatabaseTestSupport.PASSWORD;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import bilheteira.dao.EventDAO;
import bilheteira.dao.TicketDAO;
import bilheteira.dao.UserDAO;
import bilheteira.db.Database;
import bilheteira.models.Event;
import bilheteira.models.Role;
import bilheteira.service.BusinessException;
import bilheteira.service.TicketCodes;

class EventAndUserTest {

	private static final LocalDateTime NEXT_MONTH = LocalDateTime.now().plusMonths(1);

	@BeforeEach
	void setUp() throws Exception {
		DatabaseTestSupport.resetDatabase();
	}

	// ---- authentication ----

	@Test
	void loginNeedsUsernameAndPassword() throws Exception {
		assertEquals(Role.ADMIN, UserDAO.authenticate("admin", PASSWORD).orElseThrow().role());
		assertTrue(UserDAO.authenticate("admin", "wrong").isEmpty());
		assertTrue(UserDAO.authenticate("nobody", PASSWORD).isEmpty());
		// the old app identified users by password alone
		assertTrue(UserDAO.authenticate("", PASSWORD).isEmpty());
	}

	@Test
	void sqlInjectionInUsernameDoesNotLogIn() throws Exception {
		assertTrue(UserDAO.authenticate("admin' --", "x").isEmpty());
		assertTrue(UserDAO.authenticate("' OR '1'='1", "' OR '1'='1").isEmpty());
	}

	@Test
	void createdUsersHaveBcryptHashesNotPasswords() throws Exception {
		int id = UserDAO.create("carla", "carla@x.pt", "s3cret-pass", Role.USER);
		try (Connection conn = Database.getConnection();
				PreparedStatement st = conn.prepareStatement("SELECT passHash FROM utilizador WHERE userID = ?")) {
			st.setInt(1, id);
			try (ResultSet rs = st.executeQuery()) {
				rs.next();
				String hash = rs.getString(1);
				assertTrue(hash.startsWith("$2a$12$"));
				assertFalse(hash.contains("s3cret-pass"));
			}
		}
		assertTrue(UserDAO.authenticate("carla", "s3cret-pass").isPresent());
	}

	// ---- events ----

	@Test
	void onlyAdminsCanCreateEvents() {
		assertThrows(BusinessException.class,
				() -> EventDAO.create(ANA, "Concerto", NEXT_MONTH, new BigDecimal("20"), Set.of()));
		assertThrows(BusinessException.class,
				() -> EventDAO.create(null, "Concerto", NEXT_MONTH, new BigDecimal("20"), Set.of()));
	}

	/** Regression test: the old static zone list inserted every zone twice from the second event on. */
	@Test
	void eachNewEventGetsEachZoneExactlyOnce() throws Exception {
		int a = EventDAO.create(ADMIN, "Concerto A", NEXT_MONTH, new BigDecimal("20"), Set.of(2));
		int b = EventDAO.create(ADMIN, "Concerto B", NEXT_MONTH, new BigDecimal("20"), Set.of());
		assertEquals(3, EventDAO.seatsByZone(a).size());
		assertEquals(3, EventDAO.seatsByZone(b).size());
		assertEquals(EventDAO.ZONA_FECHADA, EventDAO.seatsByZone(a).get(2));
	}

	@Test
	void invalidEventsAreRejected() {
		BigDecimal preco = new BigDecimal("20");
		assertThrows(BusinessException.class, () -> EventDAO.create(ADMIN, " ", NEXT_MONTH, preco, Set.of()));
		assertThrows(BusinessException.class,
				() -> EventDAO.create(ADMIN, "Ontem", LocalDateTime.now().minusDays(1), preco, Set.of()));
		assertThrows(BusinessException.class,
				() -> EventDAO.create(ADMIN, "Grátis", NEXT_MONTH, BigDecimal.ZERO, Set.of()));
		assertThrows(BusinessException.class,
				() -> EventDAO.create(ADMIN, "Fechado", NEXT_MONTH, preco, Set.of(1, 2, 3)));
		assertThrows(BusinessException.class,
				() -> EventDAO.create(ADMIN, "Zona 99", NEXT_MONTH, preco, Set.of(99)));
	}

	@Test
	void eventListShowsOnlyUpcomingEventsWithFreeSeats() throws Exception {
		TicketDAO.buy(ANA, EVENTO_FUTURO, 2, 4);
		List<Event> events = EventDAO.listUpcoming();
		assertEquals(1, events.size());
		assertEquals(EVENTO_FUTURO, events.get(0).eventoID());
		assertEquals(3 + 100 - 4, events.get(0).lugaresDisponiveis()); // zone 3 is closed
	}

	// ---- ticket codes ----

	@Test
	void ticketCodesAreRandomAndUnambiguous() {
		for (int i = 0; i < 500; i++) {
			String code = TicketCodes.generate();
			assertEquals(TicketCodes.LENGTH, code.length());
			assertTrue(code.chars().noneMatch(c -> "01IO".indexOf(c) >= 0));
		}
		assertEquals("ABCDEFGHJK", TicketCodes.normalize("  abcdefghjk "));
		assertEquals(null, TicketCodes.normalize("ABCDEFGHJ0"));
	}
}
