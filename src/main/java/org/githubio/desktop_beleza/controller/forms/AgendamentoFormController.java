package org.githubio.desktop_beleza.controller.forms;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.Agendamento;
import org.githubio.desktop_beleza.model.Modelo;
import org.githubio.desktop_beleza.model.Produto;
import org.githubio.desktop_beleza.service.AgendamentoService;
import org.githubio.desktop_beleza.util.AlertaUtil;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class AgendamentoFormController {

    @FXML private ComboBox<Modelo> cbModelo;
    @FXML private ComboBox<Produto> cbProduto;
    @FXML private DatePicker dpData;
    @FXML private Spinner<Integer> spHora;
    @FXML private Spinner<Integer> spMinuto;

    private final AgendamentoService agendamentoService = new AgendamentoService();
    private Agendamento agendamento;

    @FXML
    public void initialize() {
        configurarDatePicker();
        configurarSpinners();
        carregarCombos();
    }

    public void setAgendamento(Agendamento agendamento) {
        this.agendamento = agendamento;

        if (agendamento.getModelo() != null) {
            cbModelo.getItems().stream()
                    .filter(m -> m.getNome() != null && m.getNome().equalsIgnoreCase(agendamento.getModelo().getNome()))
                    .findFirst()
                    .ifPresentOrElse(cbModelo::setValue, () -> cbModelo.setValue(agendamento.getModelo()));
        }

        if (agendamento.getProduto() != null) {
            cbProduto.getItems().stream()
                    .filter(p -> p.getNome() != null && p.getNome().equalsIgnoreCase(agendamento.getProduto().getNome()))
                    .findFirst()
                    .ifPresentOrElse(cbProduto::setValue, () -> cbProduto.setValue(agendamento.getProduto()));
        }

        LocalDateTime base = agendamento.getData_hora_agendamento() != null
                ? agendamento.getData_hora_agendamento()
                : LocalDateTime.now();

        dpData.setValue(base.toLocalDate());
        spHora.getValueFactory().setValue(base.getHour());
        spMinuto.getValueFactory().setValue(base.getMinute());
    }

    private void carregarCombos() {
        try {
            cbModelo.setItems(FXCollections.observableArrayList(agendamentoService.listarModelos()));
            cbProduto.setItems(FXCollections.observableArrayList(agendamentoService.listarProdutos()));
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(
                    Alert.AlertType.ERROR,
                    "Erro ao Carregar Dados",
                    "Não foi possível carregar modelos ou procedimentos: " + e.getMessage()
            );
        }
    }

    private void configurarDatePicker() {
        dpData.setDayCellFactory(picker -> new DateCell() {
            @Override
            public void updateItem(LocalDate data, boolean vazio) {
                super.updateItem(data, vazio);
                if (!vazio && data != null && data.isBefore(LocalDate.now())) {
                    setDisable(true);
                }
            }
        });
    }

    private void configurarSpinners() {
        configurarSpinnerTempo(spHora, 0, 23, 8);
        configurarSpinnerTempo(spMinuto, 0, 59, 0);
    }

    private void configurarSpinnerTempo(Spinner<Integer> spinner, int min, int max, int inicial) {
        SpinnerValueFactory.IntegerSpinnerValueFactory factory =
                new SpinnerValueFactory.IntegerSpinnerValueFactory(min, max, inicial);
        factory.setWrapAround(true);
        factory.setConverter(new StringConverter<>() {
            @Override
            public String toString(Integer valor) {
                return valor == null ? "00" : String.format("%02d", valor);
            }

            @Override
            public Integer fromString(String texto) {
                try {
                    int val = Integer.parseInt(texto.trim());
                    return Math.max(min, Math.min(max, val));
                } catch (NumberFormatException e) {
                    return inicial;
                }
            }
        });
        spinner.setValueFactory(factory);
    }

    @FXML
    private void onSalvarClick() {
        try {
            if (dpData.getValue() == null) {
                throw new DadosInvalidosException("Selecione uma data válida.");
            }

            LocalTime horarioSelecionado = LocalTime.of(spHora.getValue(), spMinuto.getValue());
            agendamento.setModelo(cbModelo.getValue());
            agendamento.setProduto(cbProduto.getValue());
            agendamento.setData_hora_agendamento(LocalDateTime.of(dpData.getValue(), horarioSelecionado));

            agendamentoService.editarAgendamento(agendamento);
            AlertaUtil.exibirAlerta(Alert.AlertType.INFORMATION, "Atualização Concluída", "Agendamento atualizado com sucesso!");
            fecharJanela();
        } catch (DadosInvalidosException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.WARNING, "Dados Inválidos", e.getMessage());
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro no Banco de Dados", "Erro ao atualizar agendamento: " + e.getMessage());
        }
    }

    @FXML
    private void onCancelarClick() {
        fecharJanela();
    }

    private void fecharJanela() {
        Stage stage = (Stage) cbModelo.getScene().getWindow();
        stage.close();
    }
}