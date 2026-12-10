package org.githubio.desktop_beleza.service;

import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.Produto;
import org.githubio.desktop_beleza.model.Unidade;
import org.githubio.desktop_beleza.repository.ProdutoRepository;

import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;

public class ProdutoService {

    private static final long TAMANHO_MAXIMO_BYTES = 5L * 1024 * 1024; // 5 MB
    private static final Set<String> EXTENSOES_PERMITIDAS = Set.of("png", "jpg", "jpeg", "webp");

    private final ProdutoRepository repository;
    private final UnidadeService unidadeService;
    private final CloudinaryService cloudinaryService;

    public ProdutoService() {
        this.repository = new ProdutoRepository();
        this.unidadeService = new UnidadeService();
        this.cloudinaryService = new CloudinaryService();
    }

    public List<Produto> listarTodos() throws SQLException {
        return repository.listarTodos();
    }

    public List<Produto> listarPorUnidade(int idUnidade) throws SQLException {
        if (idUnidade <= 0) {
            return repository.listarTodos();
        }
        return repository.listarPorUnidade(idUnidade);
    }

    public void cadastrar(Produto produto, Unidade unidadeParaVincular)
            throws DadosInvalidosException, SQLException {
        try {
            cadastrar(produto, unidadeParaVincular, null);
        } catch (IOException e) {
            throw new DadosInvalidosException("Erro ao processar imagem: " + e.getMessage());
        }
    }

    public void cadastrar(Produto produto, Unidade unidadeParaVincular, File arquivoImagem)
            throws DadosInvalidosException, SQLException, IOException {
        validarProduto(produto);
        validarArquivoImagem(arquivoImagem);

        if (repository.existeNomeServico(produto.getNome(), null)) {
            throw new DadosInvalidosException("Já existe um serviço cadastrado com esse nome.");
        }

        if (arquivoImagem != null) {
            String urlImagem = cloudinaryService.uploadImagemProcedimento(arquivoImagem);
            produto.setImagemAnexo(urlImagem);
        }

        repository.inserir(produto);

        if (unidadeParaVincular != null && unidadeParaVincular.getId() > 0) {
            unidadeService.vincularServico(unidadeParaVincular, produto);
        }
    }

    public void atualizar(Produto produto) throws DadosInvalidosException, SQLException {
        try {
            atualizar(produto, null);
        } catch (IOException e) {
            throw new DadosInvalidosException("Erro ao processar imagem: " + e.getMessage());
        }
    }

    public void atualizar(Produto produto, File novoArquivoImagem)
            throws DadosInvalidosException, SQLException, IOException {
        if (produto.getId() <= 0) {
            throw new DadosInvalidosException("Serviço inválido para atualização.");
        }

        validarProduto(produto);
        validarArquivoImagem(novoArquivoImagem);

        if (repository.existeNomeServico(produto.getNome(), produto.getId())) {
            throw new DadosInvalidosException("Já existe outro serviço cadastrado com esse nome.");
        }

        if (novoArquivoImagem != null) {
            String urlImagem = cloudinaryService.uploadImagemProcedimento(novoArquivoImagem);
            produto.setImagemAnexo(urlImagem);
        }

        repository.atualizar(produto);
    }

    public void excluir(int idProduto) throws DadosInvalidosException, SQLException {
        if (idProduto <= 0) {
            throw new DadosInvalidosException("Identificador do serviço inválido.");
        }

        if (repository.possuiVinculos(idProduto)) {
            throw new DadosInvalidosException(
                    "Este serviço está vinculado a uma ou mais unidades e não pode ser excluído. Desvincule-o primeiro."
            );
        }

        repository.excluir(idProduto);
    }

    private void validarArquivoImagem(File arquivo) throws DadosInvalidosException {
        if (arquivo == null) {
            return;
        }
        if (!arquivo.exists() || !arquivo.isFile()) {
            throw new DadosInvalidosException("O arquivo de imagem selecionado não é válido.");
        }
        if (arquivo.length() > TAMANHO_MAXIMO_BYTES) {
            throw new DadosInvalidosException("A imagem deve ter no máximo 5 MB.");
        }

        String nome = arquivo.getName();
        int ponto = nome.lastIndexOf('.');
        String ext = ponto >= 0 ? nome.substring(ponto + 1).toLowerCase() : "";
        if (!EXTENSOES_PERMITIDAS.contains(ext)) {
            throw new DadosInvalidosException("Formato inválido. Selecione uma imagem PNG, JPG, JPEG ou WEBP.");
        }
    }

    private void validarProduto(Produto produto) throws DadosInvalidosException {
        if (produto == null) {
            throw new DadosInvalidosException("Os dados do serviço não foram informados.");
        }

        String nome = produto.getNome() != null ? produto.getNome().trim() : "";
        if (nome.isEmpty()) {
            throw new DadosInvalidosException("O nome do serviço é obrigatório.");
        }
        if (nome.length() < 3) {
            throw new DadosInvalidosException("O nome do serviço deve conter pelo menos 3 caracteres.");
        }
        produto.setNome(nome);

        String descricao = produto.getDescricao() != null ? produto.getDescricao().trim() : "";
        if (descricao.isEmpty()) {
            throw new DadosInvalidosException("A descrição do serviço é obrigatória.");
        }
        produto.setDescricao(descricao);
    }
}