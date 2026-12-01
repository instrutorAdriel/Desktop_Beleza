package org.githubio.desktop_beleza.controller;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.util.StringConverter;
import org.githubio.desktop_beleza.model.Agendamento;
import org.githubio.desktop_beleza.model.Produto;
import org.githubio.desktop_beleza.model.Unidade;
import org.githubio.desktop_beleza.model.dao.AgendaDAO;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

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
    @FXML private TableColumn<Agendamento, String> colStatus;

    private final AgendaDAO dao = new AgendaDAO();

    @FXML
    public void initialize() {
        txtProduto.getItems().addAll(dao.listarProdutos());
        txtProduto.getSelectionModel().selectFirst();

        cbUnidade.getItems().addAll(dao.listarUnidades());
        cbUnidade.getSelectionModel().selectFirst();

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

        colData.setCellValueFactory(new PropertyValueFactory<>("dataHoraAgendamentoFormatada"));
        colServico.setCellValueFactory(new PropertyValueFactory<>("servico"));
        colModelo.setCellValueFactory(new PropertyValueFactory<>("modelo"));
        colHorario.setCellValueFactory(new PropertyValueFactory<>("horario"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        tabelaAgenda.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        atualizarTabela();
    }

    @FXML
    protected void onBuscarClick() {
        atualizarTabela();
    }

    @FXML
    protected void onLimparFiltroClick() {
        dpData.setValue(null);
        dpData.getEditor().clear();
        txtProduto.getSelectionModel().selectFirst();
        cbUnidade.getSelectionModel().selectFirst();
        atualizarTabela();
    }

    private void atualizarTabela() {
        String unidade = cbUnidade.getValue() == null ? null : cbUnidade.getValue().getNome();
        String servico = txtProduto.getValue() == null ? null : txtProduto.getValue().getNome();
        tabelaAgenda.setItems(FXCollections.observableArrayList(
                dao.buscarHistorico(dpData.getValue(), unidade, servico)));
    }

    private String paraDataBr(String iso) {
        try {
            return LocalDate.parse(iso).format(FMT_BR);
        } catch (Exception e) {
            return iso;
        }
    }
}
