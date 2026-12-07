package org.githubio.desktop_beleza.controller.forms;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.githubio.desktop_beleza.MainApplication;
import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.Turma;
import org.githubio.desktop_beleza.model.enums.Turno;
import org.githubio.desktop_beleza.service.TurmaService;

import java.sql.SQLException;

public class CadastroTurmaController {

    @FXML private TextField txtNomeTurma;
    @FXML private ComboBox<Turno> cbTurno;

    private final TurmaService turmaService = new TurmaService();

    @FXML
    public void initialize() {
        cbTurno.setItems(FXCollections.observableArrayList(Turno.values()));
    }

    @FXML
    private void onSalvarClick() {
        Turma novaTurma = new Turma();
        novaTurma.setNome_turma(txtNomeTurma.getText());
        novaTurma.setTurno(cbTurno.getValue());
        novaTurma.setInstrutor(MainApplication.getInstrutor());
        novaTurma.setSituacao('A');

        try {
            turmaService.cadastrar(novaTurma);
            fecharJanela();
        } catch (DadosInvalidosException e) {
            exibirAlerta(Alert.AlertType.WARNING, "Dados Inválidos", e.getMessage());
        } catch (SQLException e) {
            exibirAlerta(Alert.AlertType.ERROR, "Erro no Banco de Dados", "Não foi possível cadastrar a turma: " + e.getMessage());
        }
    }

    @FXML
    private void onCancelarClick() {
        fecharJanela();
    }

    private void fecharJanela() {
        Stage stage = (Stage) txtNomeTurma.getScene().getWindow();
        stage.close();
    }

    private void exibirAlerta(Alert.AlertType tipo, String titulo, String mensagem) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensagem);
        alert.showAndWait();
    }
}