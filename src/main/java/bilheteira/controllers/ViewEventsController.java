package bilheteira.controllers;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;

import application.Dialogs;
import application.Main;
import bilheteira.dao.EventDAO;
import bilheteira.models.Event;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

/** List of upcoming events; clicking one opens the purchase screen. */
public class ViewEventsController {

	@FXML
	private TableView<Event> eventosTV;
	@FXML
	private TableColumn<Event, Integer> idColumn;
	@FXML
	private TableColumn<Event, String> nomeColumn;
	@FXML
	private TableColumn<Event, String> diaColumn;
	@FXML
	private TableColumn<Event, BigDecimal> precoBaseColumn;
	@FXML
	private TableColumn<Event, Integer> lugaresDisponiveisColumn;

	@FXML
	public void initialize() {
		idColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().eventoID()));
		nomeColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().nome()));
		diaColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().diaFormatado()));
		precoBaseColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().precoBase()));
		lugaresDisponiveisColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().lugaresDisponiveis()));

		try {
			eventosTV.setItems(FXCollections.observableArrayList(EventDAO.listUpcoming()));
		} catch (SQLException e) {
			Dialogs.unexpected(e);
		}

		eventosTV.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
			if (selected == null) {
				return;
			}
			try {
				Main.closeWindowOf(eventosTV);
				Main.openWindow("view/BuyTicketWindow.fxml", new BuyTicketController(selected));
			} catch (IOException e) {
				Dialogs.unexpected(e);
			}
		});
	}
}
