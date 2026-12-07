package org.githubio.desktop_beleza.repository;

import org.githubio.desktop_beleza.config.DatabaseConnection;
import org.githubio.desktop_beleza.model.Instrutor;
import org.githubio.desktop_beleza.model.Turma;
import org.githubio.desktop_beleza.model.Usuario;
import org.githubio.desktop_beleza.model.enums.Turno;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class TurmaRepository {

    public List<Turma> listarTodas() throws SQLException {
        String sql = """
                SELECT t.id_turma,
                       t.nome_turma,
                       t.turno,
                       t.situacao,
                       i.id_instrutor,
                       u.id_usuario,
                       u.nome_usuario,
                       u.email
                FROM instrutor_gerencia_turma igt
                INNER JOIN turma t ON t.id_turma = igt.id_turma
                INNER JOIN instrutor i ON i.id_instrutor = igt.id_instrutor
                INNER JOIN usuario u ON u.id_usuario = i.id_usuario
                ORDER BY t.nome_turma
                """;
        return executarConsulta(sql, null);
    }

    public List<Turma> buscarPorNome(String nomeTurma) throws SQLException {
        String sql = """
                SELECT t.id_turma,
                       t.nome_turma,
                       t.turno,
                       t.situacao,
                       i.id_instrutor,
                       u.id_usuario,
                       u.nome_usuario,
                       u.email
                FROM instrutor_gerencia_turma igt
                INNER JOIN turma t ON t.id_turma = igt.id_turma
                INNER JOIN instrutor i ON i.id_instrutor = igt.id_instrutor
                INNER JOIN usuario u ON u.id_usuario = i.id_usuario
                WHERE LOWER(t.nome_turma) LIKE LOWER(?)
                ORDER BY t.nome_turma
                """;
        return executarConsulta(sql, "%" + nomeTurma + "%");
    }

    public boolean existeNomeTurma(String nomeTurma, Integer idIgnorar) throws SQLException {
        String sql = idIgnorar == null
                ? "SELECT 1 FROM turma WHERE LOWER(nome_turma) = LOWER(?) LIMIT 1"
                : "SELECT 1 FROM turma WHERE LOWER(nome_turma) = LOWER(?) AND id_turma <> ? LIMIT 1";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, nomeTurma);
            if (idIgnorar != null) {
                stmt.setInt(2, idIgnorar);
            }
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void salvar(Turma turma) throws SQLException {
        String sqlTurma = "INSERT INTO turma (nome_turma, turno, situacao) VALUES (?, ?, ?)";
        String sqlVinculo = "INSERT INTO instrutor_gerencia_turma (id_turma, id_instrutor, id_usuario) VALUES (?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int idTurmaGerado;
                try (PreparedStatement stmtT = conn.prepareStatement(sqlTurma, Statement.RETURN_GENERATED_KEYS)) {
                    stmtT.setString(1, turma.getNome_turma());
                    stmtT.setString(2, turma.getTurno().getNome());
                    stmtT.setString(3, String.valueOf(turma.getSituacao()));
                    stmtT.executeUpdate();

                    try (ResultSet rs = stmtT.getGeneratedKeys()) {
                        if (!rs.next()) {
                            throw new SQLException("Falha ao obter o ID da turma cadastrada.");
                        }
                        idTurmaGerado = rs.getInt(1);
                        turma.setId_turma(idTurmaGerado);
                    }
                }

                try (PreparedStatement stmtV = conn.prepareStatement(sqlVinculo)) {
                    stmtV.setInt(1, idTurmaGerado);
                    stmtV.setInt(2, turma.getInstrutor().getId_instrutor());
                    stmtV.setInt(3, turma.getInstrutor().getUsuario().getId_usuario());
                    stmtV.executeUpdate();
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

    public void atualizar(Turma turma) throws SQLException {
        String sqlTurma = "UPDATE turma SET nome_turma = ?, turno = ?, situacao = ? WHERE id_turma = ?";
        String sqlVinculo = """
                UPDATE instrutor_gerencia_turma
                SET id_instrutor = ?, id_usuario = ?
                WHERE id_turma = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement stmtT = conn.prepareStatement(sqlTurma);
                 PreparedStatement stmtV = conn.prepareStatement(sqlVinculo)) {

                stmtT.setString(1, turma.getNome_turma());
                stmtT.setString(2, turma.getTurno().getNome());
                stmtT.setString(3, String.valueOf(turma.getSituacao()));
                stmtT.setInt(4, turma.getId_turma());
                stmtT.executeUpdate();

                stmtV.setInt(1, turma.getInstrutor().getId_instrutor());
                stmtV.setInt(2, turma.getInstrutor().getUsuario().getId_usuario());
                stmtV.setInt(3, turma.getId_turma());
                stmtV.executeUpdate();

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void excluir(int idTurma) throws SQLException {
        String sqlVinculo = "DELETE FROM instrutor_gerencia_turma WHERE id_turma = ?";
        String sqlTurma = "DELETE FROM turma WHERE id_turma = ?";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement stmtV = conn.prepareStatement(sqlVinculo);
                 PreparedStatement stmtT = conn.prepareStatement(sqlTurma)) {

                stmtV.setInt(1, idTurma);
                stmtV.executeUpdate();

                stmtT.setInt(1, idTurma);
                stmtT.executeUpdate();

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public List<Instrutor> listarInstrutores() throws SQLException {
        List<Instrutor> instrutores = new ArrayList<>();
        String sql = """
                SELECT i.id_instrutor,
                       u.id_usuario,
                       u.nome_usuario,
                       u.email,
                       u.situacao
                FROM instrutor i
                INNER JOIN usuario u ON u.id_usuario = i.id_usuario
                WHERE u.situacao = 'A'
                ORDER BY u.email
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Usuario usuario = new Usuario();
                usuario.setId_usuario(rs.getInt("id_usuario"));
                usuario.setNome_usuario(rs.getString("nome_usuario"));
                usuario.setEmail(rs.getString("email"));
                usuario.setSituacao(rs.getString("situacao").charAt(0));

                instrutores.add(new Instrutor(rs.getInt("id_instrutor"), usuario));
            }
        }
        return instrutores;
    }

    private List<Turma> executarConsulta(String sql, String parametro) throws SQLException {
        List<Turma> turmas = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (parametro != null) {
                stmt.setString(1, parametro);
            }

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Usuario usuario = new Usuario();
                    usuario.setId_usuario(rs.getInt("id_usuario"));
                    usuario.setNome_usuario(rs.getString("nome_usuario"));
                    usuario.setEmail(rs.getString("email"));

                    Instrutor instrutor = new Instrutor(rs.getInt("id_instrutor"), usuario);

                    Turma turma = new Turma(
                            rs.getInt("id_turma"),
                            rs.getString("nome_turma"),
                            instrutor,
                            converterTurno(rs.getString("turno")),
                            rs.getString("situacao").charAt(0)
                    );
                    turmas.add(turma);
                }
            }
        }
        return turmas;
    }

    private Turno converterTurno(String valorBanco) {
        if (valorBanco == null) return null;
        for (Turno t : Turno.values()) {
            if (t.getNome().equalsIgnoreCase(valorBanco) || t.name().equalsIgnoreCase(valorBanco)) {
                return t;
            }
        }
        throw new IllegalArgumentException("Turno inválido encontrado no banco: " + valorBanco);
    }
}