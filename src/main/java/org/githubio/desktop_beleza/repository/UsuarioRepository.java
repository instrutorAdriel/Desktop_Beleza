package org.githubio.desktop_beleza.repository;

import org.githubio.desktop_beleza.config.DatabaseConnection;
import org.githubio.desktop_beleza.model.Instrutor;
import org.githubio.desktop_beleza.model.Usuario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class UsuarioRepository {

    public Usuario buscarPorEmail(String email) throws SQLException {
        String sql = """
                SELECT u.id_usuario, u.nome_usuario, u.email, u.senha, u.situacao
                FROM usuario u
                LEFT JOIN instrutor i ON i.id_usuario = u.id_usuario
                WHERE u.email = ?
                ORDER BY (i.id_instrutor IS NULL), u.id_usuario
                LIMIT 1
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                String situacaoStr = rs.getString("situacao");
                char situacao = (situacaoStr != null && !situacaoStr.isEmpty()) ? situacaoStr.charAt(0) : 'A';
                return new Usuario(
                        rs.getInt("id_usuario"),
                        rs.getString("nome_usuario"),
                        rs.getString("email"),
                        rs.getString("senha"),
                        situacao
                );
            }
        }
    }

    public boolean instrutorExistePorEmail(String email) throws SQLException {
        String sql = """
                SELECT 1
                FROM usuario u
                INNER JOIN instrutor i ON i.id_usuario = u.id_usuario
                WHERE u.email = ?
                LIMIT 1
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean possuiRegistroInstrutor(int idUsuario) throws SQLException {
        String sql = "SELECT 1 FROM instrutor WHERE id_usuario = ? LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idUsuario);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void vincularComoInstrutor(int idUsuario) throws SQLException {
        String sql = """
                INSERT INTO instrutor (id_usuario)
                SELECT ? FROM DUAL
                WHERE NOT EXISTS (SELECT 1 FROM instrutor WHERE id_usuario = ?)
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idUsuario);
            stmt.setInt(2, idUsuario);
            stmt.executeUpdate();
        }
    }

    public Instrutor buscarInstrutorPorEmail(String email) throws SQLException {
        String sql = """
                SELECT u.id_usuario, u.nome_usuario, u.email, u.senha, u.situacao, i.id_instrutor
                FROM instrutor i
                INNER JOIN usuario u ON u.id_usuario = i.id_usuario
                WHERE u.email = ?
                LIMIT 1
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                String situacaoStr = rs.getString("situacao");
                char situacao = (situacaoStr != null && !situacaoStr.isEmpty()) ? situacaoStr.charAt(0) : 'A';
                Usuario usuario = new Usuario(
                        rs.getInt("id_usuario"),
                        rs.getString("nome_usuario"),
                        rs.getString("email"),
                        rs.getString("senha"),
                        situacao
                );
                return new Instrutor(rs.getInt("id_instrutor"), usuario);
            }
        }
    }

    public void cadastrarInstrutor(String nome, String email, String senhaHash) throws SQLException {
        String buscarUsuario = "SELECT id_usuario FROM usuario WHERE email = ? ORDER BY id_usuario LIMIT 1";
        String inserirUsuario = "INSERT INTO usuario (email, nome_usuario, senha) VALUES (?, ?, ?)";
        String atualizarUsuario = "UPDATE usuario SET nome_usuario = ?, senha = ? WHERE id_usuario = ?";
        String inserirInstrutor = """
                INSERT INTO instrutor (id_usuario)
                SELECT ? FROM DUAL
                WHERE NOT EXISTS (SELECT 1 FROM instrutor WHERE id_usuario = ?)
                """;

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Integer idUsuario = null;
                try (PreparedStatement stmtBusca = conn.prepareStatement(buscarUsuario)) {
                    stmtBusca.setString(1, email);
                    try (ResultSet rs = stmtBusca.executeQuery()) {
                        if (rs.next()) {
                            idUsuario = rs.getInt("id_usuario");
                        }
                    }
                }

                if (idUsuario == null) {
                    try (PreparedStatement stmtUsuario = conn.prepareStatement(inserirUsuario, Statement.RETURN_GENERATED_KEYS)) {
                        stmtUsuario.setString(1, email);
                        stmtUsuario.setString(2, nome);
                        stmtUsuario.setString(3, senhaHash);
                        stmtUsuario.executeUpdate();
                        try (ResultSet rs = stmtUsuario.getGeneratedKeys()) {
                            if (!rs.next()) {
                                throw new SQLException("Não foi possível obter o id_usuario gerado.");
                            }
                            idUsuario = rs.getInt(1);
                        }
                    }
                } else {
                    try (PreparedStatement stmtAtualiza = conn.prepareStatement(atualizarUsuario)) {
                        stmtAtualiza.setString(1, nome);
                        stmtAtualiza.setString(2, senhaHash);
                        stmtAtualiza.setInt(3, idUsuario);
                        stmtAtualiza.executeUpdate();
                    }
                }

                try (PreparedStatement stmtInstrutor = conn.prepareStatement(inserirInstrutor)) {
                    stmtInstrutor.setInt(1, idUsuario);
                    stmtInstrutor.setInt(2, idUsuario);
                    stmtInstrutor.executeUpdate();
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

    public boolean atualizarSenha(int idUsuario, String senhaHash) throws SQLException {
        String sql = """
                UPDATE usuario u
                INNER JOIN instrutor i ON i.id_usuario = u.id_usuario
                SET u.senha = ?
                WHERE u.id_usuario = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, senhaHash);
            stmt.setInt(2, idUsuario);
            return stmt.executeUpdate() > 0;
        }
    }
}