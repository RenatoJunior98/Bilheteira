package bilheteira.models;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * An event in the stadium.
 *
 * @param precoBase          price of the cheapest zone; other zones multiply it by their rate
 * @param lugaresDisponiveis seats still available across all open zones
 */
public record Event(int eventoID, String nome, LocalDateTime dia, BigDecimal precoBase, int lugaresDisponiveis) {

	private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

	public String diaFormatado() {
		return dia.format(DISPLAY);
	}

	@Override
	public String toString() {
		return nome;
	}
}
