package org.githubio.desktop_beleza.controller;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.githubio.desktop_beleza.model.enums.Turno;

public class CadastroTurmaController {

    @FXML private TextField txtNomeTurma;
    @FXML private ComboBox<Turno> cbTurno;

    @FXML
    public void initialize() {
        cbTurno.setItems(FXCollections.observableArrayList(
                Turno.MATUTINO,
                Turno.VESPERTINO,
                Turno.NOTURNO
        ));
    }

    @FXML
    private void onSalvarClick() {
        String nome = txtNomeTurma.getText() != null ? txtNomeTurma.getText().trim() : "";
        Turno turno = cbTurno.getValue();

        if (nome.isEmpty() || turno == null) {
            // Exibir alerta de validação
            return;
        }

        // Chamar DAO / Service para salvar a turma e fechar o modal
        fecharJanela();
    }

    @FXML
    private void onCancelarClick() {
        fecharJanela();
    }

    private void fecharJanela() {
        Stage stage = (Stage) txtNomeTurma.getScene().getWindow();
        stage.close();
    }
}