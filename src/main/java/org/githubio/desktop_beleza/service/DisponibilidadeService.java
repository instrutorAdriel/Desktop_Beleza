package org.githubio.desktop_beleza.service;

import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.*;
import org.githubio.desktop_beleza.model.dto.DisponibilidadeDetalhe;
import org.githubio.desktop_beleza.repository.DisponibilidadeRepository;
import org.githubio.desktop_beleza.repository.InstrutorTurmaRepository;
import org.githubio.desktop_beleza.repository.UnidadeRepository;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public class DisponibilidadeService {

    private final DisponibilidadeRepository repository;
    private final UnidadeRepository unidadeRepository;
    private final InstrutorTurmaRepository instrutorTurmaRepository;

    public DisponibilidadeService() {
        this.repository = new DisponibilidadeRepository();
        this.unidadeRepository = new UnidadeRepository();
        this.instrutorTurmaRepository = new InstrutorTurmaRepository();
    }

    public List<Unidade> listarUnidadesAtivas() throws SQLException {
        return repository.listarUnidadesAtivas();
    }

    public List<Produto> listarServicosPorUnidade(int idUnidade) throws SQLException {
        if (idUnidade <= 0) {
            return List.of();
        }
        return repository.listarServicosPorUnidade(idUnidade);
    }

    public List<Turma> listarTurmasAtivas() throws SQLException {
        return repository.listarTurmasAtivas();
    }

    public InstrutorTurma buscarVinculoInstrutorTurma(Instrutor instrutor, Turma turma) throws SQLException {
        return instrutorTurmaRepository.buscarVinculoPeloInstrutorETurma(instrutor, turma);
    }

    public List<Turma> buscarTurmasDoInstrutor(Instrutor instrutor) throws SQLException {
        if (instrutor == null || instrutor.getId_instrutor() <= 0) {
            return List.of();
        }
        return instrutorTurmaRepository.buscarTurmasDoInstrutor(instrutor);
    }

    public boolean disponibilizar(Disponibilidade disponibilidade, Turma turma)
            throws DadosInvalidosException, SQLException {
        validarDisponibilidade(disponibilidade, turma);

        if (disponibilidade.getInstrutorTurma() == null || disponibilidade.getInstrutorTurma().getId_instrutor_turma() <= 0) {
            throw new DadosInvalidosException(
                    "O instrutor logado não possui vínculo de gerenciamento com a turma selecionada."
            );
        }

        int idUnidade = disponibilidade.getProdutoUnidade().getUnidade().getId();
        int idProduto = disponibilidade.getProdutoUnidade().getProduto().getId();

        if (!unidadeRepository.existeVinculoServico(idUnidade, idProduto)) {
            throw new DadosInvalidosException(
                    "Este procedimento não está vinculado à unidade selecionada. Vincule-o primeiro em \"Gerenciar procedimentos\"."
            );
        }

        return repository.disponibilizar(disponibilidade);
    }

    private void validarDisponibilidade(Disponibilidade disponibilidade, Turma turma)
            throws DadosInvalidosException {
        LocalDateTime agora = LocalDateTime.now();

        if (disponibilidade == null || disponibilidade.getProdutoUnidade() == null) {
            throw new DadosInvalidosException("Os dados da disponibilidade não foram informados.");
        }

        Unidade unidade = disponibilidade.getProdutoUnidade().getUnidade();
        if (unidade == null || unidade.getId() <= 0) {
            throw new DadosInvalidosException("Selecione uma unidade válida.");
        }

        Produto produto = disponibilidade.getProdutoUnidade().getProduto();
        if (produto == null || produto.getId() <= 0) {
            throw new DadosInvalidosException("Selecione um procedimento vinculado à unidade.");
        }

        if (turma == null || turma.getId_turma() <= 0) {
            throw new DadosInvalidosException("Selecione uma turma ativa responsável pelo atendimento.");
        }

        LocalDate data = disponibilidade.getData_disponibilidade();
        if (data == null) {
            throw new DadosInvalidosException("Informe a data em que o serviço será disponibilizado.");
        }
        if (data.isBefore(agora.toLocalDate())) {
            throw new DadosInvalidosException("A data da disponibilidade não pode ser anterior à data de hoje.");
        }

        LocalTime inicio = disponibilidade.getHora_inicio();
        LocalTime fim = disponibilidade.getHora_fim();
        if (inicio == null || fim == null) {
            throw new DadosInvalidosException("Informe os horários de início e término.");
        }
        if (data.equals(agora.toLocalDate()) && !LocalDateTime.of(data, inicio).isAfter(agora)) {
            throw new DadosInvalidosException("O horário de início deve ser posterior ao horário atual.");
        }
        if (!fim.isAfter(inicio)) {
            throw new DadosInvalidosException("O horário de término deve ser posterior ao horário de início.");
        }

        if (disponibilidade.getTotal_vagas() <= 0) {
            throw new DadosInvalidosException("A quantidade de vagas deve ser de pelo menos 1.");
        }
    }

    public List<DisponibilidadeDetalhe> listarPorInstrutor(Instrutor instrutor, LocalDate data, Integer idUnidade)
            throws SQLException {
        if (instrutor == null || instrutor.getId_instrutor() <= 0) {
            return List.of();
        }
        return repository.listarPorInstrutor(instrutor.getId_instrutor(), data, idUnidade);
    }

    public List<Agendamento> listarModelosInscritos(int idDisponibilidade) throws SQLException {
        if (idDisponibilidade <= 0) {
            return List.of();
        }
        return repository.listarModelosInscritos(idDisponibilidade);
    }

    public void atualizar(int idDisponibilidade, Disponibilidade disponibilidade, Turma turma)
            throws DadosInvalidosException, SQLException {
        if (idDisponibilidade <= 0) {
            throw new DadosInvalidosException("Disponibilidade inválida para edição.");
        }

        validarDisponibilidade(disponibilidade, turma);

        if (disponibilidade.getInstrutorTurma() == null || disponibilidade.getInstrutorTurma().getId_instrutor_turma() <= 0) {
            throw new DadosInvalidosException("O instrutor logado não possui vínculo com a turma selecionada.");
        }

        int ocupadas = repository.contarAgendamentosAtivos(idDisponibilidade);
        if (disponibilidade.getTotal_vagas() < ocupadas) {
            throw new DadosInvalidosException(
                    "Não é possível definir " + disponibilidade.getTotal_vagas()
                            + " vaga(s), pois já existem " + ocupadas + " modelo(s) inscrito(s)."
            );
        }

        repository.atualizar(idDisponibilidade, disponibilidade);
    }

    public void excluir(int idDisponibilidade) throws DadosInvalidosException, SQLException {
        if (idDisponibilidade <= 0) {
            throw new DadosInvalidosException("Disponibilidade inválida para exclusão.");
        }

        int totalVinculados = repository.contarAgendamentosVinculados(idDisponibilidade);
        if (totalVinculados > 0) {
            throw new DadosInvalidosException(
                    "Esta disponibilidade possui " + totalVinculados
                            + " agendamento(s) associado(s) e não pode ser excluída."
            );
        }

        repository.excluir(idDisponibilidade);
    }
}