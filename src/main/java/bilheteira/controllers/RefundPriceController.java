package bilheteira.controllers;

import java.math.BigDecimal;

import javafx.fxml.FXML;
import javafx.scene.text.Text;

/** Shows the amount refunded. */
public class RefundPriceController {

	@FXML
	private Text precoBilheteText;

	private final BigDecimal valor;

	public RefundPriceController(BigDecimal valor) {
		this.valor = valor;
	}

	@FXML
	public void initialize() {
		precoBilheteText.setText(valor.toPlainString() + " €");
	}
}
