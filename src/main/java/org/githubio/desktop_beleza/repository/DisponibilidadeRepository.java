package org.githubio.desktop_beleza.repository;

import org.githubio.desktop_beleza.config.DatabaseConnection;
import org.githubio.desktop_beleza.model.Disponibilidade;
import org.githubio.desktop_beleza.model.Produto;
import org.githubio.desktop_beleza.model.Turma;
import org.githubio.desktop_beleza.model.Unidade;
import org.githubio.desktop_beleza.model.dao.AgendaDAO;
import org.githubio.desktop_beleza.model.enums.Turno;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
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

    public List<Produto> listarTodosServicos() throws SQLException {
        String sql = "SELECT id_produto, nome_produto, descricao FROM produto ORDER BY nome_produto";
        List<Produto> servicos = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                servicos.add(new Produto(
                        rs.getInt("id_produto"),
                        rs.getString("nome_produto"),
                        rs.getString("descricao")
                ));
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
     * Disponibiliza o serviço na unidade/turma.
     *
     * @return true se criou um novo registro; false se somou vagas em um horário já existente.
     */
    public boolean disponibilizar(Disponibilidade disponibilidade, int idTurma) throws SQLException {
        int idUnidade = disponibilidade.getProdutoUnidade().getUnidade().getId();
        int idProduto = disponibilidade.getProdutoUnidade().getProduto().getId();

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int idProdutoUnidade = buscarOuCriarProdutoUnidade(conn, idUnidade, idProduto);
                boolean criada = inserirOuSomarVagas(
                        conn,
                        idProdutoUnidade,
                        idTurma,
                        disponibilidade.getData_disponibilidade(),
                        disponibilidade.getHora_inicio(),
                        disponibilidade.getHora_fim(),
                        disponibilidade.getTotal_vagas()
                );
                conn.commit();
                AgendaDAO.limparCacheCombos();
                return criada;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    private int buscarOuCriarProdutoUnidade(Connection conn, int idUnidade, int idProduto) throws SQLException {
        String buscar = "SELECT id_produto_unidade FROM produto_unidade WHERE id_unidade = ? AND id_produto = ? LIMIT 1";
        try (PreparedStatement stmt = conn.prepareStatement(buscar)) {
            stmt.setInt(1, idUnidade);
            stmt.setInt(2, idProduto);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }

        String inserir = "INSERT INTO produto_unidade (id_unidade, id_produto) VALUES (?, ?)";
        try (PreparedStatement stmt = conn.prepareStatement(inserir, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, idUnidade);
            stmt.setInt(2, idProduto);
            stmt.executeUpdate();
            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new SQLException("Não foi possível vincular o serviço à unidade.");
    }

    private boolean inserirOuSomarVagas(Connection conn, int idProdutoUnidade, int idTurma, LocalDate data,
                                        LocalTime inicio, LocalTime fim, int vagas) throws SQLException {
        String buscar = """
                SELECT id_disponibilidade
                FROM disponibilidade
                WHERE data_disponibilidade = ?
                  AND hora_inicio = ?
                  AND id_produto_unidade = ?
                  AND id_turma = ?
                ORDER BY id_disponibilidade
                LIMIT 1
                """;
        try (PreparedStatement stmt = conn.prepareStatement(buscar)) {
            stmt.setDate(1, Date.valueOf(data));
            stmt.setTime(2, Time.valueOf(inicio));
            stmt.setInt(3, idProdutoUnidade);
            stmt.setInt(4, idTurma);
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
                    (total_vagas, hora_fim, data_disponibilidade, hora_inicio, id_produto_unidade, id_turma)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement stmt = conn.prepareStatement(inserir)) {
            stmt.setInt(1, vagas);
            stmt.setTime(2, Time.valueOf(fim));
            stmt.setDate(3, Date.valueOf(data));
            stmt.setTime(4, Time.valueOf(inicio));
            stmt.setInt(5, idProdutoUnidade);
            stmt.setInt(6, idTurma);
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
}