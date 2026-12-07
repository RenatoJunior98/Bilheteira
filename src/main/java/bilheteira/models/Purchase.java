package bilheteira.models;

import java.math.BigDecimal;
import java.util.List;

/** Result of a successful ticket purchase. */
public record Purchase(List<String> codigos, BigDecimal precoUnitario, int zonaID, int portao) {

	public BigDecimal precoTotal() {
		return precoUnitario.multiply(BigDecimal.valueOf(codigos.size()));
	}
}
