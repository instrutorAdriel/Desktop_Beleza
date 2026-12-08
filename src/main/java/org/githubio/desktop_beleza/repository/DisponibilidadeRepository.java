package org.githubio.desktop_beleza.repository;

import org.githubio.desktop_beleza.config.DatabaseConnection;
import org.githubio.desktop_beleza.model.*;
import org.githubio.desktop_beleza.model.dto.DisponibilidadeDetalhe;
import org.githubio.desktop_beleza.model.enums.SituacaoAgendamento;
import org.githubio.desktop_beleza.model.enums.Turno;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class DisponibilidadeRepository {

    public List<Unidade> listarUnidadesAtivas() throws SQLException {
        String sql = "SELECT id_unidade, nome_unidade, endereco, situacao FROM unidade WHERE situacao = 'A' ORDER BY nome_unidade";
        List<Unidade> unidades = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                unidades.add(new Unidade(
                        rs.getInt("id_unidade"),
                        rs.getString("nome_unidade"),
                        rs.getString("endereco"),
                        rs.getString("situacao")
                ));
            }
        }
        return unidades;
    }

    public List<Produto> listarServicosPorUnidade(int idUnidade) throws SQLException {
        String sql = """
                SELECT DISTINCT p.id_produto, p.nome_produto, p.descricao, p.imagem_anexo
                FROM produto_unidade pu
                INNER JOIN produto p ON p.id_produto = pu.id_produto
                WHERE pu.id_unidade = ?
                ORDER BY p.nome_produto
                """;
        List<Produto> servicos = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idUnidade);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    servicos.add(new Produto(
                            rs.getInt("id_produto"),
                            rs.getString("nome_produto"),
                            rs.getString("descricao"),
                            rs.getString("imagem_anexo")
                    ));
                }
            }
        }
        return servicos;
    }

    public List<Turma> listarTurmasAtivas() throws SQLException {
        String sql = "SELECT id_turma, nome_turma, turno, situacao FROM turma WHERE situacao = 'A' ORDER BY nome_turma";
        List<Turma> turmas = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                Turma turma = new Turma();
                turma.setId_turma(rs.getInt("id_turma"));
                turma.setNome_turma(rs.getString("nome_turma"));
                turma.setTurno(converterTurno(rs.getString("turno")));
                turma.setSituacao(rs.getString("situacao").charAt(0));
                turmas.add(turma);
            }
        }
        return turmas;
    }

    /**
     * Disponibiliza um serviço já vinculado à unidade na agenda da turma.
     *
     * @return true se criou um novo registro; false se somou vagas em um horário já existente.
     */
    public boolean disponibilizar(Disponibilidade disponibilidade) throws SQLException {
        int idUnidade = disponibilidade.getProdutoUnidade().getUnidade().getId();
        int idProduto = disponibilidade.getProdutoUnidade().getProduto().getId();
        int idInstrutorTurma = disponibilidade.getInstrutorTurma().getId_instrutor_turma(); // ajuste para o getter do seu model InstrutorTurma

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int idProdutoUnidade = buscarProdutoUnidade(conn, idUnidade, idProduto);
                boolean criada = inserirOuSomarVagas(
                        conn,
                        idProdutoUnidade,
                        idInstrutorTurma,
                        disponibilidade.getData_disponibilidade(),
                        disponibilidade.getHora_inicio(),
                        disponibilidade.getHora_fim(),
                        disponibilidade.getTotal_vagas()
                );
                conn.commit();
                AgendamentoRepository.limparCacheCombos();
                return criada;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    private int buscarProdutoUnidade(Connection conn, int idUnidade, int idProduto) throws SQLException {
        String buscar = "SELECT id_produto_unidade FROM produto_unidade WHERE id_unidade = ? AND id_produto = ? LIMIT 1";
        try (PreparedStatement stmt = conn.prepareStatement(buscar)) {
            stmt.setInt(1, idUnidade);
            stmt.setInt(2, idProduto);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("id_produto_unidade");
                }
            }
        }
        throw new SQLException("O procedimento selecionado não está vinculado à unidade informada.");
    }

    private boolean inserirOuSomarVagas(Connection conn, int idProdutoUnidade, int idInstrutorTurma, LocalDate data,
                                        LocalTime inicio, LocalTime fim, int vagas) throws SQLException {
        String buscar = """
            SELECT id_disponibilidade
            FROM disponibilidade
            WHERE data_disponibilidade = ?
              AND hora_inicio = ?
              AND id_produto_unidade = ?
              AND id_instrutor_turma = ?
            ORDER BY id_disponibilidade
            LIMIT 1
            """;
        try (PreparedStatement stmt = conn.prepareStatement(buscar)) {
            stmt.setDate(1, Date.valueOf(data));
            stmt.setTime(2, Time.valueOf(inicio));
            stmt.setInt(3, idProdutoUnidade);
            stmt.setInt(4, idInstrutorTurma);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    int idDisponibilidade = rs.getInt(1);
                    String somar = "UPDATE disponibilidade SET total_vagas = total_vagas + ?, hora_fim = ? WHERE id_disponibilidade = ?";
                    try (PreparedStatement upd = conn.prepareStatement(somar)) {
                        upd.setInt(1, vagas);
                        upd.setTime(2, Time.valueOf(fim));
                        upd.setInt(3, idDisponibilidade);
                        upd.executeUpdate();
                    }
                    return false;
                }
            }
        }

        String inserir = """
            INSERT INTO disponibilidade
                (total_vagas, hora_fim, data_disponibilidade, hora_inicio, id_produto_unidade, id_instrutor_turma)
            VALUES (?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement stmt = conn.prepareStatement(inserir)) {
            stmt.setInt(1, vagas);
            stmt.setTime(2, Time.valueOf(fim));
            stmt.setDate(3, Date.valueOf(data));
            stmt.setTime(4, Time.valueOf(inicio));
            stmt.setInt(5, idProdutoUnidade);
            stmt.setInt(6, idInstrutorTurma);
            stmt.executeUpdate();
        }
        return true;
    }

    private Turno converterTurno(String valor) {
        if (valor == null) return null;
        for (Turno t : Turno.values()) {
            if (t.getNome().equalsIgnoreCase(valor) || t.name().equalsIgnoreCase(valor)) {
                return t;
            }
        }
        return null;
    }

    public List<DisponibilidadeDetalhe> listarPorInstrutor(int idInstrutor, LocalDate dataFiltro, Integer idUnidadeFiltro)
            throws SQLException {
        StringBuilder sql = new StringBuilder("""
            SELECT d.id_disponibilidade,
                   d.data_disponibilidade,
                   d.hora_inicio,
                   d.hora_fim,
                   d.total_vagas,
                   COUNT(CASE WHEN a.situacao NOT IN ('Cancelado', 'Não Compareceu') THEN a.id_agendamento END) AS vagas_ocupadas,
                   u.id_unidade,
                   u.nome_unidade,
                   p.id_produto,
                   p.nome_produto,
                   t.id_turma,
                   t.nome_turma
            FROM disponibilidade d
            INNER JOIN produto_unidade pu ON pu.id_produto_unidade = d.id_produto_unidade
            INNER JOIN unidade u ON u.id_unidade = pu.id_unidade
            INNER JOIN produto p ON p.id_produto = pu.id_produto
            INNER JOIN instrutor_gerencia_turma igt ON igt.id_instrutor_turma = d.id_instrutor_turma
            INNER JOIN turma t ON t.id_turma = igt.id_turma
            LEFT JOIN agendamento a ON a.id_disponibilidade = d.id_disponibilidade
            WHERE igt.id_instrutor = ?
            """);

        List<Object> params = new ArrayList<>();
        params.add(idInstrutor);

        if (dataFiltro != null) {
            sql.append(" AND d.data_disponibilidade = ?");
            params.add(Date.valueOf(dataFiltro));
        }
        if (idUnidadeFiltro != null && idUnidadeFiltro > 0) {
            sql.append(" AND u.id_unidade = ?");
            params.add(idUnidadeFiltro);
        }

        sql.append("""
             GROUP BY d.id_disponibilidade, d.data_disponibilidade, d.hora_inicio, d.hora_fim,
                      d.total_vagas, u.id_unidade, u.nome_unidade, p.id_produto, p.nome_produto,
                      t.id_turma, t.nome_turma
             ORDER BY d.data_disponibilidade DESC, d.hora_inicio ASC
            """);

        List<DisponibilidadeDetalhe> lista = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    lista.add(new DisponibilidadeDetalhe(
                            rs.getInt("id_disponibilidade"),
                            rs.getDate("data_disponibilidade").toLocalDate(),
                            rs.getTime("hora_inicio").toLocalTime(),
                            rs.getTime("hora_fim").toLocalTime(),
                            rs.getInt("total_vagas"),
                            rs.getInt("vagas_ocupadas"),
                            rs.getInt("id_unidade"),
                            rs.getString("nome_unidade"),
                            rs.getInt("id_produto"),
                            rs.getString("nome_produto"),
                            rs.getInt("id_turma"),
                            rs.getString("nome_turma")
                    ));
                }
            }
        }
        return lista;
    }

    public List<Agendamento> listarModelosInscritos(int idDisponibilidade) throws SQLException {
        String sql = """
            SELECT a.id_agendamento,
                   a.data_hora_agendamento,
                   a.situacao,
                   u.nome_usuario AS nome_modelo,
                   m.telefone,
                   u.email
            FROM agendamento a
            INNER JOIN modelo m ON m.id_modelo = a.id_modelo
            INNER JOIN usuario u ON u.id_usuario = m.id_usuario
            WHERE a.id_disponibilidade = ?
            ORDER BY u.nome_usuario ASC
            """;

        List<Agendamento> inscritos = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idDisponibilidade);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Modelo modelo = new Modelo(
                            rs.getString("nome_modelo"),
                            rs.getString("telefone"),
                            rs.getString("email"),
                            null
                    );
                    SituacaoAgendamento situacao = SituacaoAgendamento.fromSituacao(rs.getString("situacao"));
                    inscritos.add(new Agendamento(
                            rs.getInt("id_agendamento"),
                            rs.getTimestamp("data_hora_agendamento").toLocalDateTime(),
                            situacao,
                            modelo,
                            null
                    ));
                }
            }
        }
        return inscritos;
    }

    public int contarAgendamentosVinculados(int idDisponibilidade) throws SQLException {
        String sql = "SELECT COUNT(*) FROM agendamento WHERE id_disponibilidade = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idDisponibilidade);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public int contarAgendamentosAtivos(int idDisponibilidade) throws SQLException {
        String sql = """
            SELECT COUNT(*)
            FROM agendamento
            WHERE id_disponibilidade = ?
              AND situacao NOT IN ('Cancelado', 'Não Compareceu')
            """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idDisponibilidade);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public void atualizar(int idDisponibilidade, Disponibilidade disp) throws SQLException {
        int idUnidade = disp.getProdutoUnidade().getUnidade().getId();
        int idProduto = disp.getProdutoUnidade().getProduto().getId();
        int idInstrutorTurma = disp.getInstrutorTurma().getId_instrutor_turma();

        try (Connection conn = DatabaseConnection.getConnection()) {
            int idProdutoUnidade = buscarProdutoUnidade(conn, idUnidade, idProduto);
            String sql = """
                UPDATE disponibilidade
                SET data_disponibilidade = ?,
                    hora_inicio = ?,
                    hora_fim = ?,
                    total_vagas = ?,
                    id_produto_unidade = ?,
                    id_instrutor_turma = ?
                WHERE id_disponibilidade = ?
                """;
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setDate(1, Date.valueOf(disp.getData_disponibilidade()));
                stmt.setTime(2, Time.valueOf(disp.getHora_inicio()));
                stmt.setTime(3, Time.valueOf(disp.getHora_fim()));
                stmt.setInt(4, disp.getTotal_vagas());
                stmt.setInt(5, idProdutoUnidade);
                stmt.setInt(6, idInstrutorTurma);
                stmt.setInt(7, idDisponibilidade);
                stmt.executeUpdate();
            }
            AgendamentoRepository.limparCacheCombos();
        }
    }

    public void excluir(int idDisponibilidade) throws SQLException {
        String sql = "DELETE FROM disponibilidade WHERE id_disponibilidade = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idDisponibilidade);
            stmt.executeUpdate();
            AgendamentoRepository.limparCacheCombos();
        }
    }
}