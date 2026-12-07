package org.githubio.desktop_beleza.service;

import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.Produto;
import org.githubio.desktop_beleza.model.Unidade;
import org.githubio.desktop_beleza.repository.UnidadeRepository;

import java.sql.SQLException;
import java.util.List;

public class UnidadeService {

    private final UnidadeRepository repository;

    public UnidadeService() {
        this.repository = new UnidadeRepository();
    }

    public List<Unidade> listarTodasUnidades() throws SQLException {
        return repository.listarTodasUnidades();
    }

    public List<Produto> listarTodosProdutos() throws SQLException {
        return repository.listarTodosProdutos();
    }

    public void cadastrar(Unidade unidade) throws DadosInvalidosException, SQLException {
        validarUnidade(unidade);

        if (repository.existeNomeUnidade(unidade.getNome(), null)) {
            throw new DadosInvalidosException("Já existe uma unidade cadastrada com esse nome.");
        }

        repository.inserir(unidade);
    }

    public void atualizar(Unidade unidade) throws DadosInvalidosException, SQLException {
        if (unidade.getId() <= 0) {
            throw new DadosInvalidosException("Unidade inválida para atualização.");
        }

        validarUnidade(unidade);

        if (repository.existeNomeUnidade(unidade.getNome(), unidade.getId())) {
            throw new DadosInvalidosException("Já existe outra unidade cadastrada com esse nome.");
        }

        repository.atualizar(unidade);
    }

    public List<Produto> listarServicosVinculados(int idUnidade) throws SQLException {
        return repository.listarServicosVinculados(idUnidade);
    }

    public boolean vincularServico(Unidade unidade, Produto produto) throws DadosInvalidosException, SQLException {
        if (unidade == null || unidade.getId() <= 0) {
            throw new DadosInvalidosException("Selecione uma unidade válida.");
        }
        if (produto == null || produto.getId() <= 0) {
            throw new DadosInvalidosException("Selecione um procedimento válido.");
        }

        if (repository.existeVinculoServico(unidade.getId(), produto.getId())) {
            return false;
        }

        repository.vincularServico(unidade.getId(), produto.getId());
        return true;
    }

    public void desvincularServico(Unidade unidade, Produto produto) throws DadosInvalidosException, SQLException {
        if (unidade == null || unidade.getId() <= 0) {
            throw new DadosInvalidosException("Selecione uma unidade válida.");
        }
        if (produto == null || produto.getId() <= 0) {
            throw new DadosInvalidosException("Selecione um procedimento vinculado para remover.");
        }

        if (repository.possuiDisponibilidadesVinculadas(unidade.getId(), produto.getId())) {
            throw new DadosInvalidosException(
                    "Este procedimento possui disponibilidades associadas na agenda e não pode ser desvinculado."
            );
        }

        repository.desvincularServico(unidade.getId(), produto.getId());
    }

    private void validarUnidade(Unidade unidade) throws DadosInvalidosException {
        if (unidade == null) {
            throw new DadosInvalidosException("Os dados da unidade não foram informados.");
        }

        String nome = unidade.getNome() != null ? unidade.getNome().trim() : "";
        if (nome.isEmpty()) {
            throw new DadosInvalidosException("Informe o nome da unidade.");
        }
        if (nome.length() < 3) {
            throw new DadosInvalidosException("O nome da unidade deve ter pelo menos 3 caracteres.");
        }
        unidade.setNome(nome);

        String endereco = unidade.getEndereco() != null ? unidade.getEndereco().trim() : "";
        if (endereco.isEmpty()) {
            throw new DadosInvalidosException("Informe o endereço da unidade.");
        }
        unidade.setEndereco(endereco);

        String situacao = unidade.getSituacao();
        if (!"A".equals(situacao) && !"D".equals(situacao)) {
            throw new DadosInvalidosException("Selecione uma situação válida para a unidade.");
        }
    }

    public void excluir(Unidade unidade) throws DadosInvalidosException, SQLException {
        if (unidade == null || unidade.getId() <= 0) {
            throw new DadosInvalidosException("Selecione uma unidade na tabela para excluir.");
        }

        if (!"D".equals(unidade.getSituacao())) {
            throw new DadosInvalidosException(
                    "Apenas unidades desativadas podem ser excluídas. Altere o status para \"Desativada\" antes de excluir."
            );
        }

        if (repository.possuiRegistrosVinculados(unidade.getId())) {
            throw new DadosInvalidosException(
                    "Esta unidade possui procedimentos ou registros vinculados no banco de dados e não pode ser excluída."
            );
        }

        try {
            repository.excluir(unidade.getId());
        } catch (java.sql.SQLIntegrityConstraintViolationException e) {
            throw new DadosInvalidosException(
                    "Não é possível excluir esta unidade porque existem registros vinculados a ela no banco de dados."
            );
        }
    }
}