package bilheteira.dao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import bilheteira.db.Database;
import bilheteira.models.Purchase;
import bilheteira.models.User;
import bilheteira.service.BusinessException;
import bilheteira.service.TicketCodes;

public final class TicketDAO {

	public static final int MAX_BILHETES_POR_COMPRA = 15;
	private static final String NAO_ENCONTRADO = "Bilhete não encontrado.";

	private TicketDAO() {
	}

	/** Zone price = event base price × zone rate, rounded to cents. */
	static BigDecimal preco(BigDecimal precoBase, BigDecimal taxa) {
		return precoBase.multiply(taxa).setScale(2, RoundingMode.HALF_UP);
	}

	/**
	 * Buys tickets in one transaction. The event-zone row is locked (SELECT ... FOR UPDATE)
	 * while seats are counted, so two buyers can't both take the last seats.
	 * The old version had no capacity check at all.
	 */
	public static Purchase buy(User user, int eventoID, int zonaID, int quantidade) throws SQLException {
		if (user == null) {
			throw new BusinessException("Inicie sessão para comprar bilhetes.");
		}
		if (quantidade < 1 || quantidade > MAX_BILHETES_POR_COMPRA) {
			throw new BusinessException("Pode comprar entre 1 e " + MAX_BILHETES_POR_COMPRA + " bilhetes de cada vez.");
		}

		return Database.inTransaction(conn -> {
			int eventoZonaID;
			try (PreparedStatement st = conn.prepareStatement("""
					SELECT eventoZonaID, isIndisponivel FROM evento_zona
					WHERE eventoID_ev_zon = ? AND zonaID_ev_zon = ? FOR UPDATE""")) {
				st.setInt(1, eventoID);
				st.setInt(2, zonaID);
				try (ResultSet rs = st.executeQuery()) {
					if (!rs.next() || rs.getBoolean("isIndisponivel")) {
						throw new BusinessException("Esta zona não está disponível para este evento.");
					}
					eventoZonaID = rs.getInt("eventoZonaID");
				}
			}

			BigDecimal precoUnitario;
			int lugaresTotal;
			int portao;
			try (PreparedStatement st = conn.prepareStatement("""
					SELECT e.dia, e.precoBase, z.taxa, z.lugaresTotalZona, z.portao
					FROM evento e, zona z WHERE e.eventoID = ? AND z.zonaID = ?""")) {
				st.setInt(1, eventoID);
				st.setInt(2, zonaID);
				try (ResultSet rs = st.executeQuery()) {
					rs.next();
					if (!rs.getTimestamp("dia").toLocalDateTime().isAfter(LocalDateTime.now())) {
						throw new BusinessException("Este evento já decorreu.");
					}
					precoUnitario = preco(rs.getBigDecimal("precoBase"), rs.getBigDecimal("taxa"));
					lugaresTotal = rs.getInt("lugaresTotalZona");
					portao = rs.getInt("portao");
				}
			}

			int vendidos;
			try (PreparedStatement st = conn.prepareStatement(
					"SELECT COUNT(*) FROM bilhete WHERE eventoZonaID_bilhete = ? AND isDevolvido = FALSE")) {
				st.setInt(1, eventoZonaID);
				try (ResultSet rs = st.executeQuery()) {
					rs.next();
					vendidos = rs.getInt(1);
				}
			}
			int livres = lugaresTotal - vendidos;
			if (quantidade > livres) {
				throw new BusinessException("Só restam " + livres + " lugares nesta zona.");
			}

			List<String> codigos = new ArrayList<>();
			try (PreparedStatement st = conn.prepareStatement(
					"INSERT INTO bilhete (codigo, userID_bilhete, eventoZonaID_bilhete) VALUES (?, ?, ?)")) {
				for (int i = 0; i < quantidade; i++) {
					codigos.add(insertWithUniqueCode(st, user.id(), eventoZonaID));
				}
			}
			return new Purchase(List.copyOf(codigos), precoUnitario, zonaID, portao);
		});
	}

	private static String insertWithUniqueCode(PreparedStatement st, int userID, int eventoZonaID) throws SQLException {
		for (int attempt = 0; attempt < 5; attempt++) {
			String codigo = TicketCodes.generate();
			st.setString(1, codigo);
			st.setInt(2, userID);
			st.setInt(3, eventoZonaID);
			try {
				st.executeUpdate();
				return codigo;
			} catch (SQLIntegrityConstraintViolationException duplicate) {
				// astronomically unlikely code collision: try another code
			}
		}
		throw new SQLException("Could not generate a unique ticket code");
	}

	/**
	 * Refunds a ticket and returns the amount to give back.
	 * Rules: the ticket must exist, belong to the user (admins may refund any ticket),
	 * not be refunded already, and the event must not have happened yet.
	 * Someone else's ticket gets the same "not found" answer as a wrong code, so
	 * the response doesn't reveal which codes exist.
	 */
	public static BigDecimal refund(User user, String codigoInput) throws SQLException {
		if (user == null) {
			throw new BusinessException("Inicie sessão para devolver bilhetes.");
		}
		String codigo = TicketCodes.normalize(codigoInput);
		if (codigo == null) {
			throw new BusinessException("Código inválido: deve ter " + TicketCodes.LENGTH + " caracteres.");
		}

		return Database.inTransaction(conn -> {
			int codigoBilhete;
			try (PreparedStatement st = conn.prepareStatement(
					"SELECT codigoBilhete, userID_bilhete, isDevolvido FROM bilhete WHERE codigo = ? FOR UPDATE")) {
				st.setString(1, codigo);
				try (ResultSet rs = st.executeQuery()) {
					if (!rs.next() || (rs.getInt("userID_bilhete") != user.id() && !user.isAdmin())) {
						throw new BusinessException(NAO_ENCONTRADO);
					}
					if (rs.getBoolean("isDevolvido")) {
						throw new BusinessException("Este bilhete já foi devolvido.");
					}
					codigoBilhete = rs.getInt("codigoBilhete");
				}
			}

			BigDecimal valor;
			try (PreparedStatement st = conn.prepareStatement("""
					SELECT e.dia, e.precoBase, z.taxa FROM bilhete b
					JOIN evento_zona ez ON ez.eventoZonaID = b.eventoZonaID_bilhete
					JOIN evento e ON e.eventoID = ez.eventoID_ev_zon
					JOIN zona z ON z.zonaID = ez.zonaID_ev_zon
					WHERE b.codigoBilhete = ?""")) {
				st.setInt(1, codigoBilhete);
				try (ResultSet rs = st.executeQuery()) {
					rs.next();
					if (!rs.getTimestamp("dia").toLocalDateTime().isAfter(LocalDateTime.now())) {
						throw new BusinessException("Não é possível devolver bilhetes de eventos que já decorreram.");
					}
					valor = preco(rs.getBigDecimal("precoBase"), rs.getBigDecimal("taxa"));
				}
			}

			try (PreparedStatement st = conn.prepareStatement(
					"UPDATE bilhete SET isDevolvido = TRUE WHERE codigoBilhete = ? AND isDevolvido = FALSE")) {
				st.setInt(1, codigoBilhete);
				if (st.executeUpdate() != 1) {
					throw new BusinessException("Este bilhete já foi devolvido.");
				}
			}
			return valor;
		});
	}
}
