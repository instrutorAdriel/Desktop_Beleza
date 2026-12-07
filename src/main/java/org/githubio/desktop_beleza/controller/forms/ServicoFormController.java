
package org.githubio.desktop_beleza.controller.forms;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.Produto;
import org.githubio.desktop_beleza.model.Unidade;
import org.githubio.desktop_beleza.service.ProdutoService;
import org.githubio.desktop_beleza.util.AlertaUtil;

import java.sql.SQLException;

public class ServicoFormController {

    @FXML private Label lblTitulo;
    @FXML private Label lblSubtitulo;
    @FXML private TextField txtNome;
    @FXML private TextArea txtDescricao;
    @FXML private Button btnSalvar;

    private final ProdutoService produtoService = new ProdutoService();
    private Produto produtoEdicao;
    private Unidade unidadeVinculoAutomatico;

    public void setProdutoEdicao(Produto produto) {
        this.produtoEdicao = produto;

        lblTitulo.setText("Editar Serviço");
        lblSubtitulo.setText("Altere o nome ou a descrição do procedimento selecionado.");
        btnSalvar.setText("Salvar Alterações");

        txtNome.setText(produto.getNome());
        txtDescricao.setText(produto.getDescricao());
    }

    public void setUnidadeVinculoAutomatico(Unidade unidade) {
        this.unidadeVinculoAutomatico = unidade;
    }

    @FXML
    private void onSalvarClick() {
        try {
            if (produtoEdicao == null) {
                Produto novoProduto = new Produto(txtNome.getText(), txtDescricao.getText());
                produtoService.cadastrar(novoProduto, unidadeVinculoAutomatico);
                AlertaUtil.exibirAlerta(
                        Alert.AlertType.INFORMATION,
                        "Cadastro Concluído",
                        "Serviço cadastrado com sucesso!"
                );
            } else {
                produtoEdicao.setNome(txtNome.getText());
                produtoEdicao.setDescricao(txtDescricao.getText());
                produtoService.atualizar(produtoEdicao);
                AlertaUtil.exibirAlerta(
                        Alert.AlertType.INFORMATION,
                        "Atualização Concluída",
                        "Serviço atualizado com sucesso!"
                );
            }
            fecharJanela();
        } catch (DadosInvalidosException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.WARNING, "Dados Inválidos", e.getMessage());
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro no Banco de Dados", "Não foi possível salvar o serviço: " + e.getMessage());
        }
    }

    @FXML
    private void onCancelarClick() {
        fecharJanela();
    }

    private void fecharJanela() {
        Stage stage = (Stage) txtNome.getScene().getWindow();
        stage.close();
    }
}