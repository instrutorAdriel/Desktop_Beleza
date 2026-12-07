package org.githubio.desktop_beleza.repository;

import org.githubio.desktop_beleza.config.DatabaseConnection;
import org.githubio.desktop_beleza.model.Modelo;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ModeloRepository {

    public List<Modelo> listarTodos() throws SQLException {
        String sql = """
                SELECT m.id_modelo, m.telefone, u.nome_usuario, u.email, m.data_nascimento
                FROM modelo m
                INNER JOIN usuario u ON u.id_usuario = m.id_usuario
                ORDER BY u.nome_usuario
                """;
        List<Modelo> lista = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Date dataSql = rs.getDate("data_nascimento");
                lista.add(new Modelo(
                        rs.getInt("id_modelo"),
                        rs.getString("nome_usuario"),
                        rs.getString("telefone"),
                        rs.getString("email"),
                        dataSql != null ? dataSql.toLocalDate() : null
                ));
            }
        }
        return lista;
    }

    public List<Modelo> buscarPorNomeOuEmail(String termo) throws SQLException {
        String sql = """
                SELECT m.id_modelo, m.telefone, u.nome_usuario, u.email, m.data_nascimento
                FROM modelo m
                INNER JOIN usuario u ON u.id_usuario = m.id_usuario
                WHERE LOWER(u.nome_usuario) LIKE LOWER(?)
                   OR LOWER(u.email) LIKE LOWER(?)
                ORDER BY u.nome_usuario
                """;
        List<Modelo> lista = new ArrayList<>();
        String filtro = "%" + termo + "%";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, filtro);
            stmt.setString(2, filtro);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Date dataSql = rs.getDate("data_nascimento");
                    lista.add(new Modelo(
                            rs.getInt("id_modelo"),
                            rs.getString("nome_usuario"),
                            rs.getString("telefone"),
                            rs.getString("email"),
                            dataSql != null ? dataSql.toLocalDate() : null
                    ));
                }
            }
        }
        return lista;
    }

    public boolean existeModeloComEmail(String email, Integer idModeloIgnorar) throws SQLException {
        String sql = idModeloIgnorar == null
                ? """
                  SELECT 1 FROM modelo m
                  INNER JOIN usuario u ON u.id_usuario = m.id_usuario
                  WHERE LOWER(u.email) = LOWER(?) LIMIT 1
                  """
                : """
                  SELECT 1 FROM modelo m
                  INNER JOIN usuario u ON u.id_usuario = m.id_usuario
                  WHERE LOWER(u.email) = LOWER(?) AND m.id_modelo <> ? LIMIT 1
                  """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email);
            if (idModeloIgnorar != null) {
                stmt.setInt(2, idModeloIgnorar);
            }
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean possuiAgendamentos(int idModelo) throws SQLException {
        String sql = "SELECT 1 FROM agendamento WHERE id_modelo = ? LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idModelo);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void cadastrar(Modelo modelo, String senhaHash) throws SQLException {
        String buscarUsuario = "SELECT id_usuario FROM usuario WHERE LOWER(email) = LOWER(?) ORDER BY id_usuario LIMIT 1";
        String inserirUsuario = "INSERT INTO usuario (email, nome_usuario, senha, situacao) VALUES (?, ?, ?, 'A')";
        String atualizarUsuario = "UPDATE usuario SET nome_usuario = ?, senha = ? WHERE id_usuario = ?";
        String inserirModelo = "INSERT INTO modelo (telefone, data_nascimento, id_usuario) VALUES (?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Integer idUsuario = null;
                try (PreparedStatement stmtBusca = conn.prepareStatement(buscarUsuario)) {
                    stmtBusca.setString(1, modelo.getEmail());
                    try (ResultSet rs = stmtBusca.executeQuery()) {
                        if (rs.next()) {
                            idUsuario = rs.getInt("id_usuario");
                        }
                    }
                }

                if (idUsuario == null) {
                    try (PreparedStatement stmtUsuario = conn.prepareStatement(inserirUsuario, Statement.RETURN_GENERATED_KEYS)) {
                        stmtUsuario.setString(1, modelo.getEmail());
                        stmtUsuario.setString(2, modelo.getNome());
                        stmtUsuario.setString(3, senhaHash);
                        stmtUsuario.executeUpdate();

                        try (ResultSet rs = stmtUsuario.getGeneratedKeys()) {
                            if (!rs.next()) {
                                throw new SQLException("Não foi possível obter o ID do usuário.");
                            }
                            idUsuario = rs.getInt(1);
                        }
                    }
                } else {
                    try (PreparedStatement stmtAtualiza = conn.prepareStatement(atualizarUsuario)) {
                        stmtAtualiza.setString(1, modelo.getNome());
                        stmtAtualiza.setString(2, senhaHash);
                        stmtAtualiza.setInt(3, idUsuario);
                        stmtAtualiza.executeUpdate();
                    }
                }

                try (PreparedStatement stmtModelo = conn.prepareStatement(inserirModelo, Statement.RETURN_GENERATED_KEYS)) {
                    stmtModelo.setString(1, modelo.getTelefone());
                    stmtModelo.setDate(2, Date.valueOf(modelo.getData_nascimento()));
                    stmtModelo.setInt(3, idUsuario);
                    stmtModelo.executeUpdate();

                    try (ResultSet rs = stmtModelo.getGeneratedKeys()) {
                        if (rs.next()) {
                            modelo.setId(rs.getInt(1));
                        }
                    }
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

    public void atualizar(Modelo modelo) throws SQLException {
        String buscarUsuario = "SELECT id_usuario FROM modelo WHERE id_modelo = ?";
        String atualizarUsuario = "UPDATE usuario SET nome_usuario = ?, email = ? WHERE id_usuario = ?";
        String atualizarModelo = "UPDATE modelo SET telefone = ?, data_nascimento = ? WHERE id_modelo = ?";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int idUsuario;
                try (PreparedStatement stmtBusca = conn.prepareStatement(buscarUsuario)) {
                    stmtBusca.setInt(1, modelo.getId());
                    try (ResultSet rs = stmtBusca.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Modelo não encontrado no banco de dados.");
                        }
                        idUsuario = rs.getInt("id_usuario");
                    }
                }

                try (PreparedStatement stmtUsuario = conn.prepareStatement(atualizarUsuario);
                     PreparedStatement stmtModelo = conn.prepareStatement(atualizarModelo)) {
                    stmtUsuario.setString(1, modelo.getNome());
                    stmtUsuario.setString(2, modelo.getEmail());
                    stmtUsuario.setInt(3, idUsuario);
                    stmtUsuario.executeUpdate();

                    stmtModelo.setString(1, modelo.getTelefone());
                    stmtModelo.setDate(2, Date.valueOf(modelo.getData_nascimento()));
                    stmtModelo.setInt(3, modelo.getId());
                    stmtModelo.executeUpdate();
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

    public void excluir(int idModelo) throws SQLException {
        String buscarUsuario = "SELECT id_usuario FROM modelo WHERE id_modelo = ?";
        String excluirModelo = "DELETE FROM modelo WHERE id_modelo = ?";
        String excluirUsuario = """
                DELETE FROM usuario
                WHERE id_usuario = ?
                  AND NOT EXISTS (SELECT 1 FROM instrutor WHERE instrutor.id_usuario = usuario.id_usuario)
                """;

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int idUsuario;
                try (PreparedStatement stmtBusca = conn.prepareStatement(buscarUsuario)) {
                    stmtBusca.setInt(1, idModelo);
                    try (ResultSet rs = stmtBusca.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Modelo não encontrado.");
                        }
                        idUsuario = rs.getInt("id_usuario");
                    }
                }

                try (PreparedStatement stmtModelo = conn.prepareStatement(excluirModelo)) {
                    stmtModelo.setInt(1, idModelo);
                    stmtModelo.executeUpdate();
                }

                try (PreparedStatement stmtUsuario = conn.prepareStatement(excluirUsuario)) {
                    stmtUsuario.setInt(1, idUsuario);
                    stmtUsuario.executeUpdate();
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
}