package org.githubio.desktop_beleza.controller.view;

import javafx.beans.property.ReadOnlyObjectWrapper;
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
import javafx.scene.image.Image;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import org.githubio.desktop_beleza.MainApplication;
import org.githubio.desktop_beleza.controller.forms.TurmaFormController;
import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.Turma;
import org.githubio.desktop_beleza.model.enums.Turno;
import org.githubio.desktop_beleza.service.TurmaService;
import org.githubio.desktop_beleza.util.AlertaUtil;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class GerenciarTurmaController {

    @FXML private TableView<Turma> tabelaUsuarios;
    @FXML private TableColumn<Turma, String> colTurma;
    @FXML private TableColumn<Turma, Turno> colTurno;
    @FXML private TableColumn<Turma, String> colInstrutor;
    @FXML private TableColumn<Turma, String> colStatus;
    @FXML private TableColumn<Turma, Void> colAcoes;

    @FXML private TextField txtBusca;
    @FXML private ComboBox<String> cbFiltroStatus;
    @FXML private ComboBox<Turno> cbFiltroTurno;
    @FXML private Label lblTotalRegistros;

    private final TurmaService turmaService = new TurmaService();
    private final ObservableList<Turma> listaOriginal = FXCollections.observableArrayList();
    private FilteredList<Turma> listaFiltrada;

    @FXML
    public void initialize() {
        configurarTabela();
        configurarFiltros();
        atualizarTabela();
    }

    private void configurarTabela() {
        colTurma.setCellValueFactory(new PropertyValueFactory<>("nome_turma"));
        colTurno.setCellValueFactory(new PropertyValueFactory<>("turno"));
        colInstrutor.setCellValueFactory(new PropertyValueFactory<>("emailInstrutor"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("situacaoFormatada"));

        colAcoes.setCellValueFactory(param -> new ReadOnlyObjectWrapper<>(null));
        configurarColunaAcoes();

        listaFiltrada = new FilteredList<>(listaOriginal, p -> true);
        SortedList<Turma> listaOrdenada = new SortedList<>(listaFiltrada);
        listaOrdenada.comparatorProperty().bind(tabelaUsuarios.comparatorProperty());
        tabelaUsuarios.setItems(listaOrdenada);

        tabelaUsuarios.getSortOrder().add(colTurma);
        colTurma.setSortType(TableColumn.SortType.ASCENDING);
    }

    private void configurarFiltros() {
        cbFiltroStatus.setItems(FXCollections.observableArrayList(
                "Todas",
                "Ativas",
                "Concluídas"
        ));
        cbFiltroStatus.setValue("Todas");

        List<Turno> turnos = new ArrayList<>();
        turnos.add(null); // Representa "Todos os turnos"
        turnos.addAll(Arrays.asList(Turno.values()));
        cbFiltroTurno.setItems(FXCollections.observableArrayList(turnos));
        cbFiltroTurno.setConverter(new StringConverter<>() {
            @Override
            public String toString(Turno turno) {
                return turno == null ? "Todos os turnos" : turno.getNome();
            }

            @Override
            public Turno fromString(String texto) {
                return null;
            }
        });
        cbFiltroTurno.setValue(null);

        txtBusca.textProperty().addListener((obs, antigo, novo) -> aplicarFiltros());
        cbFiltroStatus.valueProperty().addListener((obs, antigo, novo) -> aplicarFiltros());
        cbFiltroTurno.valueProperty().addListener((obs, antigo, novo) -> aplicarFiltros());
    }

    private void aplicarFiltros() {
        String termo = txtBusca.getText();
        String status = cbFiltroStatus.getValue();
        Turno turno = cbFiltroTurno.getValue();

        listaFiltrada.setPredicate(turma ->
                turmaService.correspondeAosFiltros(turma, termo, status, turno)
        );
        atualizarContador();
    }

    private void atualizarContador() {
        if (lblTotalRegistros != null && listaFiltrada != null) {
            int total = listaFiltrada.size();
            lblTotalRegistros.setText(total == 1 ? "1 turma encontrada" : total + " turmas encontradas");
        }
    }

    @FXML
    public void btnPesquisarClick() {
        aplicarFiltros();
    }

    @FXML
    public void limparFiltros() {
        txtBusca.clear();
        cbFiltroStatus.setValue("Todas");
        cbFiltroTurno.setValue(null);
        aplicarFiltros();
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
                    Turma turmaSelecionada = getTableRow().getItem();
                    if (turmaSelecionada != null) {
                        abrirFormularioTurma(turmaSelecionada);
                    }
                });

                btnExcluir.setOnAction(event -> {
                    Turma turmaSelecionada = getTableRow().getItem();
                    if (turmaSelecionada != null) {
                        confirmarExclusao(turmaSelecionada);
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || getTableRow().getItem() == null ? null : container);
            }
        });
    }

    private void confirmarExclusao(Turma turmaSelecionada) {
        boolean confirmado = AlertaUtil.exibirConfirmacaoAlerta(
                "Confirmação de Exclusão",
                "Deseja realmente excluir esta turma?",
                "A turma \"" + turmaSelecionada.getNome_turma() + "\" será removida permanentemente."
        );

        if (confirmado) {
            try {
                turmaService.excluir(turmaSelecionada.getId_turma());
                listaOriginal.remove(turmaSelecionada);
                atualizarContador();
            } catch (DadosInvalidosException e) {
                AlertaUtil.exibirAlerta(Alert.AlertType.WARNING, "Dados Inválidos", e.getMessage());
            } catch (SQLException e) {
                AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro ao Excluir", "Não foi possível excluir a turma: " + e.getMessage());
            }
        }
    }

    private void atualizarTabela() {
        try {
            listaOriginal.setAll(turmaService.listarTodas());
            tabelaUsuarios.sort();
            aplicarFiltros();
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
            FXMLLoader fxmlLoader = new FXMLLoader(MainApplication.class.getResource("forms/TurmaForm.fxml"));
            Scene scene = new Scene(fxmlLoader.load());

            TurmaFormController formController = fxmlLoader.getController();
            if (turmaParaEditar != null) {
                formController.setTurmaEdicao(turmaParaEditar);
            }

            Stage stage = new Stage();
            stage.initOwner(tabelaUsuarios.getScene().getWindow());
            stage.setScene(scene);
            stage.setTitle(turmaParaEditar == null ? "Cadastrar Nova Turma" : "Editar Turma");
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setResizable(false);
            Image appIcon = new Image(MainApplication.class.getResource("images/icon.png").toString());
            stage.getIcons().add(appIcon);

            stage.setOnHiding(event -> atualizarTabela());
            stage.show();
        } catch (IOException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro de Interface", "Não foi possível abrir o formulário de turma.");
        }
    }
}