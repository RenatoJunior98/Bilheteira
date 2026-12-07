package bilheteira.controllers;

import bilheteira.models.Event;
import bilheteira.models.Purchase;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.text.Text;

/** The ticket: event, date, zone, gate, unit price and the list of ticket codes. */
public class ViewTicketController {

	@FXML
	private Text nomeEvento;
	@FXML
	private Text dataHora;
	@FXML
	private Text precoFinal;
	@FXML
	private Text zona;
	@FXML
	private Text portao;
	@FXML
	private ComboBox<String> codigoBilhete;

	private final Purchase purchase;
	private final Event event;

	public ViewTicketController(Purchase purchase, Event event) {
		this.purchase = purchase;
		this.event = event;
	}

	@FXML
	public void initialize() {
		nomeEvento.setText(event.nome());
		dataHora.setText(event.diaFormatado());
		precoFinal.setText(purchase.precoUnitario().toPlainString());
		zona.setText(String.valueOf(purchase.zonaID()));
		portao.setText(String.valueOf(purchase.portao()));
		codigoBilhete.setItems(FXCollections.observableArrayList(purchase.codigos()));
		codigoBilhete.getSelectionModel().selectFirst();
	}
}
