package bilheteira;

import static bilheteira.DatabaseTestSupport.ADMIN;
import static bilheteira.DatabaseTestSupport.ANA;
import static bilheteira.DatabaseTestSupport.BRUNO;
import static bilheteira.DatabaseTestSupport.EVENTO_FUTURO;
import static bilheteira.DatabaseTestSupport.EVENTO_PASSADO;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import bilheteira.dao.EventDAO;
import bilheteira.dao.TicketDAO;
import bilheteira.models.Purchase;
import bilheteira.service.BusinessException;
import bilheteira.service.TicketCodes;

class TicketDAOTest {

	@BeforeEach
	void setUp() throws Exception {
		DatabaseTestSupport.resetDatabase();
	}

	@Test
	void buyReturnsUniqueRandomCodesAndZonePrice() throws Exception {
		Purchase p = TicketDAO.buy(ANA, EVENTO_FUTURO, 2, 5);
		assertEquals(5, p.codigos().size());
		assertEquals(5, new HashSet<>(p.codigos()).size());
		p.codigos().forEach(c -> assertNotNull(TicketCodes.normalize(c)));
		assertEquals(new BigDecimal("10.00"), p.precoUnitario()); // 10.00 × 1.0
		assertEquals(new BigDecimal("50.00"), p.precoTotal());
	}

	@Test
	void cannotBuyMoreSeatsThanAreLeft() throws Exception {
		TicketDAO.buy(ANA, EVENTO_FUTURO, 1, 2); // zone 1 has 3 seats
		BusinessException e = assertThrows(BusinessException.class, () -> TicketDAO.buy(BRUNO, EVENTO_FUTURO, 1, 2));
		assertTrue(e.getMessage().contains("Só restam 1"));
		TicketDAO.buy(BRUNO, EVENTO_FUTURO, 1, 1); // the last seat is still sellable
		assertEquals(0, EventDAO.seatsByZone(EVENTO_FUTURO).get(1));
	}

	@Test
	void cannotBuyInClosedZoneOrPastEventOrWithoutLogin() {
		assertThrows(BusinessException.class, () -> TicketDAO.buy(ANA, EVENTO_FUTURO, 3, 1)); // zone 3 closed
		assertThrows(BusinessException.class, () -> TicketDAO.buy(ANA, EVENTO_PASSADO, 2, 1));
		assertThrows(BusinessException.class, () -> TicketDAO.buy(null, EVENTO_FUTURO, 2, 1));
		assertThrows(BusinessException.class, () -> TicketDAO.buy(ANA, EVENTO_FUTURO, 2, 0));
		assertThrows(BusinessException.class, () -> TicketDAO.buy(ANA, EVENTO_FUTURO, 2, 16));
	}

	@Test
	void ownerCanRefundOnceAndSeatIsReleased() throws Exception {
		String codigo = TicketDAO.buy(ANA, EVENTO_FUTURO, 1, 1).codigos().get(0);
		assertEquals(2, EventDAO.seatsByZone(EVENTO_FUTURO).get(1));

		assertEquals(new BigDecimal("15.00"), TicketDAO.refund(ANA, codigo.toLowerCase())); // 10.00 × 1.5
		assertEquals(3, EventDAO.seatsByZone(EVENTO_FUTURO).get(1));

		BusinessException again = assertThrows(BusinessException.class, () -> TicketDAO.refund(ANA, codigo));
		assertTrue(again.getMessage().contains("já foi devolvido"));
	}

	@Test
	void cannotRefundSomeoneElsesTicketAndErrorDoesNotRevealIt() throws Exception {
		String codigo = TicketDAO.buy(ANA, EVENTO_FUTURO, 2, 1).codigos().get(0);
		BusinessException e = assertThrows(BusinessException.class, () -> TicketDAO.refund(BRUNO, codigo));
		assertEquals("Bilhete não encontrado.", e.getMessage());
		BusinessException unknown = assertThrows(BusinessException.class, () -> TicketDAO.refund(BRUNO, "ABCDEFGHJK"));
		assertEquals(e.getMessage(), unknown.getMessage());
	}

	@Test
	void adminCanRefundAnyTicket() throws Exception {
		String codigo = TicketDAO.buy(ANA, EVENTO_FUTURO, 2, 1).codigos().get(0);
		assertEquals(new BigDecimal("10.00"), TicketDAO.refund(ADMIN, codigo));
	}

	@Test
	void cannotRefundAfterTheEvent() throws Exception {
		DatabaseTestSupport.insertTicket("PASTEVENT2", ANA.id(), EVENTO_PASSADO, 2);
		assertThrows(BusinessException.class, () -> TicketDAO.refund(ANA, "PASTEVENT2"));
	}

	@Test
	void rejectsMalformedCodesBeforeTouchingTheDatabase() {
		assertThrows(BusinessException.class, () -> TicketDAO.refund(ANA, "1' OR '1'='1"));
		assertThrows(BusinessException.class, () -> TicketDAO.refund(ANA, "12345"));
	}

	@Test
	void seatsByZoneMarksClosedZones() throws Exception {
		Map<Integer, Integer> seats = EventDAO.seatsByZone(EVENTO_FUTURO);
		assertEquals(Map.of(1, 3, 2, 100, 3, EventDAO.ZONA_FECHADA), seats);
	}
}
