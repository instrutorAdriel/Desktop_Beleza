package org.githubio.desktop_beleza.controller.view;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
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
import org.githubio.desktop_beleza.controller.forms.ModeloFormController;
import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.Modelo;
import org.githubio.desktop_beleza.service.ModeloService;
import org.githubio.desktop_beleza.util.AlertaUtil;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

public class ModeloController implements Initializable {

    @FXML private TableView<Modelo> tabelaModelos;
    @FXML private TableColumn<Modelo, String> colNome;
    @FXML private TableColumn<Modelo, String> colTelefone;
    @FXML private TableColumn<Modelo, String> colEmail;
    @FXML private TableColumn<Modelo, String> colDataNascimento;
    @FXML private TableColumn<Modelo, Void> colAcoes;

    @FXML private TextField txtBuscar;
    @FXML private ComboBox<String> cbFaixaEtaria;
    @FXML private ComboBox<Integer> cbMesAniversario;
    @FXML private Label lblTotalRegistros;

    private final ModeloService modeloService = new ModeloService();
    private final ObservableList<Modelo> cacheModelos = FXCollections.observableArrayList();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        configurarColunas();
        configurarFiltros();
        atualizarTabela();
    }

    private void configurarColunas() {
        colNome.setCellValueFactory(new PropertyValueFactory<>("nome"));
        colTelefone.setCellValueFactory(new PropertyValueFactory<>("telefone"));

        colTelefone.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String tel, boolean empty) {
                super.updateItem(tel, empty);
                setText(empty || tel == null
                        ? null
                        : ModeloFormController.formatarTelefone(ModeloFormController.somenteNumeros(tel)));
            }
        });

        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colDataNascimento.setCellValueFactory(new PropertyValueFactory<>("dataNascimentoFormatada"));

        colAcoes.setCellValueFactory(param -> new ReadOnlyObjectWrapper<>(null));
        configurarColunaAcoes();
    }

    private void configurarFiltros() {
        cbFaixaEtaria.setItems(FXCollections.observableArrayList(
                "Todas as idades",
                "Menor de 18 anos",
                "18 a 29 anos",
                "30 a 49 anos",
                "50 anos ou mais"
        ));
        cbFaixaEtaria.setValue("Todas as idades");

        ObservableList<Integer> meses = FXCollections.observableArrayList(0);
        for (int m = 1; m <= 12; m++) {
            meses.add(m);
        }
        cbMesAniversario.setItems(meses);
        cbMesAniversario.setConverter(new StringConverter<>() {
            @Override
            public String toString(Integer mes) {
                if (mes == null || mes == 0) {
                    return "Todos os meses";
                }
                String nomeMes = Month.of(mes).getDisplayName(TextStyle.FULL, Locale.of("pt", "BR"));
                return nomeMes.substring(0, 1).toUpperCase() + nomeMes.substring(1);
            }

            @Override
            public Integer fromString(String texto) {
                return 0;
            }
        });
        cbMesAniversario.setValue(0);

        txtBuscar.textProperty().addListener((obs, antigo, novo) -> aplicarFiltros());
        cbFaixaEtaria.valueProperty().addListener((obs, antigo, novo) -> aplicarFiltros());
        cbMesAniversario.valueProperty().addListener((obs, antigo, novo) -> aplicarFiltros());
    }

    private void atualizarTabela() {
        try {
            cacheModelos.setAll(modeloService.listarTodos());
            aplicarFiltros();
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(
                    Alert.AlertType.ERROR,
                    "Erro no Banco de Dados",
                    "Não foi possível carregar os modelos: " + e.getMessage()
            );
        }
    }

    private void aplicarFiltros() {
        List<Modelo> filtrados = modeloService.filtrar(
                cacheModelos,
                txtBuscar.getText(),
                cbFaixaEtaria.getValue(),
                cbMesAniversario.getValue()
        );
        tabelaModelos.setItems(FXCollections.observableArrayList(filtrados));
        atualizarContador(filtrados.size());
    }

    private void atualizarContador(int total) {
        if (lblTotalRegistros != null) {
            lblTotalRegistros.setText(total == 1 ? "1 modelo encontrado" : total + " modelos encontrados");
        }
    }

    @FXML
    private void buscar() {
        aplicarFiltros();
    }

    @FXML
    private void limparFiltros() {
        txtBuscar.clear();
        cbFaixaEtaria.setValue("Todas as idades");
        cbMesAniversario.setValue(0);
        aplicarFiltros();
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
            stage.initOwner(tabelaModelos.getScene().getWindow());
            stage.setScene(scene);
            stage.setTitle(modeloParaEditar == null ? "Cadastrar Novo Modelo" : "Editar Modelo");
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setResizable(false);
            Image appIcon = new Image(MainApplication.class.getResource("images/icon.png").toString());
            stage.getIcons().add(appIcon);

            stage.setOnHiding(event -> atualizarTabela());
            stage.show();
        } catch (IOException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro de Interface", "Não foi possível abrir o formulário de modelo.");
        }
    }
}