package org.githubio.desktop_beleza.controller.view;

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
import org.githubio.desktop_beleza.controller.forms.AgendamentoFormController;
import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.Agendamento;
import org.githubio.desktop_beleza.model.Produto;
import org.githubio.desktop_beleza.model.Unidade;
import org.githubio.desktop_beleza.model.enums.SituacaoAgendamento;
import org.githubio.desktop_beleza.service.AgendamentoService;
import org.githubio.desktop_beleza.util.AlertaUtil;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

public class AgendaController {

    private static final DateTimeFormatter FMT_BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML private ComboBox<Produto> txtProduto;
    @FXML private DatePicker dpData;
    @FXML private ComboBox<Unidade> cbUnidade;
    @FXML private TableView<Agendamento> tabelaAgenda;
    @FXML private TableColumn<Agendamento, String> colData;
    @FXML private TableColumn<Agendamento, String> colServico;
    @FXML private TableColumn<Agendamento, String> colModelo;
    @FXML private TableColumn<Agendamento, String> colHorario;
    @FXML private TableColumn<Agendamento, SituacaoAgendamento> colSituacao;
    @FXML private TableColumn<Agendamento, Void> colAcao;
    @FXML private Label lblSemanaAtual;
    @FXML private Label lblPraticasDoMes;
    @FXML private Label lblVagasOcupadas;
    @FXML private Label lblTurmasAtivas;

    private final AgendamentoService agendamentoService = new AgendamentoService();

    @FXML
    public void initialize() {
        carregarCombosFiltro();

        dpData.setConverter(criarConversorData());
        dpData.setPromptText("dd/mm/aaaa");

        colData.setCellValueFactory(new PropertyValueFactory<>("dataFormatada"));
        colServico.setCellValueFactory(new PropertyValueFactory<>("produto"));
        colModelo.setCellValueFactory(new PropertyValueFactory<>("modelo"));
        colHorario.setCellValueFactory(new PropertyValueFactory<>("horaFormatada"));
        colSituacao.setCellValueFactory(new PropertyValueFactory<>("situacao"));

        configurarStatus();
        configurarAcoes();
        atualizarTabela();
    }

    private void carregarCombosFiltro() {
        try {
            txtProduto.setItems(FXCollections.observableArrayList(agendamentoService.listarProdutos()));
            cbUnidade.setItems(FXCollections.observableArrayList(agendamentoService.listarUnidades()));
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(
                    Alert.AlertType.ERROR,
                    "Erro ao Carregar Filtros",
                    "Não foi possível carregar as unidades e procedimentos: " + e.getMessage()
            );
        }
    }

    private StringConverter<LocalDate> criarConversorData() {
        return new StringConverter<>() {
            @Override
            public String toString(LocalDate d) {
                return d == null ? "" : FMT_BR.format(d);
            }

            @Override
            public LocalDate fromString(String s) {
                if (s == null || s.isBlank()) return null;
                try {
                    return LocalDate.parse(s.trim(), FMT_BR);
                } catch (DateTimeParseException e) {
                    return null;
                }
            }
        };
    }

    @FXML
    protected void onBuscarClick() {
        atualizarTabela();
    }

    public void atualizarTabela() {
        LocalDate data = dpData.getValue();
        String unidade = cbUnidade.getValue() == null ? null : cbUnidade.getValue().getNome();
        String servico = txtProduto.getValue() == null ? null : txtProduto.getValue().getNome();

        try {
            List<Agendamento> lista = agendamentoService.buscarAgendamentos(data, unidade, servico);
            tabelaAgenda.setItems(FXCollections.observableArrayList(lista));

            if (lblSemanaAtual != null) {
                lblSemanaAtual.setText(data == null
                        ? "Todos os agendamentos"
                        : "Agendamentos de " + data.format(FMT_BR));
            }
            atualizarVisaoGeral();
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(
                    Alert.AlertType.ERROR,
                    "Erro no Banco de Dados",
                    "Não foi possível carregar os agendamentos: " + e.getMessage()
            );
        }
    }

    @FXML
    protected void onLimparFiltroClick() {
        dpData.setValue(null);
        dpData.getEditor().clear();
        txtProduto.getSelectionModel().clearSelection();
        cbUnidade.getSelectionModel().clearSelection();
        atualizarTabela();
    }

    private void configurarStatus() {
        colSituacao.setCellFactory(coluna -> new TableCell<>() {
            private final MenuButton menu = new MenuButton("Situacao");

            {
                for (SituacaoAgendamento status : SituacaoAgendamento.values()) {
                    MenuItem item = new MenuItem(status.getSituacao());
                    item.setOnAction(e -> {
                        Agendamento agendamento = getTableRow().getItem();
                        if (agendamento == null) return;

                        try {
                            agendamentoService.atualizarStatus(agendamento.getId(), status);
                            agendamento.setSituacao(status);
                            menu.setText(status.getSituacao());
                            atualizarVisaoGeral();
                        } catch (DadosInvalidosException ex) {
                            AlertaUtil.exibirAlerta(Alert.AlertType.WARNING, "Status Inválido", ex.getMessage());
                        } catch (SQLException ex) {
                            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro no Banco de Dados", "Erro ao atualizar status: " + ex.getMessage());
                        }
                    });
                    menu.getItems().add(item);
                }
            }

            @Override
            protected void updateItem(SituacaoAgendamento situacao, boolean empty) {
                super.updateItem(situacao, empty);
                if (empty || situacao == null || getTableRow().getItem() == null) {
                    setGraphic(null);
                } else {
                    menu.setText(situacao.getSituacao());
                    setGraphic(menu);
                }
            }
        });
    }

    private void configurarAcoes() {
        colAcao.setCellFactory(coluna -> new TableCell<>() {
            private final Button btnEditar = new Button();
            private final Button btnExcluir = new Button();
            private final HBox caixa = new HBox(10, btnEditar, btnExcluir);

            {
                btnEditar.getStyleClass().add("editar");
                btnExcluir.getStyleClass().add("excluir");
                caixa.setAlignment(Pos.CENTER);

                btnEditar.setOnAction(e -> {
                    Agendamento agendamento = getTableRow().getItem();
                    if (agendamento != null) {
                        abrirFormularioEdicao(agendamento);
                    }
                });

                btnExcluir.setOnAction(e -> {
                    Agendamento agendamento = getTableRow().getItem();
                    if (agendamento != null) {
                        confirmarExclusao(agendamento);
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || getTableRow().getItem() == null ? null : caixa);
            }
        });
    }

    private void abrirFormularioEdicao(Agendamento agendamento) {
        try {
            URL formUrl = MainApplication.class.getResource("forms/AgendamentoForm.fxml");
            if (formUrl == null) {
                throw new IOException("Arquivo AgendamentoForm.fxml não encontrado.");
            }

            FXMLLoader loader = new FXMLLoader(formUrl);
            Parent root = loader.load();

            AgendamentoFormController controller = loader.getController();
            controller.setAgendamento(agendamento);

            Stage stage = new Stage();
            stage.initOwner(tabelaAgenda.getScene().getWindow());
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle("Editar Agendamento");
            stage.setResizable(false);
            stage.setScene(new Scene(root));
            Image appIcon = new Image(MainApplication.class.getResource("images/icon.png").toString());
            stage.getIcons().add(appIcon);

            stage.setOnHiding(e -> atualizarTabela());
            stage.show();
        } catch (IOException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro de Interface", "Não foi possível abrir o formulário de edição.");
        }
    }

    private void confirmarExclusao(Agendamento agendamento) {
        boolean confirmado = AlertaUtil.exibirConfirmacaoAlerta(
                "Confirmar Exclusão",
                "Deseja excluir este agendamento?",
                "Remover o agendamento de \"" + agendamento.getModelo() + "\"?"
        );

        if (!confirmado) return;

        try {
            agendamentoService.excluirAgendamento(agendamento.getId());
            atualizarTabela();
        } catch (DadosInvalidosException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.WARNING, "Operação Inválida", e.getMessage());
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro no Banco de Dados", "Não foi possível excluir o agendamento: " + e.getMessage());
        }
    }

    private void atualizarVisaoGeral() {
        String emailUsuario = MainApplication.getInstrutor().getUsuario().getEmail();
        try {
            lblPraticasDoMes.setText(String.valueOf(agendamentoService.contarPraticasDoMes(emailUsuario)));
            lblVagasOcupadas.setText(agendamentoService.calcularPercentualVagasOcupadas(emailUsuario) + "%");
            lblTurmasAtivas.setText(String.valueOf(agendamentoService.contarTurmasAtivas(emailUsuario)));
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro nos Indicadores", "Não foi possível atualizar os indicadores: " + e.getMessage());
        }
    }
}