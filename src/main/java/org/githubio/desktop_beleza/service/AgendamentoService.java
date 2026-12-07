package org.githubio.desktop_beleza.service;

import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.Agendamento;
import org.githubio.desktop_beleza.model.Modelo;
import org.githubio.desktop_beleza.model.Produto;
import org.githubio.desktop_beleza.model.Unidade;
import org.githubio.desktop_beleza.repository.AgendamentoRepository;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

public class AgendamentoService {

    private static final Set<String> STATUS_PERMITIDOS = Set.of(
            "Confirmado", "Realizado", "Cancelado", "Não Compareceu"
    );

    private final AgendamentoRepository repository;

    public AgendamentoService() {
        this.repository = new AgendamentoRepository();
    }

    public static void limparCacheCombos() {
        AgendamentoRepository.limparCacheCombos();
    }

    public List<Produto> listarProdutos() throws SQLException {
        return repository.listarProdutos();
    }

    public List<Produto> listarProdutosPorUnidade(String nomeUnidade) throws SQLException {
        return repository.listarProdutosPorUnidade(nomeUnidade);
    }

    public List<Modelo> listarModelos() throws SQLException {
        return repository.listarModelos();
    }

    public List<Unidade> listarUnidades() throws SQLException {
        return repository.listarUnidades();
    }

    public List<Agendamento> buscarAgendamentos(LocalDate data, String unidade, String servico) throws SQLException {
        return repository.buscarAgendamentos(data, unidade, servico);
    }

    public List<Agendamento> buscarHistorico(LocalDate data, String unidade, String servico) throws SQLException {
        return repository.buscarHistorico(data, unidade, servico);
    }

    public void cadastrarAgendamento(LocalDate data, LocalTime horario, String nomeModelo,
                                     String nomeServico, String nomeUnidade, String emailInstrutor)
            throws DadosInvalidosException, SQLException {
        if (data == null || horario == null) {
            throw new DadosInvalidosException("Informe a data e o horário do agendamento.");
        }
        if (data.isBefore(LocalDate.now())) {
            throw new DadosInvalidosException("Não é possível agendar em datas passadas.");
        }
        if (nomeModelo == null || nomeModelo.isBlank()) {
            throw new DadosInvalidosException("Selecione um modelo.");
        }
        if (nomeServico == null || nomeServico.isBlank()) {
            throw new DadosInvalidosException("Selecione um procedimento.");
        }
        if (nomeUnidade == null || nomeUnidade.isBlank()) {
            throw new DadosInvalidosException("Selecione uma unidade.");
        }

        repository.cadastrarAgendamento(data, horario, nomeModelo, nomeServico, nomeUnidade, emailInstrutor);
    }

    public void editarAgendamento(Agendamento agendamento) throws DadosInvalidosException, SQLException {
        if (agendamento == null || agendamento.getId() <= 0) {
            throw new DadosInvalidosException("Agendamento inválido.");
        }
        if (agendamento.getModelo() == null || agendamento.getModelo().getNome() == null) {
            throw new DadosInvalidosException("Selecione o modelo do agendamento.");
        }
        if (agendamento.getProduto() == null || agendamento.getProduto().getNome() == null) {
            throw new DadosInvalidosException("Selecione o procedimento do agendamento.");
        }
        if (agendamento.getData_hora_agendamento() == null) {
            throw new DadosInvalidosException("Informe a data e o horário do agendamento.");
        }
        if (agendamento.getData_agendamento().isBefore(LocalDate.now())) {
            throw new DadosInvalidosException("A data do agendamento não pode ser anterior a hoje.");
        }

        try {
            repository.editarAgendamento(agendamento);
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("não está vinculado")) {
                throw new DadosInvalidosException(e.getMessage());
            }
            throw e;
        }
    }

    public void atualizarStatus(int idAgendamento, String novoStatus) throws DadosInvalidosException, SQLException {
        if (idAgendamento <= 0) {
            throw new DadosInvalidosException("Agendamento inválido.");
        }
        if (novoStatus == null || !STATUS_PERMITIDOS.contains(novoStatus)) {
            throw new DadosInvalidosException("Status inválido selecionado.");
        }

        repository.atualizarStatus(idAgendamento, novoStatus);
    }

    public void excluirAgendamento(int idAgendamento) throws DadosInvalidosException, SQLException {
        if (idAgendamento <= 0) {
            throw new DadosInvalidosException("Agendamento inválido para exclusão.");
        }

        repository.excluirAgendamento(idAgendamento);
    }

    public int contarPraticasDoMes(String emailInstrutor) throws SQLException {
        if (emailInstrutor == null || emailInstrutor.isBlank()) return 0;
        return repository.contarPraticasDoMes(emailInstrutor);
    }

    public int calcularPercentualVagasOcupadas(String emailInstrutor) throws SQLException {
        if (emailInstrutor == null || emailInstrutor.isBlank()) return 0;
        return repository.calcularPercentualVagasOcupadas(emailInstrutor);
    }

    public int contarTurmasAtivas(String emailInstrutor) throws SQLException {
        if (emailInstrutor == null || emailInstrutor.isBlank()) return 0;
        return repository.contarTurmasAtivas(emailInstrutor);
    }
}