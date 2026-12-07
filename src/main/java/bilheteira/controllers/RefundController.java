package bilheteira.controllers;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;

import application.Dialogs;
import application.Main;
import bilheteira.dao.TicketDAO;
import bilheteira.security.Session;
import bilheteira.service.BusinessException;
import javafx.fxml.FXML;
import javafx.scene.control.TextField;

/** Refund a ticket by its code (own tickets only, unless the user is an admin). */
public class RefundController {

	@FXML
	private TextField codigoBilhete;

	@FXML
	public void confirmarCodigo() {
		try {
			BigDecimal valor = TicketDAO.refund(Session.currentUser().orElse(null), codigoBilhete.getText());
			codigoBilhete.clear();
			Main.openWindow("view/RefundPrice.fxml", new RefundPriceController(valor));
		} catch (BusinessException e) {
			Dialogs.error(e.getMessage());
		} catch (SQLException | IOException e) {
			Dialogs.unexpected(e);
		}
	}
}
