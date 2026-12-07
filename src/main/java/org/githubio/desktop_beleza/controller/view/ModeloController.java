package org.githubio.desktop_beleza.controller.view;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.githubio.desktop_beleza.MainApplication;
import org.githubio.desktop_beleza.controller.forms.ModeloFormController;
import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.Modelo;
import org.githubio.desktop_beleza.service.ModeloService;
import org.githubio.desktop_beleza.util.AlertaUtil;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.util.ResourceBundle;

public class ModeloController implements Initializable {

    @FXML private TableView<Modelo> tabelaModelos;
    @FXML private TableColumn<Modelo, String> colNome;
    @FXML private TableColumn<Modelo, String> colTelefone;
    @FXML private TableColumn<Modelo, String> colEmail;
    @FXML private TableColumn<Modelo, String> colDataNascimento;
    @FXML private TableColumn<Modelo, Void> colAcoes;
    @FXML private TextField txtBuscar;

    private final ModeloService modeloService = new ModeloService();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        colNome.setCellValueFactory(new PropertyValueFactory<>("nome"));
        colTelefone.setCellValueFactory(new PropertyValueFactory<>("telefone"));

        colTelefone.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String tel, boolean empty) {
                super.updateItem(tel, empty);
                setText(empty || tel == null ? null : ModeloFormController.formatarTelefone(ModeloFormController.somenteNumeros(tel)));
            }
        });

        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colDataNascimento.setCellValueFactory(new PropertyValueFactory<>("dataNascimentoFormatada"));

        colAcoes.setCellValueFactory(param -> new ReadOnlyObjectWrapper<>(null));
        configurarColunaAcoes();

        atualizarTabela();
    }

    private void atualizarTabela() {
        try {
            tabelaModelos.setItems(FXCollections.observableArrayList(modeloService.listarTodos()));
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro no Banco de Dados", "Não foi possível carregar os modelos: " + e.getMessage());
        }
    }

    private void configurarColunaAcoes() {
        colAcoes.setCellFactory(param -> new TableCell<>() {
            private final Button btnEdit = new Button();
            private final Button btnDel = new Button();
            private final HBox container = new HBox(10, btnEdit, btnDel);

            {
                btnEdit.getStyleClass().add("editar");
                btnDel.getStyleClass().add("excluir");
                container.setAlignment(Pos.CENTER);

                btnEdit.setOnAction(e -> {
                    Modelo selecionado = getTableRow().getItem();
                    if (selecionado != null) {
                        abrirFormularioModelo(selecionado);
                    }
                });

                btnDel.setOnAction(e -> confirmarExclusao(getTableRow().getItem()));
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || getTableRow().getItem() == null ? null : container);
            }
        });
    }

    private void confirmarExclusao(Modelo modelo) {
        if (modelo == null) return;

        boolean confirmado = AlertaUtil.exibirConfirmacaoAlerta(
                "Confirmação de Exclusão",
                "Deseja realmente excluir este modelo?",
                "O cadastro de \"" + modelo.getNome() + "\" será removido permanentemente."
        );

        if (confirmado) {
            try {
                modeloService.excluir(modelo.getId());
                atualizarTabela();
            } catch (DadosInvalidosException e) {
                AlertaUtil.exibirAlerta(Alert.AlertType.WARNING, "Exclusão Não Permitida", e.getMessage());
            } catch (SQLException e) {
                AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro ao Excluir", "Não foi possível excluir o modelo: " + e.getMessage());
            }
        }
    }

    @FXML
    private void abrirTelaAdcionarPopUp() {
        abrirFormularioModelo(null);
    }

    private void abrirFormularioModelo(Modelo modeloParaEditar) {
        try {
            FXMLLoader fxmlLoader = new FXMLLoader(MainApplication.class.getResource("forms/ModeloForm.fxml"));
            Scene scene = new Scene(fxmlLoader.load());

            ModeloFormController formController = fxmlLoader.getController();
            if (modeloParaEditar != null) {
                formController.setModeloEdicao(modeloParaEditar);
            }

            Stage stage = new Stage();
            stage.setScene(scene);
            stage.setTitle(modeloParaEditar == null ? "Cadastrar Novo Modelo" : "Editar Modelo");
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setResizable(false);

            stage.setOnHiding(event -> atualizarTabela());
            stage.show();
        } catch (IOException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro de Interface", "Não foi possível abrir o formulário de modelo.");
        }
    }

    @FXML
    private void buscar() {
        try {
            tabelaModelos.setItems(FXCollections.observableArrayList(
                    modeloService.buscar(txtBuscar.getText())
            ));
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro na Busca", "Não foi possível buscar os modelos: " + e.getMessage());
        }
    }
}