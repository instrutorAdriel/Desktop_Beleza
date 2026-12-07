package org.githubio.desktop_beleza.service;

import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.Produto;
import org.githubio.desktop_beleza.model.Unidade;
import org.githubio.desktop_beleza.repository.ProdutoRepository;

import java.sql.SQLException;
import java.util.List;

public class ProdutoService {

    private final ProdutoRepository repository;
    private final UnidadeService unidadeService;

    public ProdutoService() {
        this.repository = new ProdutoRepository();
        this.unidadeService = new UnidadeService();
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
        validarProduto(produto);

        if (repository.existeNomeServico(produto.getNome(), null)) {
            throw new DadosInvalidosException("Já existe um serviço cadastrado com esse nome.");
        }

        repository.inserir(produto);

        if (unidadeParaVincular != null && unidadeParaVincular.getId() > 0) {
            unidadeService.vincularServico(unidadeParaVincular, produto);
        }
    }

    public void atualizar(Produto produto) throws DadosInvalidosException, SQLException {
        if (produto.getId() <= 0) {
            throw new DadosInvalidosException("Serviço inválido para atualização.");
        }

        validarProduto(produto);

        if (repository.existeNomeServico(produto.getNome(), produto.getId())) {
            throw new DadosInvalidosException("Já existe outro serviço cadastrado com esse nome.");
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