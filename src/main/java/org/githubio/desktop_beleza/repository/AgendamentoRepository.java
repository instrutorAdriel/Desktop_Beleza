package org.githubio.desktop_beleza.repository;

import org.githubio.desktop_beleza.config.DatabaseConnection;
import org.githubio.desktop_beleza.model.Agendamento;
import org.githubio.desktop_beleza.model.Modelo;
import org.githubio.desktop_beleza.model.Produto;
import org.githubio.desktop_beleza.model.Unidade;
import org.githubio.desktop_beleza.model.enums.SituacaoAgendamento;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class AgendamentoRepository {

    private static List<Produto> cacheProdutos = null;
    private static List<Modelo> cacheModelos = null;
    private static List<Unidade> cacheUnidades = null;

    public static void limparCacheCombos() {
        cacheProdutos = null;
        cacheModelos = null;
        cacheUnidades = null;
    }

    public List<Produto> listarProdutos() throws SQLException {
        if (cacheProdutos != null && !cacheProdutos.isEmpty()) {
            return cacheProdutos;
        }
        List<Produto> lista = new ArrayList<>();
        String sql = "SELECT id_produto, nome_produto, descricao, imagem_anexo FROM produto ORDER BY nome_produto ASC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                lista.add(new Produto(
                        rs.getInt("id_produto"),
                        rs.getString("nome_produto"),
                        rs.getString("descricao"),
                        rs.getString("imagem_anexo")
                ));
            }
            cacheProdutos = lista;
        }
        return lista;
    }

    public List<Produto> listarProdutosPorUnidade(String nomeUnidade) throws SQLException {
        List<Produto> lista = new ArrayList<>();
        String sql = """
                SELECT DISTINCT p.id_produto, p.nome_produto, p.descricao, p.imagem_anexo
                FROM produto_unidade pu
                INNER JOIN produto p ON p.id_produto = pu.id_produto
                INNER JOIN unidade u ON u.id_unidade = pu.id_unidade
                WHERE u.nome_unidade = ?
                  AND u.situacao = 'A'
                ORDER BY p.nome_produto
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, nomeUnidade);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    lista.add(new Produto(
                            rs.getInt("id_produto"),
                            rs.getString("nome_produto"),
                            rs.getString("descricao"),
                            rs.getString("imagem_anexo")
                    ));
                }
            }
        }
        return lista;
    }

    public List<Modelo> listarModelos() throws SQLException {
        if (cacheModelos != null && !cacheModelos.isEmpty()) {
            return cacheModelos;
        }
        List<Modelo> lista = new ArrayList<>();
        String sql = """
                SELECT u.id_usuario, u.nome_usuario, u.email, m.id_modelo, m.data_nascimento, m.telefone
                FROM modelo m
                INNER JOIN usuario u ON u.id_usuario = m.id_usuario
                ORDER BY u.nome_usuario
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                Date dataNasc = rs.getDate("data_nascimento");
                lista.add(new Modelo(
                        rs.getInt("id_modelo"),
                        rs.getString("nome_usuario"),
                        rs.getString("telefone"),
                        rs.getString("email"),
                        dataNasc != null ? dataNasc.toLocalDate() : null
                ));
            }
            cacheModelos = lista;
        }
        return lista;
    }

    public List<Unidade> listarUnidades() throws SQLException {
        if (cacheUnidades != null && !cacheUnidades.isEmpty()) {
            return cacheUnidades;
        }
        List<Unidade> lista = new ArrayList<>();
        String sql = "SELECT id_unidade, nome_unidade, situacao, endereco FROM unidade WHERE situacao = 'A' ORDER BY nome_unidade";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                lista.add(new Unidade(
                        rs.getInt("id_unidade"),
                        rs.getString("nome_unidade"),
                        rs.getString("endereco"),
                        rs.getString("situacao")
                ));
            }
            cacheUnidades = lista;
        }
        return lista;
    }

    public void cadastrarAgendamento(LocalDate data, LocalTime horario, String nomeModelo,
                                     String nomeServico, String nomeUnidade, String emailInstrutor) throws SQLException {
        String inserirAgendamento = """
                INSERT INTO agendamento
                    (data_hora_agendamento, situacao, observacao, id_disponibilidade, id_modelo)
                VALUES (?, ?, NULL, ?, ?)
                """;

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int idModelo = buscarIdModelo(conn, nomeModelo);
                int idProduto = buscarIdProduto(conn, nomeServico);
                int idUnidade = buscarIdUnidade(conn, nomeUnidade);
                int idProdutoUnidade = buscarProdutoUnidade(conn, idUnidade, idProduto);
                int idInstrutorTurma = buscarIdInstrutorTurmaPorEmail(conn, emailInstrutor);
                int idDisponibilidade = buscarOuCriarDisponibilidade(
                        conn, data, horario, idProdutoUnidade, idInstrutorTurma
                );

                try (PreparedStatement stmt = conn.prepareStatement(inserirAgendamento)) {
                    stmt.setTimestamp(1, Timestamp.valueOf(LocalDateTime.of(data, horario)));
                    stmt.setString(2, SituacaoAgendamento.CONFIRMADO.getSituacao());
                    stmt.setInt(3, idDisponibilidade);
                    stmt.setInt(4, idModelo);
                    stmt.executeUpdate();
                }

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public List<Agendamento> buscarAgendamentos(LocalDate data, String unidade, String servico) throws SQLException {
        return consultarAgendamentos(data, unidade, servico, false);
    }

    public List<Agendamento> buscarHistorico(LocalDate data, String unidade, String servico) throws SQLException {
        return consultarAgendamentos(data, unidade, servico, true);
    }

    private List<Agendamento> consultarAgendamentos(LocalDate data, String unidade, String servico,
                                                    boolean historico) throws SQLException {
        StringBuilder sql = new StringBuilder("""
                SELECT a.id_agendamento,
                       DATE_FORMAT(a.data_hora_agendamento, '%Y-%m-%d') AS data_agendamento,
                       DATE_FORMAT(a.data_hora_agendamento, '%H:%i:%s') AS horario_agendamento,
                       a.situacao,
                       um.nome_usuario AS nome_modelo,
                       p.nome_produto  AS nome_servico
                FROM agendamento a
                INNER JOIN modelo m ON m.id_modelo = a.id_modelo
                INNER JOIN usuario um ON um.id_usuario = m.id_usuario
                INNER JOIN disponibilidade d ON d.id_disponibilidade = a.id_disponibilidade
                INNER JOIN produto_unidade pu ON pu.id_produto_unidade = d.id_produto_unidade
                INNER JOIN produto p ON p.id_produto = pu.id_produto
                INNER JOIN unidade un ON un.id_unidade = pu.id_unidade
                WHERE 1 = 1
                """);

        List<Object> params = new ArrayList<>();
        LocalDate hoje = LocalDate.now();

        if (historico) {
            sql.append(" AND a.data_hora_agendamento < ?");
            params.add(Timestamp.valueOf(hoje.atStartOfDay()));
        } else {
            sql.append(" AND a.data_hora_agendamento >= ?");
            params.add(Timestamp.valueOf(hoje.atStartOfDay()));
        }

        if (data != null) {
            sql.append(" AND a.data_hora_agendamento >= ? AND a.data_hora_agendamento < ?");
            params.add(Timestamp.valueOf(data.atStartOfDay()));
            params.add(Timestamp.valueOf(data.plusDays(1).atStartOfDay()));
        }
        if (unidade != null && !unidade.isBlank()) {
            sql.append(" AND un.nome_unidade = ?");
            params.add(unidade);
        }
        if (servico != null && !servico.isBlank()) {
            sql.append(" AND p.nome_produto = ?");
            params.add(servico);
        }

        sql.append(historico
                ? " ORDER BY a.data_hora_agendamento DESC"
                : " ORDER BY a.data_hora_agendamento ASC");

        List<Agendamento> lista = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Produto produto = new Produto(rs.getString("nome_servico"), null, null);
                    Modelo modelo = new Modelo(rs.getString("nome_modelo"), null, null, null);
                    SituacaoAgendamento situacao = SituacaoAgendamento.fromSituacao(rs.getString("situacao"));
                    lista.add(new Agendamento(
                            rs.getInt("id_agendamento"),
                            rs.getDate("data_agendamento").toLocalDate(),
                            rs.getTime("horario_agendamento").toLocalTime(),
                            situacao,
                            modelo,
                            produto
                    ));
                }
            }
        }
        return lista;
    }

    public void editarAgendamento(Agendamento agendamento) throws SQLException {
        String buscarContexto = """
                SELECT pu.id_unidade, d.id_instrutor_turma
                FROM agendamento a
                INNER JOIN disponibilidade d ON d.id_disponibilidade = a.id_disponibilidade
                INNER JOIN produto_unidade pu ON pu.id_produto_unidade = d.id_produto_unidade
                WHERE a.id_agendamento = ?
                """;
        String atualizar = """
                UPDATE agendamento
                SET data_hora_agendamento = ?, id_disponibilidade = ?, id_modelo = ?
                WHERE id_agendamento = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int idUnidade;
                int idInstrutorTurma;
                try (PreparedStatement stmtContexto = conn.prepareStatement(buscarContexto)) {
                    stmtContexto.setInt(1, agendamento.getId());
                    try (ResultSet rs = stmtContexto.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Agendamento não encontrado.");
                        }
                        idUnidade = rs.getInt("id_unidade");
                        idInstrutorTurma = rs.getInt("id_instrutor_turma");
                    }
                }

                int idModelo = buscarIdModelo(conn, agendamento.getModelo().getNome());
                int idProduto = buscarIdProduto(conn, agendamento.getProduto().getNome());
                int idProdutoUnidade = buscarProdutoUnidade(conn, idUnidade, idProduto);
                LocalDateTime dataHora = agendamento.getData_hora_agendamento();
                int idDisponibilidade = buscarOuCriarDisponibilidade(
                        conn, dataHora.toLocalDate(), dataHora.toLocalTime(), idProdutoUnidade, idInstrutorTurma
                );

                try (PreparedStatement stmt = conn.prepareStatement(atualizar)) {
                    stmt.setTimestamp(1, Timestamp.valueOf(dataHora));
                    stmt.setInt(2, idDisponibilidade);
                    stmt.setInt(3, idModelo);
                    stmt.setInt(4, agendamento.getId());
                    stmt.executeUpdate();
                }

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void atualizarStatus(int idAgendamento, SituacaoAgendamento novaSituacao) throws SQLException {
        String sql = "UPDATE agendamento SET situacao = ? WHERE id_agendamento = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, novaSituacao.getSituacao());
            stmt.setInt(2, idAgendamento);
            stmt.executeUpdate();
        }
    }

    public void excluirAgendamento(int idAgendamento) throws SQLException {
        String sql = "DELETE FROM agendamento WHERE id_agendamento = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idAgendamento);
            stmt.executeUpdate();
        }
    }

    public int contarPraticasDoMes(String emailInstrutor) throws SQLException {
        String sql = """
                SELECT COUNT(*)
                FROM agendamento a
                INNER JOIN disponibilidade d ON d.id_disponibilidade = a.id_disponibilidade
                INNER JOIN instrutor_gerencia_turma igt ON igt.id_instrutor_turma = d.id_instrutor_turma
                INNER JOIN instrutor i ON i.id_instrutor = igt.id_instrutor
                INNER JOIN usuario u_inst ON u_inst.id_usuario = i.id_usuario
                WHERE u_inst.email = ?
                  AND a.data_hora_agendamento >= ?
                  AND a.data_hora_agendamento < ?
                """;
        LocalDate inicio = LocalDate.now().withDayOfMonth(1);
        return executarContagem(
                sql,
                emailInstrutor,
                Timestamp.valueOf(inicio.atStartOfDay()),
                Timestamp.valueOf(inicio.plusMonths(1).atStartOfDay())
        );
    }

    public int calcularPercentualVagasOcupadas(String emailInstrutor) throws SQLException {
        String sql = """
                SELECT COALESCE(SUM(d.total_vagas), 0) AS total_vagas,
                       COALESCE(SUM(LEAST(x.ocupadas, d.total_vagas)), 0) AS vagas_ocupadas
                FROM disponibilidade d
                INNER JOIN (
                    SELECT a.id_disponibilidade, COUNT(*) AS ocupadas
                    FROM agendamento a
                    INNER JOIN disponibilidade d ON d.id_disponibilidade = a.id_disponibilidade
                    INNER JOIN instrutor_gerencia_turma igt ON igt.id_instrutor_turma = d.id_instrutor_turma
                    INNER JOIN instrutor i ON i.id_instrutor = igt.id_instrutor
                    INNER JOIN usuario u_inst ON u_inst.id_usuario = i.id_usuario
                    WHERE u_inst.email = ?
                      AND a.situacao NOT IN (?, ?)
                      AND a.data_hora_agendamento >= ?
                      AND a.data_hora_agendamento < ?
                    GROUP BY a.id_disponibilidade
                ) x ON x.id_disponibilidade = d.id_disponibilidade
                """;
        LocalDate inicio = LocalDate.now().withDayOfMonth(1);

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, emailInstrutor);
            stmt.setString(2, SituacaoAgendamento.CANCELADO.getSituacao());
            stmt.setString(3, SituacaoAgendamento.NAO_COMPARECEU.getSituacao());
            stmt.setTimestamp(4, Timestamp.valueOf(inicio.atStartOfDay()));
            stmt.setTimestamp(5, Timestamp.valueOf(inicio.plusMonths(1).atStartOfDay()));
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    int total = rs.getInt("total_vagas");
                    int ocupadas = rs.getInt("vagas_ocupadas");
                    return total == 0 ? 0 : (int) Math.round(ocupadas * 100.0 / total);
                }
            }
        }
        return 0;
    }

    public int contarTurmasAtivas(String emailInstrutor) throws SQLException {
        String sql = """
                SELECT COUNT(DISTINCT t.id_turma)
                FROM turma t
                INNER JOIN instrutor_gerencia_turma igt ON igt.id_turma = t.id_turma
                INNER JOIN instrutor i ON i.id_instrutor = igt.id_instrutor
                INNER JOIN usuario u_inst ON u_inst.id_usuario = i.id_usuario
                WHERE u_inst.email = ?
                  AND t.situacao = 'A'
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, emailInstrutor);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private int executarContagem(String sql, String email, Timestamp de, Timestamp ate) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email);
            stmt.setTimestamp(2, de);
            stmt.setTimestamp(3, ate);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private int buscarIdInstrutorTurmaPorEmail(Connection conn, String email) throws SQLException {
        String sql = """
                SELECT igt.id_instrutor_turma
                FROM instrutor_gerencia_turma igt
                INNER JOIN instrutor i ON i.id_instrutor = igt.id_instrutor
                INNER JOIN usuario u ON u.id_usuario = i.id_usuario
                INNER JOIN turma t ON t.id_turma = igt.id_turma
                WHERE u.email = ?
                  AND t.situacao = 'A'
                ORDER BY igt.id_instrutor_turma
                LIMIT 1
                """;
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getInt("id_instrutor_turma");
            }
        }
        throw new SQLException("O instrutor logado não possui nenhuma turma ativa vinculada.");
    }

    private int buscarIdModelo(Connection conn, String nomeModelo) throws SQLException {
        String sql = """
                SELECT m.id_modelo
                FROM modelo m
                INNER JOIN usuario u ON u.id_usuario = m.id_usuario
                WHERE u.nome_usuario = ?
                ORDER BY m.id_modelo
                LIMIT 1
                """;
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, nomeModelo);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getInt("id_modelo");
            }
        }
        throw new SQLException("Modelo não encontrado: " + nomeModelo);
    }

    private int buscarIdProduto(Connection conn, String nomeProduto) throws SQLException {
        String sql = "SELECT id_produto FROM produto WHERE nome_produto = ? LIMIT 1";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, nomeProduto);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getInt("id_produto");
            }
        }
        throw new SQLException("Procedimento não encontrado: " + nomeProduto);
    }

    private int buscarIdUnidade(Connection conn, String nomeUnidade) throws SQLException {
        String sql = "SELECT id_unidade FROM unidade WHERE nome_unidade = ? LIMIT 1";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, nomeUnidade);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getInt("id_unidade");
            }
        }
        throw new SQLException("Unidade não encontrada: " + nomeUnidade);
    }

    private int buscarProdutoUnidade(Connection conn, int idUnidade, int idProduto) throws SQLException {
        String buscar = """
                SELECT id_produto_unidade
                FROM produto_unidade
                WHERE id_unidade = ?
                  AND id_produto = ?
                LIMIT 1
                """;
        try (PreparedStatement stmt = conn.prepareStatement(buscar)) {
            stmt.setInt(1, idUnidade);
            stmt.setInt(2, idProduto);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getInt("id_produto_unidade");
            }
        }
        throw new SQLException("Este procedimento não está vinculado à unidade selecionada. Faça o vínculo na tela Unidades.");
    }

    private int buscarOuCriarDisponibilidade(Connection conn, LocalDate data, LocalTime horario,
                                             int idProdutoUnidade, int idInstrutorTurma) throws SQLException {
        String buscar = """
                SELECT id_disponibilidade
                FROM disponibilidade
                WHERE data_disponibilidade = ?
                  AND hora_inicio = ?
                  AND id_produto_unidade = ?
                ORDER BY id_disponibilidade
                LIMIT 1
                """;
        try (PreparedStatement stmt = conn.prepareStatement(buscar)) {
            stmt.setDate(1, Date.valueOf(data));
            stmt.setTime(2, Time.valueOf(horario));
            stmt.setInt(3, idProdutoUnidade);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getInt("id_disponibilidade");
            }
        }

        String inserir = """
                INSERT INTO disponibilidade
                    (total_vagas, hora_fim, data_disponibilidade, hora_inicio, id_produto_unidade, id_instrutor_turma)
                VALUES (1, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement stmt = conn.prepareStatement(inserir, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setTime(1, Time.valueOf(horario.plusHours(1)));
            stmt.setDate(2, Date.valueOf(data));
            stmt.setTime(3, Time.valueOf(horario));
            stmt.setInt(4, idProdutoUnidade);
            stmt.setInt(5, idInstrutorTurma);
            stmt.executeUpdate();
            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
        }

        throw new SQLException("Não foi possível criar a disponibilidade.");
    }
}