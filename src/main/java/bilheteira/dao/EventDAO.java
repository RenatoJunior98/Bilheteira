package bilheteira.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import bilheteira.db.Database;
import bilheteira.models.Event;
import bilheteira.models.User;
import bilheteira.service.BusinessException;

public final class EventDAO {

	/** Value used in {@link #seatsByZone} for zones closed for an event. */
	public static final int ZONA_FECHADA = -1;

	private EventDAO() {
	}

	/**
	 * Upcoming events with their available seats, in one query.
	 * (The old version ran 2 extra queries per event and had to disable ONLY_FULL_GROUP_BY.)
	 */
	public static List<Event> listUpcoming() throws SQLException {
		String sql = """
				SELECT e.eventoID, e.nome, e.dia, e.precoBase,
				       COALESCE(SUM(CASE WHEN ez.isIndisponivel THEN 0 ELSE z.lugaresTotalZona END), 0)
				       - (SELECT COUNT(*) FROM bilhete b
				          JOIN evento_zona ez2 ON ez2.eventoZonaID = b.eventoZonaID_bilhete
				          WHERE ez2.eventoID_ev_zon = e.eventoID AND b.isDevolvido = FALSE) AS disponiveis
				FROM evento e
				LEFT JOIN evento_zona ez ON ez.eventoID_ev_zon = e.eventoID
				LEFT JOIN zona z ON z.zonaID = ez.zonaID_ev_zon
				WHERE e.dia > CURRENT_TIMESTAMP
				GROUP BY e.eventoID, e.nome, e.dia, e.precoBase
				ORDER BY e.dia
				""";
		List<Event> events = new ArrayList<>();
		try (Connection conn = Database.getConnection();
				PreparedStatement st = conn.prepareStatement(sql);
				ResultSet rs = st.executeQuery()) {
			while (rs.next()) {
				events.add(new Event(rs.getInt("eventoID"), rs.getString("nome"),
						rs.getTimestamp("dia").toLocalDateTime(), rs.getBigDecimal("precoBase"), rs.getInt("disponiveis")));
			}
		}
		return events;
	}

	/** Available seats per zone for an event, ordered by zone; closed zones map to {@link #ZONA_FECHADA}. */
	public static Map<Integer, Integer> seatsByZone(int eventoID) throws SQLException {
		String sql = """
				SELECT z.zonaID, ez.isIndisponivel, z.lugaresTotalZona - COUNT(b.codigoBilhete) AS disponiveis
				FROM evento_zona ez
				JOIN zona z ON z.zonaID = ez.zonaID_ev_zon
				LEFT JOIN bilhete b ON b.eventoZonaID_bilhete = ez.eventoZonaID AND b.isDevolvido = FALSE
				WHERE ez.eventoID_ev_zon = ?
				GROUP BY z.zonaID, ez.isIndisponivel, z.lugaresTotalZona
				ORDER BY z.zonaID
				""";
		Map<Integer, Integer> seats = new LinkedHashMap<>();
		try (Connection conn = Database.getConnection(); PreparedStatement st = conn.prepareStatement(sql)) {
			st.setInt(1, eventoID);
			try (ResultSet rs = st.executeQuery()) {
				while (rs.next()) {
					seats.put(rs.getInt("zonaID"), rs.getBoolean("isIndisponivel") ? ZONA_FECHADA : rs.getInt("disponiveis"));
				}
			}
		}
		return seats;
	}

	/**
	 * Creates an event and its zone list in one transaction. Only admins may do this.
	 * Replaces the old two-step flow, which looked up the new event with MAX(eventoID)
	 * and kept a static zone list that duplicated every zone from the second event on.
	 */
	public static int create(User admin, String nome, LocalDateTime dia, BigDecimal precoBase,
			Set<Integer> zonasFechadas) throws SQLException {
		if (admin == null || !admin.isAdmin()) {
			throw new BusinessException("Só administradores podem criar eventos.");
		}
		String nomeLimpo = nome == null ? "" : nome.trim();
		if (nomeLimpo.isEmpty() || nomeLimpo.length() > 60) {
			throw new BusinessException("O nome do evento deve ter entre 1 e 60 caracteres.");
		}
		if (dia == null || !dia.isAfter(LocalDateTime.now())) {
			throw new BusinessException("A data do evento tem de ser no futuro.");
		}
		if (precoBase == null || precoBase.signum() <= 0 || precoBase.compareTo(new BigDecimal("10000")) > 0) {
			throw new BusinessException("O preço base deve estar entre 0 e 10000 €.");
		}

		return Database.inTransaction(conn -> {
			int eventoID;
			try (PreparedStatement st = conn.prepareStatement(
					"INSERT INTO evento (nome, dia, precoBase) VALUES (?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
				st.setString(1, nomeLimpo);
				st.setTimestamp(2, Timestamp.valueOf(dia));
				st.setBigDecimal(3, precoBase);
				st.executeUpdate();
				try (ResultSet keys = st.getGeneratedKeys()) {
					keys.next();
					eventoID = keys.getInt(1);
				}
			}

			List<Integer> zonas = new ArrayList<>();
			try (PreparedStatement st = conn.prepareStatement("SELECT zonaID FROM zona ORDER BY zonaID");
					ResultSet rs = st.executeQuery()) {
				while (rs.next()) {
					zonas.add(rs.getInt(1));
				}
			}
			if (!zonas.containsAll(zonasFechadas)) {
				throw new BusinessException("Zona inválida.");
			}
			if (zonasFechadas.size() == zonas.size()) {
				throw new BusinessException("O evento tem de ter pelo menos uma zona aberta.");
			}

			try (PreparedStatement st = conn.prepareStatement(
					"INSERT INTO evento_zona (eventoID_ev_zon, zonaID_ev_zon, isIndisponivel) VALUES (?, ?, ?)")) {
				for (int zonaID : zonas) {
					st.setInt(1, eventoID);
					st.setInt(2, zonaID);
					st.setBoolean(3, zonasFechadas.contains(zonaID));
					st.addBatch();
				}
				st.executeBatch();
			}
			return eventoID;
		});
	}
}
