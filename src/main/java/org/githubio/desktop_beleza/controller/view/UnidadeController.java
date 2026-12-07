package org.githubio.desktop_beleza.controller.view;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.githubio.desktop_beleza.MainApplication;
import org.githubio.desktop_beleza.controller.forms.DisponibilizarProcedimentoFormController;
import org.githubio.desktop_beleza.controller.forms.VinculoProcedimentoUnidadeFormController;
import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.Unidade;
import org.githubio.desktop_beleza.service.UnidadeService;
import org.githubio.desktop_beleza.util.AlertaUtil;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.util.ResourceBundle;

public class UnidadeController implements Initializable {

    @FXML private TextField txtNome;
    @FXML private TextField txtEndereco;
    @FXML private ComboBox<String> cbSituacao;
    @FXML private TableView<Unidade> tabelaUnidades;
    @FXML private TableColumn<Unidade, String> colNome;
    @FXML private TableColumn<Unidade, String> colEndereco;
    @FXML private TableColumn<Unidade, String> colSituacao;

    private final UnidadeService unidadeService = new UnidadeService();
    private Unidade unidadeSelecionada;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        cbSituacao.getItems().addAll("Ativa", "Desativada");
        cbSituacao.setValue("Ativa");

        colNome.setCellValueFactory(new PropertyValueFactory<>("nome"));
        colEndereco.setCellValueFactory(new PropertyValueFactory<>("endereco"));
        colSituacao.setCellValueFactory(new PropertyValueFactory<>("status"));

        tabelaUnidades.widthProperty().addListener((observable, larguraAnterior, novaLargura) ->
                ajustarLarguraColunas(novaLargura.doubleValue())
        );
        ajustarLarguraColunas(tabelaUnidades.getWidth());

        carregarTabela();

        tabelaUnidades.setOnMouseClicked(event -> {
            Unidade unidade = tabelaUnidades.getSelectionModel().getSelectedItem();
            if (unidade != null) {
                unidadeSelecionada = unidade;
                txtNome.setText(unidade.getNome());
                txtEndereco.setText(unidade.getEndereco());
                cbSituacao.setValue("A".equals(unidade.getSituacao()) ? "Ativa" : "Desativada");
            }
        });
    }

    private void ajustarLarguraColunas(double larguraTabela) {
        double larguraUtil = larguraTabela - tabelaUnidades.getInsets().getLeft()
                - tabelaUnidades.getInsets().getRight() - 2;
        if (larguraUtil <= 0) {
            return;
        }
        colNome.setPrefWidth(larguraUtil * 0.26);
        colEndereco.setPrefWidth(larguraUtil * 0.55);
        colSituacao.setPrefWidth(larguraUtil * 0.19);
    }

    private void carregarTabela() {
        try {
            tabelaUnidades.setItems(FXCollections.observableArrayList(unidadeService.listarTodasUnidades()));
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro no Banco de Dados", "Não foi possível carregar as unidades: " + e.getMessage());
        }
    }

    @FXML
    private void salvar() {
        String situacao = "Ativa".equals(cbSituacao.getValue()) ? "A" : "D";

        try {
            if (unidadeSelecionada == null) {
                Unidade novaUnidade = new Unidade(txtNome.getText(), txtEndereco.getText(), situacao);
                unidadeService.cadastrar(novaUnidade);
                AlertaUtil.exibirAlerta(Alert.AlertType.INFORMATION, "Cadastro Concluído", "Unidade cadastrada com sucesso!");
            } else {
                unidadeSelecionada.setNome(txtNome.getText());
                unidadeSelecionada.setEndereco(txtEndereco.getText());
                unidadeSelecionada.setSituacao(situacao);
                unidadeService.atualizar(unidadeSelecionada);
                AlertaUtil.exibirAlerta(Alert.AlertType.INFORMATION, "Atualização Concluída", "Unidade atualizada com sucesso!");
            }

            limparCampos();
            carregarTabela();
        } catch (DadosInvalidosException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.WARNING, "Dados Inválidos", e.getMessage());
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro no Banco de Dados", "Erro ao salvar unidade: " + e.getMessage());
        }
    }

    @FXML
    private void novoCadastro() {
        limparCampos();
    }

    private void limparCampos() {
        txtNome.clear();
        txtEndereco.clear();
        cbSituacao.setValue("Ativa");
        unidadeSelecionada = null;
        tabelaUnidades.getSelectionModel().clearSelection();
    }

    @FXML
    private void abrirDisponibilizarProcedimento() {
        try {
            URL formUrl = MainApplication.class.getResource("forms/DisponibilizarProcedimentoForm.fxml");
            if (formUrl == null) {
                throw new IOException("Arquivo DisponibilizarProcedimentoForm.fxml não encontrado.");
            }

            FXMLLoader loader = new FXMLLoader(formUrl);
            Parent root = loader.load();

            DisponibilizarProcedimentoFormController controller = loader.getController();
            controller.selecionarUnidade(tabelaUnidades.getSelectionModel().getSelectedItem());

            Stage stage = new Stage();
            stage.initOwner(tabelaUnidades.getScene().getWindow());
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle("Disponibilizar Serviço na Unidade");
            stage.setResizable(false);
            stage.setScene(new Scene(root));
            Image appIcon = new Image(MainApplication.class.getResource("images/icon.png").toString());
            stage.getIcons().add(appIcon);
            stage.showAndWait();
        } catch (IOException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro de Interface", "Não foi possível abrir o formulário de disponibilidade.");
        }
    }

    @FXML
    private void abrirVinculoProcedimento() {
        try {
            URL telaVinculo = MainApplication.class.getResource("forms/VinculoProcedimentoUnidadeForm.fxml");
            if (telaVinculo == null) {
                throw new IOException("Arquivo da tela de vínculo não encontrado.");
            }

            FXMLLoader loader = new FXMLLoader(telaVinculo);
            Parent root = loader.load();

            VinculoProcedimentoUnidadeFormController controller = loader.getController();
            controller.setUnidades(unidadeService.listarTodasUnidades());
            controller.setProcedimentos(unidadeService.listarTodosProdutos());
            controller.selecionarUnidade(tabelaUnidades.getSelectionModel().getSelectedItem());

            Stage stage = new Stage();
            stage.initOwner(tabelaUnidades.getScene().getWindow());
            stage.initModality(Modality.WINDOW_MODAL);
            Image appIcon = new Image(MainApplication.class.getResource("images/icon.png").toString());
            stage.getIcons().add(appIcon);
            stage.setTitle("Gerenciar procedimentos da unidade");
            stage.setResizable(false);
            stage.setScene(new Scene(root));
            stage.showAndWait();
        } catch (IOException | SQLException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro", "Não foi possível abrir a tela de vínculo: " + e.getMessage());
        }
    }

    @FXML
    private void excluir() {
        if (unidadeSelecionada == null) {
            AlertaUtil.exibirAlerta(
                    Alert.AlertType.WARNING,
                    "Nenhuma Unidade Selecionada",
                    "Selecione uma unidade na tabela antes de excluir."
            );
            return;
        }

        boolean confirmado = AlertaUtil.exibirConfirmacaoAlerta(
                "Confirmação de Exclusão",
                "Deseja realmente excluir esta unidade?",
                "A unidade \"" + unidadeSelecionada.getNome() + "\" será removida permanentemente."
        );

        if (!confirmado) {
            return;
        }

        try {
            unidadeService.excluir(unidadeSelecionada);
            AlertaUtil.exibirAlerta(
                    Alert.AlertType.INFORMATION,
                    "Exclusão Concluída",
                    "Unidade excluída com sucesso!"
            );
            limparCampos();
            carregarTabela();
        } catch (DadosInvalidosException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.WARNING, "Exclusão Não Permitida", e.getMessage());
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro no Banco de Dados", "Não foi possível excluir a unidade: " + e.getMessage());
        }
    }
}