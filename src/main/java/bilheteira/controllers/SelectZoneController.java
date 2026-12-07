package bilheteira.controllers;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import application.Dialogs;
import application.Main;
import bilheteira.dao.EventDAO;
import bilheteira.security.Session;
import bilheteira.service.BusinessException;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;

/** Step 2 of event creation: tick the zones that are closed (e.g. behind the stage), then save. */
public class SelectZoneController {

	@FXML
	private CheckBox z1, z2, z3, z4, z5, z6, z7, z8, z9, z10, z11, z12, z13, z14, z15, z16, z17, z18, z19, z20, z21,
			z22, z23, z24;

	private final String nome;
	private final LocalDateTime dataHora;
	private final BigDecimal precoBase;

	public SelectZoneController(String nome, LocalDateTime dataHora, BigDecimal precoBase) {
		this.nome = nome;
		this.dataHora = dataHora;
		this.precoBase = precoBase;
	}

	@FXML
	private void submit() {
		List<CheckBox> checkBoxes = List.of(z1, z2, z3, z4, z5, z6, z7, z8, z9, z10, z11, z12, z13, z14, z15, z16, z17,
				z18, z19, z20, z21, z22, z23, z24);
		Set<Integer> fechadas = new HashSet<>();
		for (int i = 0; i < checkBoxes.size(); i++) {
			if (checkBoxes.get(i).isSelected()) {
				fechadas.add(i + 1);
			}
		}
		try {
			EventDAO.create(Session.currentUser().orElse(null), nome, dataHora, precoBase, fechadas);
			Main.closeWindowOf(z1);
			Main.openWindow("view/Confirmacao.fxml", new Object());
		} catch (BusinessException e) {
			Dialogs.error(e.getMessage());
		} catch (SQLException | IOException e) {
			Dialogs.unexpected(e);
		}
	}
}
