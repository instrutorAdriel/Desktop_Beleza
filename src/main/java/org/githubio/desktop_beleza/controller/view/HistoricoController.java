package org.githubio.desktop_beleza.controller.view;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.util.StringConverter;
import org.githubio.desktop_beleza.model.Agendamento;
import org.githubio.desktop_beleza.model.Produto;
import org.githubio.desktop_beleza.model.Unidade;
import org.githubio.desktop_beleza.model.enums.SituacaoAgendamento;
import org.githubio.desktop_beleza.service.AgendamentoService;
import org.githubio.desktop_beleza.util.AlertaUtil;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class HistoricoController {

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

    private final AgendamentoService agendamentoService = new AgendamentoService();

    private final Unidade todasUnidades = new Unidade(0, "Todas as Unidades", null, "A");
    private final Produto todosProcedimentos = new Produto(0, null, "Todos os Procedimentos", null);

    @FXML
    public void initialize() {
        carregarCombosFiltro();
        configurarDatePicker();
        configurarTabela();
        atualizarTabela();
    }

    private void carregarCombosFiltro() {
        cbUnidade.setConverter(new StringConverter<>() {
            @Override
            public String toString(Unidade unidade) {
                return unidade == null ? "" : unidade.getNome();
            }

            @Override
            public Unidade fromString(String texto) {
                return null;
            }
        });

        txtProduto.setConverter(new StringConverter<>() {
            @Override
            public String toString(Produto produto) {
                return produto == null ? "" : produto.getNome();
            }

            @Override
            public Produto fromString(String texto) {
                return null;
            }
        });

        List<Unidade> unidades = new ArrayList<>();
        unidades.add(todasUnidades);

        List<Produto> produtos = new ArrayList<>();
        produtos.add(todosProcedimentos);

        try {
            unidades.addAll(agendamentoService.listarUnidades());
            produtos.addAll(agendamentoService.listarProdutos());
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(
                    Alert.AlertType.ERROR,
                    "Erro ao Carregar Filtros",
                    "Não foi possível carregar as unidades e procedimentos: " + e.getMessage()
            );
        }

        cbUnidade.setItems(FXCollections.observableArrayList(unidades));
        cbUnidade.getSelectionModel().select(todasUnidades);

        txtProduto.setItems(FXCollections.observableArrayList(produtos));
        txtProduto.getSelectionModel().select(todosProcedimentos);

        cbUnidade.valueProperty().addListener((obs, anterior, atual) -> atualizarTabela());
        txtProduto.valueProperty().addListener((obs, anterior, atual) -> atualizarTabela());
    }

    private void configurarDatePicker() {
        dpData.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate data) {
                return data == null ? "" : FMT_BR.format(data);
            }

            @Override
            public LocalDate fromString(String texto) {
                if (texto == null || texto.isBlank()) return null;
                try {
                    return LocalDate.parse(texto.trim(), FMT_BR);
                } catch (DateTimeParseException e) {
                    return null;
                }
            }
        });
        dpData.setPromptText("dd/mm/aaaa");
    }

    private void configurarTabela() {
        colData.setCellValueFactory(new PropertyValueFactory<>("dataFormatada"));
        colServico.setCellValueFactory(new PropertyValueFactory<>("produto"));
        colModelo.setCellValueFactory(new PropertyValueFactory<>("modelo"));
        colHorario.setCellValueFactory(new PropertyValueFactory<>("horaFormatada"));
        colSituacao.setCellValueFactory(new PropertyValueFactory<>("situacao"));
    }

    @FXML
    protected void onBuscarClick() {
        atualizarTabela();
    }

    @FXML
    protected void onLimparFiltroClick() {
        dpData.setValue(null);
        dpData.getEditor().clear();
        cbUnidade.getSelectionModel().select(todasUnidades);
        txtProduto.getSelectionModel().select(todosProcedimentos);
        atualizarTabela();
    }

    private void atualizarTabela() {
        try {
            Unidade unidadeSel = cbUnidade.getValue();
            Produto produtoSel = txtProduto.getValue();

            String unidade = (unidadeSel == null || unidadeSel.getId() == 0) ? null : unidadeSel.getNome();
            String servico = (produtoSel == null || produtoSel.getId() == 0) ? null : produtoSel.getNome();

            tabelaAgenda.setItems(FXCollections.observableArrayList(
                    agendamentoService.buscarHistorico(dpData.getValue(), unidade, servico)
            ));
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(
                    Alert.AlertType.ERROR,
                    "Erro ao Buscar Histórico",
                    "Não foi possível carregar o histórico de procedimentos: " + e.getMessage()
            );
        }
    }
}