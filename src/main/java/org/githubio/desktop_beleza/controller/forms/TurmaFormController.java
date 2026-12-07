package org.githubio.desktop_beleza.controller.forms;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.githubio.desktop_beleza.MainApplication;
import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.Instrutor;
import org.githubio.desktop_beleza.model.Turma;
import org.githubio.desktop_beleza.model.enums.Turno;
import org.githubio.desktop_beleza.service.TurmaService;
import org.githubio.desktop_beleza.util.AlertaUtil;

import java.sql.SQLException;

public class TurmaFormController {

    @FXML private TextField txtNomeTurma;
    @FXML private ComboBox<Turno> cbTurno;

    private final TurmaService turmaService = new TurmaService();
    private Turma turmaEdicao;

    // Campos extras exibidos dinamicamente no modo de edição
    private ComboBox<Instrutor> cbInstrutor;
    private ComboBox<String> cbStatus;

    @FXML
    public void initialize() {
        cbTurno.setItems(FXCollections.observableArrayList(Turno.values()));
    }

    public void setTurmaEdicao(Turma turma) {
        this.turmaEdicao = turma;

        txtNomeTurma.setText(turma.getNome_turma());
        cbTurno.setValue(turma.getTurno());

        configurarCamposEdicao(turma);
    }

    private void configurarCamposEdicao(Turma turma) {
        if (!(txtNomeTurma.getParent() instanceof VBox campoContainer)
                || !(campoContainer.getParent() instanceof VBox rootContainer)) {
            return;
        }

        // Atualiza título, subtítulo e botão de salvar do formulário
        for (Node node : rootContainer.getChildren()) {
            if (node instanceof VBox headerBox && !headerBox.getChildren().isEmpty()
                    && headerBox.getChildren().get(0) instanceof Label lblTitulo
                    && lblTitulo.getStyleClass().contains("title-2")) {
                lblTitulo.setText("Editar Turma");
                if (headerBox.getChildren().size() > 1 && headerBox.getChildren().get(1) instanceof Label lblSub) {
                    lblSub.setText("Altere os dados da turma selecionada.");
                }
            }
            if (node instanceof javafx.scene.layout.HBox buttonBar) {
                for (Node btnNode : buttonBar.getChildren()) {
                    if (btnNode instanceof Button btn && btn.isDefaultButton()) {
                        btn.setText("Salvar Alterações");
                    }
                }
            }
        }

        // Campo Instrutor
        cbInstrutor = new ComboBox<>();
        cbInstrutor.setMaxWidth(Double.MAX_VALUE);
        try {
            cbInstrutor.getItems().addAll(turmaService.listarInstrutores());
            if (turma.getInstrutor() != null) {
                cbInstrutor.getItems().stream()
                        .filter(i -> i.getId_instrutor() == turma.getInstrutor().getId_instrutor())
                        .findFirst()
                        .ifPresent(cbInstrutor::setValue);
            }
            cbInstrutor.setValue(turmaEdicao.getInstrutor());
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro", "Não foi possível carregar a lista de instrutores.");
        }
        VBox boxInstrutor = new VBox(6.0, new Label("Instrutor"), cbInstrutor);

        // Campo Status
        cbStatus = new ComboBox<>();
        cbStatus.setMaxWidth(Double.MAX_VALUE);
        cbStatus.getItems().addAll("Ativo", "Finalizada");
        cbStatus.setValue(turma.getSituacaoFormatada());
        VBox boxStatus = new VBox(6.0, new Label("Status"), cbStatus);

        // Insere os campos logo antes da barra de botões (último filho do VBox raiz)
        int indiceBotoes = rootContainer.getChildren().size() - 1;
        rootContainer.getChildren().add(indiceBotoes, boxInstrutor);
        rootContainer.getChildren().add(indiceBotoes + 1, boxStatus);
    }

    @FXML
    private void onSalvarClick() {
        try {
            if (turmaEdicao == null) {
                Turma novaTurma = new Turma();
                novaTurma.setNome_turma(txtNomeTurma.getText());
                novaTurma.setTurno(cbTurno.getValue());
                novaTurma.setInstrutor(MainApplication.getInstrutor());
                novaTurma.setSituacao('A');

                turmaService.cadastrar(novaTurma);
            } else {
                turmaEdicao.setNome_turma(txtNomeTurma.getText());
                turmaEdicao.setTurno(cbTurno.getValue());
                if (cbInstrutor != null) {
                    turmaEdicao.setInstrutor(cbInstrutor.getValue());
                }
                if (cbStatus != null) {
                    turmaEdicao.setSituacao("Ativo".equals(cbStatus.getValue()) ? 'A' : 'C');
                }

                turmaService.atualizar(turmaEdicao);
            }

            fecharJanela();
        } catch (DadosInvalidosException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.WARNING, "Dados Inválidos", e.getMessage());
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro no Banco de Dados", "Não foi possível salvar a turma: " + e.getMessage());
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
}