package org.githubio.desktop_beleza.service;

import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.Disponibilidade;
import org.githubio.desktop_beleza.model.Produto;
import org.githubio.desktop_beleza.model.Turma;
import org.githubio.desktop_beleza.model.Unidade;
import org.githubio.desktop_beleza.repository.DisponibilidadeRepository;
import org.githubio.desktop_beleza.repository.UnidadeRepository;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public class DisponibilidadeService {

    private final DisponibilidadeRepository repository;
    private final UnidadeRepository unidadeRepository;

    public DisponibilidadeService() {
        this.repository = new DisponibilidadeRepository();
        this.unidadeRepository = new UnidadeRepository();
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

    public boolean disponibilizar(Disponibilidade disponibilidade, Turma turma)
            throws DadosInvalidosException, SQLException {
        validarDisponibilidade(disponibilidade, turma);

        int idUnidade = disponibilidade.getProdutoUnidade().getUnidade().getId();
        int idProduto = disponibilidade.getProdutoUnidade().getProduto().getId();

        if (!unidadeRepository.existeVinculoServico(idUnidade, idProduto)) {
            throw new DadosInvalidosException(
                    "Este procedimento não está vinculado à unidade selecionada. Vincule-o primeiro em \"Gerenciar procedimentos\"."
            );
        }

        return repository.disponibilizar(disponibilidade, turma.getId_turma());
    }

    private void validarDisponibilidade(Disponibilidade disponibilidade, Turma turma)
            throws DadosInvalidosException {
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
        if (data.isBefore(LocalDate.now())) {
            throw new DadosInvalidosException("A data da disponibilidade não pode ser anterior à data de hoje.");
        }

        LocalTime inicio = disponibilidade.getHora_inicio();
        LocalTime fim = disponibilidade.getHora_fim();
        if (inicio == null || fim == null) {
            throw new DadosInvalidosException("Informe os horários de início e término.");
        }
        if (!fim.isAfter(inicio)) {
            throw new DadosInvalidosException("O horário de término deve ser posterior ao horário de início.");
        }

        if (disponibilidade.getTotal_vagas() <= 0) {
            throw new DadosInvalidosException("A quantidade de vagas deve ser de pelo menos 1.");
        }
    }
}