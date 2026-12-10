package org.githubio.desktop_beleza.service;

import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.Instrutor;
import org.githubio.desktop_beleza.model.Turma;
import org.githubio.desktop_beleza.model.enums.Turno;
import org.githubio.desktop_beleza.repository.TurmaRepository;

import java.sql.SQLException;
import java.util.List;

public class TurmaService {

    private final TurmaRepository repository;

    public TurmaService() {
        this.repository = new TurmaRepository();
    }

    public List<Turma> listarTodas() throws SQLException {
        return repository.listarTodas();
    }

    public List<Turma> buscarPorNome(String nome) throws SQLException {
        if (nome == null || nome.trim().isEmpty()) {
            return repository.listarTodas();
        }
        return repository.buscarPorNome(nome.trim());
    }

    public List<Instrutor> listarInstrutores() throws SQLException {
        return repository.listarInstrutores();
    }

    public void cadastrar(Turma turma) throws DadosInvalidosException, SQLException {
        validarTurma(turma);

        if (repository.existeNomeTurma(turma.getNome_turma(), null)) {
            throw new DadosInvalidosException("Já existe uma turma cadastrada com esse nome.");
        }

        turma.setSituacao('A');
        repository.salvar(turma);
    }

    public void atualizar(Turma turma) throws DadosInvalidosException, SQLException {
        if (turma.getId_turma() <= 0) {
            throw new DadosInvalidosException("Turma inválida para atualização.");
        }

        validarTurma(turma);

        if (turma.getSituacao() != 'A' && turma.getSituacao() != 'C') {
            throw new DadosInvalidosException("Selecione uma situação válida para a turma.");
        }

        if (repository.existeNomeTurma(turma.getNome_turma(), turma.getId_turma())) {
            throw new DadosInvalidosException("Já existe outra turma cadastrada com esse nome.");
        }

        repository.atualizar(turma);
    }

    public void excluir(int idTurma) throws DadosInvalidosException, SQLException {
        if (idTurma <= 0) {
            throw new DadosInvalidosException("Identificador da turma inválido para exclusão.");
        }
        repository.excluir(idTurma);
    }

    private void validarTurma(Turma turma) throws DadosInvalidosException {
        if (turma == null) {
            throw new DadosInvalidosException("Os dados da turma não foram informados.");
        }

        String nome = turma.getNome_turma() != null ? turma.getNome_turma().trim() : "";
        if (nome.isEmpty()) {
            throw new DadosInvalidosException("O nome da turma é obrigatório.");
        }
        if (nome.length() < 3) {
            throw new DadosInvalidosException("O nome da turma deve ter pelo menos 3 caracteres.");
        }
        turma.setNome_turma(nome);

        if (turma.getTurno() == null) {
            throw new DadosInvalidosException("Selecione o turno da turma.");
        }

        if (turma.getInstrutor() == null || turma.getInstrutor().getId_instrutor() <= 0) {
            throw new DadosInvalidosException("Nenhum instrutor válido foi vinculado à turma.");
        }

        if (turma.getInstrutor().getUsuario() == null || turma.getInstrutor().getUsuario().getId_usuario() <= 0) {
            throw new DadosInvalidosException("Os dados de usuário do instrutor estão incompletos.");
        }
    }

    public boolean correspondeAosFiltros(Turma turma, String termoBusca, String filtroStatus, Turno filtroTurno) {
        if (turma == null) {
            return false;
        }

        if (!correspondeAoStatus(turma.getSituacao(), filtroStatus)) {
            return false;
        }

        if (filtroTurno != null && turma.getTurno() != filtroTurno) {
            return false;
        }

        if (termoBusca == null || termoBusca.isBlank()) {
            return true;
        }

        String termo = termoBusca.trim().toLowerCase();
        String nomeTurma = turma.getNome_turma() != null ? turma.getNome_turma().toLowerCase() : "";
        String emailInstrutor = turma.getEmailInstrutor() != null ? turma.getEmailInstrutor().toLowerCase() : "";
        String nomeTurno = turma.getTurno() != null ? turma.getTurno().getNome().toLowerCase() : "";
        String status = turma.getSituacaoFormatada() != null ? turma.getSituacaoFormatada().toLowerCase() : "";

        return nomeTurma.contains(termo)
                || emailInstrutor.contains(termo)
                || nomeTurno.contains(termo)
                || status.contains(termo);
    }

    private boolean correspondeAoStatus(char situacao, String filtroStatus) {
        if (filtroStatus == null || filtroStatus.isBlank() || "Todas".equalsIgnoreCase(filtroStatus)) {
            return true;
        }
        return switch (filtroStatus) {
            case "Ativas" -> situacao == 'A';
            case "Concluídas" -> situacao == 'C';
            default -> true;
        };
    }

    public List<Turma> filtrar(List<Turma> turmas, String termoBusca, String filtroStatus, Turno filtroTurno) {
        if (turmas == null || turmas.isEmpty()) {
            return List.of();
        }
        return turmas.stream()
                .filter(turma -> correspondeAosFiltros(turma, termoBusca, filtroStatus, filtroTurno))
                .toList();
    }
}