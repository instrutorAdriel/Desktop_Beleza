package org.githubio.desktop_beleza.controller.forms;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.Produto;
import org.githubio.desktop_beleza.model.Unidade;
import org.githubio.desktop_beleza.service.ProdutoService;
import org.githubio.desktop_beleza.util.AlertaUtil;

import java.io.File;

public class ServicoFormController {

    @FXML private Label lblTitulo;
    @FXML private Label lblSubtitulo;
    @FXML private TextField txtNome;
    @FXML private TextArea txtDescricao;
    @FXML private ImageView imgPreview;
    @FXML private Label lblNomeArquivo;
    @FXML private Button btnRemoverImagem;
    @FXML private Button btnSalvar;
    @FXML private Button btnCancelar;

    private final ProdutoService produtoService = new ProdutoService();
    private Produto produtoEdicao;
    private Unidade unidadeVinculoAutomatico;
    private File arquivoImagemSelecionado;
    private boolean removerImagemExistente = false;

    public void setProdutoEdicao(Produto produto) {
        this.produtoEdicao = produto;

        lblTitulo.setText("Editar Serviço");
        lblSubtitulo.setText("Altere o nome, a descrição ou a imagem do procedimento selecionado.");
        btnSalvar.setText("Salvar Alterações");

        txtNome.setText(produto.getNome());
        txtDescricao.setText(produto.getDescricao());

        if (produto.getImagemAnexo() != null && !produto.getImagemAnexo().isBlank()) {
            imgPreview.setImage(new Image(produto.getImagemAnexo(), true));
            lblNomeArquivo.setText("Imagem atual vinculada");
            atualizarVisibilidadeRemover(true);
        }
    }

    public void setUnidadeVinculoAutomatico(Unidade unidade) {
        this.unidadeVinculoAutomatico = unidade;
    }

    @FXML
    private void onSelecionarImagemClick() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Selecionar Imagem do Procedimento");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Imagens (*.png, *.jpg, *.jpeg, *.webp)", "*.png", "*.jpg", "*.jpeg", "*.webp")
        );

        File arquivo = chooser.showOpenDialog(txtNome.getScene().getWindow());
        if (arquivo != null) {
            arquivoImagemSelecionado = arquivo;
            removerImagemExistente = false;
            imgPreview.setImage(new Image(arquivo.toURI().toString()));
            lblNomeArquivo.setText(arquivo.getName());
            atualizarVisibilidadeRemover(true);
        }
    }

    @FXML
    private void onRemoverImagemClick() {
        arquivoImagemSelecionado = null;
        removerImagemExistente = true;
        imgPreview.setImage(null);
        lblNomeArquivo.setText("Nenhuma imagem selecionada (PNG, JPG ou WEBP até 5 MB)");
        atualizarVisibilidadeRemover(false);
    }

    private void atualizarVisibilidadeRemover(boolean visivel) {
        btnRemoverImagem.setVisible(visivel);
        btnRemoverImagem.setManaged(visivel);
    }

    @FXML
    private void onSalvarClick() {
        String nome = txtNome.getText();
        String descricao = txtDescricao.getText();
        File imagemParaUpload = arquivoImagemSelecionado;

        alterarEstadoCarregamento(true);

        Task<Void> tarefaSalvar = new Task<>() {
            @Override
            protected Void call() throws Exception {
                if (produtoEdicao == null) {
                    Produto novoProduto = new Produto(nome, descricao, imagemParaUpload.toString());
                    produtoService.cadastrar(novoProduto, unidadeVinculoAutomatico, imagemParaUpload);
                } else {
                    produtoEdicao.setNome(nome);
                    produtoEdicao.setDescricao(descricao);
                    if (removerImagemExistente) {
                        produtoEdicao.setImagemAnexo(null);
                    }
                    produtoService.atualizar(produtoEdicao, imagemParaUpload);
                }
                return null;
            }
        };

        tarefaSalvar.setOnSucceeded(event -> {
            alterarEstadoCarregamento(false);
            String msg = produtoEdicao == null
                    ? "Serviço cadastrado com sucesso!"
                    : "Serviço atualizado com sucesso!";
            AlertaUtil.exibirAlerta(Alert.AlertType.INFORMATION, "Operação Concluída", msg);
            fecharJanela();
        });

        tarefaSalvar.setOnFailed(event -> {
            alterarEstadoCarregamento(false);
            Throwable erro = tarefaSalvar.getException();
            if (erro instanceof DadosInvalidosException) {
                AlertaUtil.exibirAlerta(Alert.AlertType.WARNING, "Dados Inválidos", erro.getMessage());
            } else {
                AlertaUtil.exibirAlerta(
                        Alert.AlertType.ERROR,
                        "Erro ao Salvar",
                        "Não foi possível salvar o procedimento: " + erro.getMessage()
                );
            }
        });

        Thread thread = new Thread(tarefaSalvar);
        thread.setDaemon(true);
        thread.start();
    }

    private void alterarEstadoCarregamento(boolean salvando) {
        btnSalvar.setDisable(salvando);
        btnCancelar.setDisable(salvando);
        btnSalvar.setText(salvando ? "Salvando..." : (produtoEdicao == null ? "Salvar Procedimento" : "Salvar Alterações"));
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