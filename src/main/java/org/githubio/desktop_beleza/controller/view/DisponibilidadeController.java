package org.githubio.desktop_beleza.controller.view;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import org.githubio.desktop_beleza.MainApplication;
import org.githubio.desktop_beleza.controller.forms.DisponibilizarProcedimentoFormController;
import org.githubio.desktop_beleza.controller.forms.ModeloFormController;
import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.Agendamento;
import org.githubio.desktop_beleza.model.dto.DisponibilidadeDetalhe;
import org.githubio.desktop_beleza.model.Unidade;
import org.githubio.desktop_beleza.model.enums.SituacaoAgendamento;
import org.githubio.desktop_beleza.service.DisponibilidadeService;
import org.githubio.desktop_beleza.service.UnidadeService;
import org.githubio.desktop_beleza.util.AlertaUtil;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class DisponibilidadeController {

    private static final DateTimeFormatter FMT_BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML private DatePicker dpData;
    @FXML private ComboBox<Unidade> cbUnidade;

    @FXML private TableView<DisponibilidadeDetalhe> tabelaDisponibilidades;
    @FXML private TableColumn<DisponibilidadeDetalhe, String> colData;
    @FXML private TableColumn<DisponibilidadeDetalhe, String> colHorario;
    @FXML private TableColumn<DisponibilidadeDetalhe, String> colProcedimento;
    @FXML private TableColumn<DisponibilidadeDetalhe, String> colUnidade;
    @FXML private TableColumn<DisponibilidadeDetalhe, String> colVagas;
    @FXML private TableColumn<DisponibilidadeDetalhe, Void> colAcoes;

    @FXML private Label lblDetalheProcedimento;
    @FXML private Label lblDetalheTurma;
    @FXML private Label lblDetalheVagas;

    @FXML private TableView<Agendamento> tabelaInscritos;
    @FXML private TableColumn<Agendamento, String> colModeloNome;
    @FXML private TableColumn<Agendamento, String> colModeloTelefone;
    @FXML private TableColumn<Agendamento, SituacaoAgendamento> colModeloSituacao;

    private final DisponibilidadeService disponibilidadeService = new DisponibilidadeService();
    private final UnidadeService unidadeService = new UnidadeService();
    private final Unidade todasUnidades = new Unidade(0, "Todas as Unidades", null, "A");

    @FXML
    public void initialize() {
        configurarFiltros();
        configurarTabelas();
        carregarDisponibilidades();
    }

    private void configurarFiltros() {
        dpData.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate d) {
                return d == null ? "" : FMT_BR.format(d);
            }

            @Override
            public LocalDate fromString(String s) {
                return (s == null || s.isBlank()) ? null : LocalDate.parse(s.trim(), FMT_BR);
            }
        });

        cbUnidade.setConverter(new StringConverter<>() {
            @Override
            public String toString(Unidade u) {
                return u == null ? "" : u.getNome();
            }

            @Override
            public Unidade fromString(String s) {
                return null;
            }
        });

        List<Unidade> unidades = new ArrayList<>();
        unidades.add(todasUnidades);
        try {
            unidades.addAll(unidadeService.listarTodasUnidades());
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro ao Carregar Unidades", e.getMessage());
        }
        cbUnidade.setItems(FXCollections.observableArrayList(unidades));
        cbUnidade.getSelectionModel().select(todasUnidades);
    }

    private void configurarTabelas() {
        colData.setCellValueFactory(new PropertyValueFactory<>("dataFormatada"));
        colHorario.setCellValueFactory(new PropertyValueFactory<>("horarioFormatado"));
        colProcedimento.setCellValueFactory(new PropertyValueFactory<>("nomeProcedimento"));
        colUnidade.setCellValueFactory(new PropertyValueFactory<>("nomeUnidade"));
        colVagas.setCellValueFactory(new PropertyValueFactory<>("vagasFormatadas"));

        colAcoes.setCellValueFactory(param -> new ReadOnlyObjectWrapper<>(null));
        colAcoes.setCellFactory(col -> new TableCell<>() {
            private final Button btnEditar = new Button();
            private final Button btnExcluir = new Button();
            private final HBox box = new HBox(10, btnEditar, btnExcluir);

            {
                btnEditar.getStyleClass().add("editar");
                btnExcluir.getStyleClass().add("excluir");
                box.setAlignment(Pos.CENTER);

                btnEditar.setOnAction(e -> {
                    DisponibilidadeDetalhe item = getTableRow().getItem();
                    if (item != null) abrirFormulario(item);
                });

                btnExcluir.setOnAction(e -> {
                    DisponibilidadeDetalhe item = getTableRow().getItem();
                    if (item != null) confirmarExclusao(item);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || getTableRow().getItem() == null ? null : box);
            }
        });

        colModeloNome.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().getModelo() != null ? cell.getValue().getModelo().getNome() : "")
        );
        colModeloTelefone.setCellValueFactory(cell -> {
            String tel = cell.getValue().getModelo() != null ? cell.getValue().getModelo().getTelefone() : null;
            String formatado = tel == null ? "-" : ModeloFormController.formatarTelefone(ModeloFormController.somenteNumeros(tel));
            return new SimpleStringProperty(formatado);
        });
        colModeloSituacao.setCellValueFactory(new PropertyValueFactory<>("situacao"));

        tabelaDisponibilidades.getSelectionModel().selectedItemProperty().addListener((obs, anterior, selecionada) ->
                carregarDetalhes(selecionada)
        );
    }

    private void carregarDisponibilidades() {
        try {
            Unidade unidadeSel = cbUnidade.getValue();
            Integer idUnidade = (unidadeSel == null || unidadeSel.getId() == 0) ? null : unidadeSel.getId();

            List<DisponibilidadeDetalhe> lista = disponibilidadeService.listarPorInstrutor(
                    MainApplication.getInstrutor(),
                    dpData.getValue(),
                    idUnidade
            );
            tabelaDisponibilidades.setItems(FXCollections.observableArrayList(lista));

            if (!lista.isEmpty()) {
                tabelaDisponibilidades.getSelectionModel().selectFirst();
            } else {
                carregarDetalhes(null);
            }
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro no Banco de Dados", "Não foi possível carregar as disponibilidades: " + e.getMessage());
        }
    }

    private void carregarDetalhes(DisponibilidadeDetalhe detalhe) {
        if (detalhe == null) {
            lblDetalheProcedimento.setText("Selecione uma oferta na tabela");
            lblDetalheTurma.setText("Turma: -");
            lblDetalheVagas.setText("Ocupação: -");
            tabelaInscritos.getItems().clear();
            return;
        }

        lblDetalheProcedimento.setText(detalhe.getNomeProcedimento() + " (" + detalhe.getDataFormatada() + ")");
        lblDetalheTurma.setText("Turma: " + detalhe.getNomeTurma() + " • " + detalhe.getNomeUnidade());
        lblDetalheVagas.setText("Ocupação: " + detalhe.getVagasOcupadas() + " de " + detalhe.getCapacidadeTotal() + " vaga(s) (" + detalhe.getVagasRestantes() + " livres)");

        try {
            tabelaInscritos.setItems(FXCollections.observableArrayList(
                    disponibilidadeService.listarModelosInscritos(detalhe.getIdDisponibilidade())
            ));
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro ao Carregar Inscritos", e.getMessage());
        }
    }

    @FXML
    private void filtrar() {
        carregarDisponibilidades();
    }

    @FXML
    private void limparFiltros() {
        dpData.setValue(null);
        dpData.getEditor().clear();
        cbUnidade.getSelectionModel().select(todasUnidades);
        carregarDisponibilidades();
    }

    @FXML
    private void abrirNovaDisponibilidade() {
        abrirFormulario(null);
    }

    private void abrirFormulario(DisponibilidadeDetalhe edicao) {
        try {
            URL formUrl = MainApplication.class.getResource("forms/DisponibilizarProcedimentoForm.fxml");
            if (formUrl == null) {
                throw new IOException("Arquivo DisponibilizarProcedimentoForm.fxml não encontrado.");
            }

            FXMLLoader loader = new FXMLLoader(formUrl);
            Parent root = loader.load();

            DisponibilizarProcedimentoFormController controller = loader.getController();
            if (edicao != null) {
                controller.setDisponibilidadeEdicao(edicao);
            }

            Stage stage = new Stage();
            stage.initOwner(tabelaDisponibilidades.getScene().getWindow());
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle(edicao == null ? "Disponibilizar Procedimento" : "Editar Disponibilidade");
            stage.setResizable(false);
            stage.setScene(new Scene(root));
            Image appIcon = new Image(MainApplication.class.getResource("images/icon.png").toString());
            stage.getIcons().add(appIcon);

            stage.setOnHiding(e -> carregarDisponibilidades());
            stage.show();
        } catch (IOException e) {
            Throwable causa = e.getCause() != null ? e.getCause() : e;
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro de Interface", "Não foi possível abrir o formulário: " + causa.getMessage());
        }
    }

    private void confirmarExclusao(DisponibilidadeDetalhe item) {
        boolean confirmado = AlertaUtil.exibirConfirmacaoAlerta(
                "Confirmar Exclusão",
                "Deseja remover esta disponibilidade?",
                "A oferta de \"" + item.getNomeProcedimento() + "\" no dia " + item.getDataFormatada() + " será excluída."
        );
        if (!confirmado) return;

        try {
            disponibilidadeService.excluir(item.getIdDisponibilidade());
            AlertaUtil.exibirAlerta(Alert.AlertType.INFORMATION, "Exclusão Concluída", "Disponibilidade removida com sucesso!");
            carregarDisponibilidades();
        } catch (DadosInvalidosException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.WARNING, "Exclusão Não Permitida", e.getMessage());
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro no Banco de Dados", "Não foi possível excluir: " + e.getMessage());
        }
    }
}