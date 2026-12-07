package org.githubio.desktop_beleza.controller.view;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.githubio.desktop_beleza.MainApplication;
import org.githubio.desktop_beleza.controller.forms.CadastroTurmaController;
import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.Turma;
import org.githubio.desktop_beleza.model.enums.Turno;
import org.githubio.desktop_beleza.service.TurmaService;
import org.githubio.desktop_beleza.util.AlertaUtil;

import java.io.IOException;
import java.sql.SQLException;

public class GerenciarTurmaController {

    @FXML private TableView<Turma> tabelaUsuarios;
    @FXML private TableColumn<Turma, String> colTurma;
    @FXML private TableColumn<Turma, Turno> colTurno;
    @FXML private TableColumn<Turma, String> colInstrutor;
    @FXML private TableColumn<Turma, String> colStatus;
    @FXML private TableColumn<Turma, Void> colAcoes;
    @FXML private TextField txtBusca;

    private final TurmaService turmaService = new TurmaService();
    private final ObservableList<Turma> listaOriginal = FXCollections.observableArrayList();
    private FilteredList<Turma> listaFiltrada;

    @FXML
    public void initialize() {
        colTurma.setCellValueFactory(new PropertyValueFactory<>("nome_turma"));
        colTurno.setCellValueFactory(new PropertyValueFactory<>("turno"));
        colInstrutor.setCellValueFactory(new PropertyValueFactory<>("emailInstrutor"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("situacaoFormatada"));

        configurarColunaAcoes();

        listaFiltrada = new FilteredList<>(listaOriginal, p -> true);
        SortedList<Turma> listaOrdenada = new SortedList<>(listaFiltrada);
        listaOrdenada.comparatorProperty().bind(tabelaUsuarios.comparatorProperty());
        tabelaUsuarios.setItems(listaOrdenada);

        tabelaUsuarios.getSortOrder().add(colTurma);
        colTurma.setSortType(TableColumn.SortType.ASCENDING);

        atualizarTabela();
    }

    @FXML
    public void btnPesquisarClick() {
        String filtro = txtBusca.getText() != null ? txtBusca.getText().toLowerCase().trim() : "";

        listaFiltrada.setPredicate(turma -> {
            if (filtro.isEmpty()) {
                return true;
            }
            return turma.getNome_turma().toLowerCase().contains(filtro)
                    || turma.getTurno().getNome().toLowerCase().contains(filtro)
                    || turma.getEmailInstrutor().toLowerCase().contains(filtro)
                    || turma.getSituacaoFormatada().toLowerCase().contains(filtro);
        });
    }

    @FXML
    public void onBuscarTurma() {
        try {
            listaOriginal.setAll(turmaService.buscarPorNome(txtBusca.getText()));
            tabelaUsuarios.sort();
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro no Banco de Dados", "Não foi possível buscar as turmas: " + e.getMessage());
        }
    }

    private void configurarColunaAcoes() {
        colAcoes.setCellFactory(param -> new TableCell<>() {
            private final Button btnEditar = new Button();
            private final Button btnExcluir = new Button();
            private final HBox container = new HBox(10, btnEditar, btnExcluir);

            {
                btnEditar.getStyleClass().add("editar");
                btnExcluir.getStyleClass().add("excluir");
                container.setAlignment(Pos.CENTER);

                btnEditar.setOnAction(event -> {
                    Turma turmaSelecionada = getTableView().getItems().get(getIndex());
                    abrirFormularioTurma(turmaSelecionada);
                });

                btnExcluir.setOnAction(event -> {
                    Turma turmaSelecionada = getTableView().getItems().get(getIndex());
                    boolean confirmado = AlertaUtil.exibirConfirmacaoAlerta(
                            "Confirmação de Exclusão",
                            "Deseja realmente excluir esta turma?",
                            "A turma \"" + turmaSelecionada.getNome_turma() + "\" será removida permanentemente."
                    );

                    if (confirmado) {
                        try {
                            turmaService.excluir(turmaSelecionada.getId_turma());
                            listaOriginal.remove(turmaSelecionada);
                        } catch (DadosInvalidosException e) {
                            AlertaUtil.exibirAlerta(Alert.AlertType.WARNING, "Dados Inválidos", e.getMessage());
                        } catch (SQLException e) {
                            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro ao Excluir", "Não foi possível excluir a turma: " + e.getMessage());
                        }
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : container);
            }
        });
    }

    private void atualizarTabela() {
        try {
            listaOriginal.setAll(turmaService.listarTodas());
            tabelaUsuarios.sort();
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro ao Carregar Dados", "Erro ao listar turmas: " + e.getMessage());
        }
    }

    @FXML
    void abrirTelaCadastroPopUp() {
        abrirFormularioTurma(null);
    }

    private void abrirFormularioTurma(Turma turmaParaEditar) {
        try {
            FXMLLoader fxmlLoader = new FXMLLoader(MainApplication.class.getResource("forms/RegistrarTurmaForm.fxml"));
            Scene scene = new Scene(fxmlLoader.load());

            CadastroTurmaController formController = fxmlLoader.getController();
            if (turmaParaEditar != null) {
                formController.setTurmaEdicao(turmaParaEditar);
            }

            Stage stage = new Stage();
            stage.setScene(scene);
            stage.setTitle(turmaParaEditar == null ? "Cadastrar Nova Turma" : "Editar Turma");
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setResizable(false);

            stage.setOnHiding(event -> atualizarTabela());
            stage.show();
        } catch (IOException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro de Interface", "Não foi possível abrir o formulário de turma.");
        }
    }
}