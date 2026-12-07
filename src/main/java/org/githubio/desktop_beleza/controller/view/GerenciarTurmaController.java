package org.githubio.desktop_beleza.controller.view;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.githubio.desktop_beleza.MainApplication;
import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.Instrutor;
import org.githubio.desktop_beleza.model.Turma;
import org.githubio.desktop_beleza.model.enums.Turno;
import org.githubio.desktop_beleza.service.TurmaService;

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
            exibirAlerta(Alert.AlertType.ERROR, "Erro no Banco de Dados", "Não foi possível buscar as turmas: " + e.getMessage());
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
                    abrirJanelaEdicao(turmaSelecionada);
                });

                btnExcluir.setOnAction(event -> {
                    Turma turmaSelecionada = getTableView().getItems().get(getIndex());
                    Alert alerta = new Alert(
                            Alert.AlertType.CONFIRMATION,
                            "Excluir a turma " + turmaSelecionada.getNome_turma() + "?",
                            ButtonType.YES,
                            ButtonType.NO
                    );
                    alerta.setTitle("Confirmação de Exclusão");
                    alerta.showAndWait().ifPresent(response -> {
                        if (response == ButtonType.YES) {
                            try {
                                turmaService.excluir(turmaSelecionada.getId_turma());
                                listaOriginal.remove(turmaSelecionada);
                            } catch (DadosInvalidosException e) {
                                exibirAlerta(Alert.AlertType.WARNING, "Dados Inválidos", e.getMessage());
                            } catch (SQLException e) {
                                exibirAlerta(Alert.AlertType.ERROR, "Erro ao Excluir", "Não foi possível excluir a turma: " + e.getMessage());
                            }
                        }
                    });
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
            exibirAlerta(Alert.AlertType.ERROR, "Erro ao Carregar Dados", "Erro ao listar turmas: " + e.getMessage());
        }
    }

    private void abrirJanelaEdicao(Turma turma) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Editar Turma");

        TextField txtTurma = new TextField(turma.getNome_turma());

        ComboBox<Turno> cbTurno = new ComboBox<>();
        cbTurno.getItems().addAll(Turno.values());
        cbTurno.setValue(turma.getTurno());

        ComboBox<String> cbStatus = new ComboBox<>();
        cbStatus.getItems().addAll("Em Andamento", "Finalizada");
        cbStatus.setValue(turma.getSituacaoFormatada());

        ComboBox<Instrutor> cbInstrutor = new ComboBox<>();
        try {
            cbInstrutor.getItems().addAll(turmaService.listarInstrutores());
            cbInstrutor.getItems().stream()
                    .filter(i -> i.getId_instrutor() == turma.getInstrutor().getId_instrutor())
                    .findFirst()
                    .ifPresent(cbInstrutor::setValue);
        } catch (SQLException e) {
            exibirAlerta(Alert.AlertType.ERROR, "Erro", "Não foi possível carregar os instrutores.");
            return;
        }

        VBox layout = new VBox(10,
                new Label("Turma:"), txtTurma,
                new Label("Turno:"), cbTurno,
                new Label("Instrutor:"), cbInstrutor,
                new Label("Status:"), cbStatus
        );
        layout.setPadding(new Insets(20));
        dialog.getDialogPane().setContent(layout);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                Turma turmaEditada = new Turma(
                        turma.getId_turma(),
                        txtTurma.getText(),
                        cbInstrutor.getValue(),
                        cbTurno.getValue(),
                        "Em Andamento".equals(cbStatus.getValue()) ? 'A' : 'C'
                );

                try {
                    turmaService.atualizar(turmaEditada);
                    atualizarTabela();
                } catch (DadosInvalidosException e) {
                    exibirAlerta(Alert.AlertType.WARNING, "Dados Inválidos", e.getMessage());
                } catch (SQLException e) {
                    exibirAlerta(Alert.AlertType.ERROR, "Erro ao Atualizar", "Erro ao salvar alterações: " + e.getMessage());
                }
            }
        });
    }

    @FXML
    void abrirTelaCadastroPopUp() {
        try {
            FXMLLoader fxmlLoader = new FXMLLoader(MainApplication.class.getResource("forms/RegistrarTurmaForm.fxml"));
            Scene scene = new Scene(fxmlLoader.load());
            Stage stage = new Stage();
            stage.setScene(scene);
            stage.setWidth(460);
            stage.setHeight(360);
            stage.setTitle("Cadastrar Nova Turma");
            stage.initModality(Modality.APPLICATION_MODAL);

            stage.setOnHiding(event -> atualizarTabela());
            stage.show();
        } catch (IOException e) {
            exibirAlerta(Alert.AlertType.ERROR, "Erro de Interface", "Não foi possível abrir o formulário de cadastro.");
        }
    }

    private void exibirAlerta(Alert.AlertType tipo, String titulo, String mensagem) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensagem);
        alert.showAndWait();
    }
}