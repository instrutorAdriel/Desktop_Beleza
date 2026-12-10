package org.githubio.desktop_beleza.controller.forms;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.Produto;
import org.githubio.desktop_beleza.model.Unidade;
import org.githubio.desktop_beleza.service.UnidadeService;
import org.githubio.desktop_beleza.util.AlertaUtil;

import java.sql.SQLException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class VinculoProcedimentoUnidadeFormController {

    @FXML private ComboBox<Unidade> cbUnidade;
    @FXML private ComboBox<Produto> cbProcedimento;
    @FXML private ListView<Produto> listaProcedimentosVinculados;

    private final UnidadeService unidadeService = new UnidadeService();
    private List<Produto> todosProdutos = List.of();

    @FXML
    public void initialize() {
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

        cbProcedimento.setConverter(new StringConverter<>() {
            @Override
            public String toString(Produto produto) {
                return produto == null ? "" : produto.getNome();
            }

            @Override
            public Produto fromString(String texto) {
                return null;
            }
        });

        listaProcedimentosVinculados.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Produto produto, boolean vazio) {
                super.updateItem(produto, vazio);
                setText(vazio || produto == null ? null : produto.getNome());
            }
        });

        cbUnidade.valueProperty().addListener((observable, anterior, atual) -> atualizarProcedimentoDaUnidade());
    }

    public void setUnidades(List<Unidade> unidades) {
        cbUnidade.setItems(FXCollections.observableArrayList(unidades));
    }

    public void setProcedimentos(List<Produto> produtos) {
        todosProdutos = List.copyOf(produtos);
        atualizarProcedimentoDaUnidade();
    }

    public void selecionarUnidade(Unidade unidade) {
        if (unidade == null) return;
        for (Unidade item : cbUnidade.getItems()) {
            if (item.getId() == unidade.getId()) {
                cbUnidade.getSelectionModel().select(item);
                return;
            }
        }
    }

    @FXML
    private void vincular() {
        Unidade unidade = cbUnidade.getValue();
        Produto produto = cbProcedimento.getValue();

        try {
            boolean criado = unidadeService.vincularServico(unidade, produto);
            if (!criado) {
                AlertaUtil.exibirAlerta(
                        Alert.AlertType.INFORMATION,
                        "Vínculo Existente",
                        "O procedimento \"" + produto.getNome() + "\" já está vinculado à unidade \"" + unidade.getNome() + "\"."
                );
                return;
            }

            AlertaUtil.exibirAlerta(Alert.AlertType.INFORMATION, "Sucesso", "Procedimento vinculado à unidade com sucesso!");
            cbProcedimento.getSelectionModel().clearSelection();
            atualizarProcedimentoDaUnidade();
        } catch (DadosInvalidosException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.WARNING, "Dados Inválidos", e.getMessage());
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro no Banco de Dados", "Não foi possível criar o vínculo: " + e.getMessage());
        }
    }

    @FXML
    private void desvincular() {
        Unidade unidade = cbUnidade.getValue();
        Produto produto = listaProcedimentosVinculados.getSelectionModel().getSelectedItem();

        if (unidade == null || produto == null) {
            AlertaUtil.exibirAlerta(Alert.AlertType.WARNING, "Seleção Necessária", "Selecione um procedimento vinculado para remover.");
            return;
        }

        boolean confirmado = AlertaUtil.exibirConfirmacaoAlerta(
                "Confirmar Desvinculação",
                "Deseja desvincular este procedimento?",
                "Remover \"" + produto.getNome() + "\" da unidade \"" + unidade.getNome() + "\"?"
        );

        if (!confirmado) return;

        try {
            unidadeService.desvincularServico(unidade, produto);
            atualizarProcedimentoDaUnidade();
            AlertaUtil.exibirAlerta(Alert.AlertType.INFORMATION, "Sucesso", "Procedimento desvinculado da unidade.");
        } catch (DadosInvalidosException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.WARNING, "Operação Não Permitida", e.getMessage());
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro no Banco de Dados", "Não foi possível desvincular o procedimento: " + e.getMessage());
        }
    }

    private void atualizarProcedimentoDaUnidade() {
        Unidade unidade = cbUnidade.getValue();
        if (unidade == null) {
            listaProcedimentosVinculados.getItems().clear();
            cbProcedimento.getItems().clear();
            return;
        }

        try {
            List<Produto> vinculados = unidadeService.listarServicosVinculados(unidade.getId());
            listaProcedimentosVinculados.setItems(FXCollections.observableArrayList(vinculados));

            Set<Integer> idsVinculados = vinculados.stream()
                    .map(Produto::getId)
                    .collect(Collectors.toSet());
            cbProcedimento.setItems(FXCollections.observableArrayList(
                    todosProdutos.stream()
                            .filter(produto -> !idsVinculados.contains(produto.getId()))
                            .toList()
            ));
        } catch (SQLException e) {
            listaProcedimentosVinculados.getItems().clear();
            cbProcedimento.getItems().clear();
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro", "Não foi possível carregar os procedimentos desta unidade.");
        }
    }

    @FXML
    private void cancelar() {
        ((Stage) cbUnidade.getScene().getWindow()).close();
    }
}