package bilheteira.controllers;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

import application.Dialogs;
import application.Main;
import javafx.fxml.FXML;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextField;

/**
 * Step 1 of event creation: name, date, time and base price.
 * Nothing is saved until step 2 (zone selection), so an abandoned form leaves no half-created event.
 */
public class CreateEventController {

	@FXML
	private TextField nome;
	@FXML
	private TextField precoBase;
	@FXML
	private TextField hora;
	@FXML
	private DatePicker data;

	@FXML
	public void inserir() {
		LocalDate dia = data.getValue();
		if (nome.getText().isBlank() || dia == null) {
			Dialogs.error("Preencha o nome e a data do evento.");
			return;
		}
		LocalTime time;
		try {
			time = LocalTime.parse(hora.getText().trim(), DateTimeFormatter.ofPattern("H:mm"));
		} catch (DateTimeParseException e) {
			Dialogs.error("Hora inválida. Use o formato HH:mm, por exemplo 20:45.");
			return;
		}
		BigDecimal preco;
		try {
			preco = new BigDecimal(precoBase.getText().trim().replace(',', '.'));
		} catch (NumberFormatException e) {
			Dialogs.error("Preço base inválido.");
			return;
		}
		LocalDateTime dataHora = LocalDateTime.of(dia, time);
		if (!dataHora.isAfter(LocalDateTime.now())) {
			Dialogs.error("A data do evento tem de ser no futuro.");
			return;
		}

		try {
			Main.closeWindowOf(nome);
			Main.openWindow("view/CreateEventZonas.fxml", new SelectZoneController(nome.getText(), dataHora, preco));
		} catch (IOException e) {
			Dialogs.unexpected(e);
		}
	}
}
