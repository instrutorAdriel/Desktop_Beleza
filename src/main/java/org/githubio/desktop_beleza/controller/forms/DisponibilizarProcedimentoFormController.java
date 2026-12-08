package org.githubio.desktop_beleza.controller.forms;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import org.githubio.desktop_beleza.MainApplication;
import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.*;
import org.githubio.desktop_beleza.model.dto.DisponibilidadeDetalhe;
import org.githubio.desktop_beleza.service.DisponibilidadeService;
import org.githubio.desktop_beleza.util.AlertaUtil;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public class DisponibilizarProcedimentoFormController {

    @FXML private ComboBox<Unidade> cbUnidade;
    @FXML private ComboBox<Produto> cbServico;
    @FXML private ComboBox<Turma> cbTurma;
    @FXML private DatePicker dpData;
    @FXML private Spinner<Integer> spVagas;
    @FXML private Spinner<Integer> spHoraInicio;
    @FXML private Spinner<Integer> spMinutoInicio;
    @FXML private Spinner<Integer> spHoraFim;
    @FXML private Spinner<Integer> spMinutoFim;

    private final DisponibilidadeService disponibilidadeService = new DisponibilidadeService();
    private DisponibilidadeDetalhe disponibilidadeEdicao;

    @FXML
    public void initialize() {
        configurarDatePicker();
        configurarSpinners();
        configurarDependenciaUnidadeServico();
        carregarCombos();
    }

    public void setDisponibilidadeEdicao(DisponibilidadeDetalhe detalhe) {
        if (detalhe == null) return;
        this.disponibilidadeEdicao = detalhe;

        cbUnidade.getItems().stream()
                .filter(u -> u.getId() == detalhe.getIdUnidade())
                .findFirst()
                .ifPresent(u -> {
                    cbUnidade.setValue(u);
                    cbServico.getItems().stream()
                            .filter(p -> p.getId() == detalhe.getIdProduto())
                            .findFirst()
                            .ifPresent(cbServico::setValue);
                });

        cbTurma.getItems().stream()
                .filter(t -> t.getId_turma() == detalhe.getIdTurma())
                .findFirst()
                .ifPresent(cbTurma::setValue);

        dpData.setValue(detalhe.getData());
        spVagas.getValueFactory().setValue(detalhe.getTotalVagas());
        spHoraInicio.getValueFactory().setValue(detalhe.getHoraInicio().getHour());
        spMinutoInicio.getValueFactory().setValue(detalhe.getHoraInicio().getMinute());
        spHoraFim.getValueFactory().setValue(detalhe.getHoraFim().getHour());
        spMinutoFim.getValueFactory().setValue(detalhe.getHoraFim().getMinute());
    }

    public void selecionarUnidade(Unidade unidade) {
        if (unidade == null) return;
        cbUnidade.getItems().stream()
                .filter(u -> u.getId() == unidade.getId())
                .findFirst()
                .ifPresent(cbUnidade::setValue);
    }

    private void configurarDependenciaUnidadeServico() {
        cbServico.setDisable(true);
        cbServico.setPromptText("Selecione primeiro a unidade...");

        cbUnidade.valueProperty().addListener((observable, anterior, unidadeSelecionada) ->
                atualizarServicosDaUnidade(unidadeSelecionada)
        );
    }

    private void atualizarServicosDaUnidade(Unidade unidade) {
        cbServico.getSelectionModel().clearSelection();
        cbServico.getItems().clear();

        if (unidade == null) {
            cbServico.setDisable(true);
            cbServico.setPromptText("Selecione primeiro a unidade...");
            return;
        }

        try {
            List<Produto> servicosVinculados = disponibilidadeService.listarServicosPorUnidade(unidade.getId());
            cbServico.setItems(FXCollections.observableArrayList(servicosVinculados));

            if (servicosVinculados.isEmpty()) {
                cbServico.setDisable(true);
                cbServico.setPromptText("Nenhum procedimento vinculado a esta unidade");
            } else {
                cbServico.setDisable(false);
                cbServico.setPromptText("Selecione o serviço...");
            }
        } catch (SQLException e) {
            cbServico.setDisable(true);
            AlertaUtil.exibirAlerta(
                    Alert.AlertType.ERROR,
                    "Erro ao Carregar Procedimentos",
                    "Não foi possível carregar os procedimentos vinculados à unidade: " + e.getMessage()
            );
        }
    }

    private void carregarCombos() {
        try {
            cbUnidade.setItems(FXCollections.observableArrayList(disponibilidadeService.listarUnidadesAtivas()));
            List<Turma> turmasInstrutor = disponibilidadeService.buscarTurmasDoInstrutor(MainApplication.getInstrutor());
            cbTurma.setItems(FXCollections.observableArrayList(turmasInstrutor));

            if (turmasInstrutor.isEmpty()) {
                cbTurma.setDisable(true);
                cbTurma.setPromptText("Nenhuma turma vinculada ao instrutor");
            } else {
                cbTurma.setDisable(false);
                cbTurma.setPromptText("Selecione a turma ativa...");
            }
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(
                    Alert.AlertType.ERROR,
                    "Erro ao Carregar Dados",
                    "Não foi possível carregar as unidades ou turmas: " + e.getMessage()
            );
        }
    }

    private void configurarDatePicker() {
        dpData.setValue(LocalDate.now());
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
        spVagas.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 50, 1));

        configurarSpinnerTempo(spHoraInicio, 0, 23, 8);
        configurarSpinnerTempo(spMinutoInicio, 0, 59, 0);
        configurarSpinnerTempo(spHoraFim, 0, 23, 9);
        configurarSpinnerTempo(spMinutoFim, 0, 59, 0);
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
            Unidade unidade = cbUnidade.getValue();
            Produto servico = cbServico.getValue();
            Turma turma = cbTurma.getValue();

            LocalTime inicio = LocalTime.of(spHoraInicio.getValue(), spMinutoInicio.getValue());
            LocalTime fim = LocalTime.of(spHoraFim.getValue(), spMinutoFim.getValue());

            Disponibilidade disponibilidade = new Disponibilidade();
            disponibilidade.setProdutoUnidade(new ProdutoUnidade(unidade, servico));
            disponibilidade.setInstrutorTurma(disponibilidadeService.buscarVinculoInstrutorTurma(MainApplication.getInstrutor(), turma));
            disponibilidade.setData_disponibilidade(dpData.getValue());
            disponibilidade.setHora_inicio(inicio);
            disponibilidade.setHora_fim(fim);
            disponibilidade.setTotal_vagas(spVagas.getValue());

            if (disponibilidadeEdicao == null) {
                boolean criada = disponibilidadeService.disponibilizar(disponibilidade, turma);
                String mensagem = criada
                        ? "Procedimento disponibilizado na agenda da unidade com sucesso!"
                        : "Já existia disponibilidade neste horário; as vagas foram somadas com sucesso!";
                AlertaUtil.exibirAlerta(Alert.AlertType.INFORMATION, "Disponibilidade Registrada", mensagem);
            } else {
                disponibilidadeService.atualizar(disponibilidadeEdicao.getIdDisponibilidade(), disponibilidade, turma);
                AlertaUtil.exibirAlerta(Alert.AlertType.INFORMATION, "Disponibilidade Atualizada", "As informações da vaga foram atualizadas com sucesso!");
            }
            fecharJanela();
        } catch (DadosInvalidosException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.WARNING, "Dados Inválidos", e.getMessage());
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro no Banco de Dados", "Erro ao disponibilizar procedimento: " + e.getMessage());
        }
    }

    @FXML
    private void onCancelarClick() {
        fecharJanela();
    }

    private void fecharJanela() {
        Stage stage = (Stage) cbUnidade.getScene().getWindow();
        stage.close();
    }
}