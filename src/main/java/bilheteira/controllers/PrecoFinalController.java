package bilheteira.controllers;

import java.math.BigDecimal;

import javafx.fxml.FXML;
import javafx.scene.text.Text;

/** Shows the total price of a purchase. */
public class PrecoFinalController {

	@FXML
	private Text precoTotalText;

	private final BigDecimal total;

	public PrecoFinalController(BigDecimal total) {
		this.total = total;
	}

	@FXML
	public void initialize() {
		precoTotalText.setText(total.toPlainString() + " €");
	}
}
