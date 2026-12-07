package bilheteira.controllers;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import application.Dialogs;
import application.Main;
import bilheteira.dao.EventDAO;
import bilheteira.dao.TicketDAO;
import bilheteira.models.Event;
import bilheteira.models.Purchase;
import bilheteira.security.Session;
import bilheteira.service.BusinessException;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.text.Text;

/** Stadium map with free seats per zone; choose a zone and how many tickets to buy. */
public class BuyTicketController {

	@FXML
	private ComboBox<Integer> escolherZona;
	@FXML
	private ComboBox<Integer> nBilhetes;
	@FXML
	private Text z1, z2, z3, z4, z5, z6, z7, z8, z9, z10, z11, z12, z13, z14, z15, z16, z17, z18, z19, z20, z21,
			z22, z23, z24;

	private final Event event;
	private Map<Integer, Integer> lugaresPorZona = Map.of();

	public BuyTicketController(Event event) {
		this.event = event;
	}

	@FXML
	public void initialize() {
		refreshSeats();
	}

	private void refreshSeats() {
		try {
			lugaresPorZona = EventDAO.seatsByZone(event.eventoID());
		} catch (SQLException e) {
			Dialogs.unexpected(e);
			return;
		}
		List<Text> labels = List.of(z1, z2, z3, z4, z5, z6, z7, z8, z9, z10, z11, z12, z13, z14, z15, z16, z17, z18,
				z19, z20, z21, z22, z23, z24);
		for (int i = 0; i < labels.size(); i++) {
			int lugares = lugaresPorZona.getOrDefault(i + 1, EventDAO.ZONA_FECHADA);
			labels.get(i).setText(lugares == EventDAO.ZONA_FECHADA ? "X" : String.valueOf(lugares));
		}
		escolherZona.setItems(FXCollections.observableArrayList(
				lugaresPorZona.entrySet().stream().filter(e -> e.getValue() > 0).map(Map.Entry::getKey).toList()));
		nBilhetes.getItems().clear();
	}

	/** Fills the quantity box with 1..min(free seats, 15) for the chosen zone. */
	@FXML
	private void confirmarZona() {
		Integer zona = escolherZona.getValue();
		if (zona == null) {
			Dialogs.error("Escolha uma zona.");
			return;
		}
		int max = Math.min(lugaresPorZona.getOrDefault(zona, 0), TicketDAO.MAX_BILHETES_POR_COMPRA);
		nBilhetes.setItems(FXCollections.observableArrayList(
				java.util.stream.IntStream.rangeClosed(1, max).boxed().toList()));
	}

	@FXML
	private void comprar() {
		Integer zona = escolherZona.getValue();
		Integer quantidade = nBilhetes.getValue();
		if (zona == null || quantidade == null) {
			Dialogs.error("Escolha a zona, clique em \"Confirmar zona\" e escolha o número de bilhetes.");
			return;
		}
		try {
			Purchase purchase = TicketDAO.buy(Session.currentUser().orElse(null), event.eventoID(), zona, quantidade);
			Main.openWindow("view/ViewTicket.fxml", new ViewTicketController(purchase, event));
			Main.openWindow("view/PrecoTotal.fxml", new PrecoFinalController(purchase.precoTotal()));
			refreshSeats();
		} catch (BusinessException e) {
			Dialogs.error(e.getMessage());
			refreshSeats();
		} catch (SQLException | IOException e) {
			Dialogs.unexpected(e);
		}
	}
}
