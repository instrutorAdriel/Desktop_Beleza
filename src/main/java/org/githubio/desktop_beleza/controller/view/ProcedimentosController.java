package org.githubio.desktop_beleza.controller.view;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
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
import org.githubio.desktop_beleza.controller.forms.ServicoFormController;
import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.Produto;
import org.githubio.desktop_beleza.model.Unidade;
import org.githubio.desktop_beleza.service.ProdutoService;
import org.githubio.desktop_beleza.service.UnidadeService;
import org.githubio.desktop_beleza.util.AlertaUtil;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

public class ProcedimentosController implements Initializable {

    @FXML private TableView<Produto> tabelaServicos;
    @FXML private TableColumn<Produto, String> colNome;
    @FXML private TableColumn<Produto, String> colDescricao;
    @FXML private TableColumn<Produto, Void> colAcoes;
    @FXML private TextField txtBuscar;
    @FXML private ComboBox<Unidade> cbUnidade;

    private final ProdutoService produtoService = new ProdutoService();
    private final UnidadeService unidadeService = new UnidadeService();

    private final Unidade todasUnidades = new Unidade(0, "Todas as unidades", null, "A");
    private final ObservableList<Produto> listaServicosCache = FXCollections.observableArrayList();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        colNome.setCellValueFactory(new PropertyValueFactory<>("nome"));
        colDescricao.setCellValueFactory(new PropertyValueFactory<>("descricao"));
        colAcoes.setCellValueFactory(param -> new ReadOnlyObjectWrapper<>(null));
        configurarColunaAcoes();

        tabelaServicos.setItems(listaServicosCache);

        configurarSelectUnidade();
        carregarDadosDoBanco();
    }

    private void configurarSelectUnidade() {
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

        List<Unidade> unidades = new ArrayList<>();
        unidades.add(todasUnidades);
        try {
            unidades.addAll(unidadeService.listarTodasUnidades());
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro ao Carregar Unidades", "Não foi possível listar as unidades: " + e.getMessage());
        }
        cbUnidade.setItems(FXCollections.observableArrayList(unidades));

        cbUnidade.valueProperty().addListener((obs, anterior, atual) -> {
            carregarDadosDoBanco();
            buscar();
        });

        cbUnidade.getSelectionModel().select(todasUnidades);
    }

    private Unidade unidadeSelecionada() {
        Unidade u = cbUnidade == null ? null : cbUnidade.getValue();
        return (u == null || u.getId() == 0) ? null : u;
    }

    private void carregarDadosDoBanco() {
        try {
            Unidade unidade = unidadeSelecionada();
            listaServicosCache.setAll(unidade == null
                    ? produtoService.listarTodos()
                    : produtoService.listarPorUnidade(unidade.getId()));
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro no Banco de Dados", "Não foi possível carregar os procedimentos: " + e.getMessage());
        }
    }

    @FXML
    private void abrirDialogoAdicionar(ActionEvent event) {
        abrirFormularioProcedimento(null);
    }

    private void abrirFormularioProcedimento(Produto produtoParaEditar) {
        try {
            URL formUrl = MainApplication.class.getResource("forms/RegistrarProcedimentoForm.fxml");
            if (formUrl == null) {
                throw new IOException("Arquivo RegistrarProcedimentoForm.fxml não encontrado.");
            }

            FXMLLoader loader = new FXMLLoader(formUrl);
            Parent root = loader.load();

            ServicoFormController controller = loader.getController();
            if (produtoParaEditar != null) {
                controller.setProdutoEdicao(produtoParaEditar);
            } else {
                controller.setUnidadeVinculoAutomatico(unidadeSelecionada());
            }

            Stage stage = new Stage();
            stage.initOwner(tabelaServicos.getScene().getWindow());
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle(produtoParaEditar == null ? "Cadastrar Novo Procedimento" : "Editar Procedimento");
            stage.setResizable(false);
            stage.setScene(new Scene(root));
            Image appIcon = new Image(MainApplication.class.getResource("images/icon.png").toString());
            stage.getIcons().add(appIcon);

            stage.setOnHiding(e -> {
                carregarDadosDoBanco();
                buscar();
            });
            stage.show();
        } catch (IOException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro de Interface", "Não foi possível abrir o formulário de procedimento.");
        }
    }

    private void configurarColunaAcoes() {
        colAcoes.setCellFactory(param -> new TableCell<>() {
            private final Button btnEditar = new Button();
            private final Button btnExcluir = new Button();
            private final HBox container = new HBox(10, btnEditar, btnExcluir);

            {
                btnEditar.getStyleClass().add("editar");
                btnExcluir.getStyleClass().add("excluir");
                container.setAlignment(Pos.CENTER);

                btnEditar.setOnAction(e -> {
                    Produto produto = getTableRow().getItem();
                    if (produto != null) {
                        abrirFormularioProcedimento(produto);
                    }
                });

                btnExcluir.setOnAction(e -> {
                    Produto produto = getTableRow().getItem();
                    if (produto != null) {
                        confirmarExclusao(produto);
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || getTableRow().getItem() == null ? null : container);
            }
        });
    }

    private void confirmarExclusao(Produto produto) {
        boolean confirmado = AlertaUtil.exibirConfirmacaoAlerta(
                "Confirmação de Exclusão",
                "Deseja realmente excluir este procedimento?",
                "O procedimento \"" + produto.getNome() + "\" será removido permanentemente."
        );

        if (!confirmado) return;

        try {
            produtoService.excluir(produto.getId());
            listaServicosCache.remove(produto);
        } catch (DadosInvalidosException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.WARNING, "Exclusão Não Permitida", e.getMessage());
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro ao Excluir", "Não foi possível excluir o procedimento: " + e.getMessage());
        }
    }

    @FXML
    private void disponibilizarAgendamento() {
        try {
            URL formUrl = MainApplication.class.getResource("forms/DisponibilizarProcedimentoForm.fxml");
            if (formUrl == null) {
                throw new IOException("Arquivo DisponibilizarProcedimentoForm.fxml não encontrado.");
            }

            FXMLLoader loader = new FXMLLoader(formUrl);
            Parent root = loader.load();

            DisponibilizarProcedimentoFormController controller = loader.getController();
            controller.selecionarUnidade(unidadeSelecionada());

            Stage stage = new Stage();
            stage.initOwner(tabelaServicos.getScene().getWindow());
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle("Disponibilizar Procedimento na Agenda");
            stage.setResizable(false);
            stage.setScene(new Scene(root));
            Image appIcon = new Image(MainApplication.class.getResource("images/icon.png").toString());
            stage.getIcons().add(appIcon);
            stage.showAndWait();
        } catch (IOException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro de Interface", "Não foi possível abrir o formulário de disponibilidade.");
            System.err.println(e.getMessage());
        }
    }

    @FXML
    private void buscar() {
        String termo = txtBuscar.getText();
        if (termo == null || termo.isBlank()) {
            tabelaServicos.setItems(listaServicosCache);
            return;
        }
        String filtro = termo.toLowerCase().trim();

        ObservableList<Produto> listaFiltrada = FXCollections.observableArrayList(
                listaServicosCache.stream()
                        .filter(s -> (s.getNome() != null && s.getNome().toLowerCase().contains(filtro))
                                || (s.getDescricao() != null && s.getDescricao().toLowerCase().contains(filtro)))
                        .toList()
        );

        tabelaServicos.setItems(listaFiltrada);
    }
}