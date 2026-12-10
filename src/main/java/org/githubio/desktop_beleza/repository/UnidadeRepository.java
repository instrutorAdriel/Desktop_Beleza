package org.githubio.desktop_beleza.repository;

import org.githubio.desktop_beleza.config.DatabaseConnection;
import org.githubio.desktop_beleza.model.Produto;
import org.githubio.desktop_beleza.model.Unidade;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class UnidadeRepository {

    public List<Unidade> listarTodasUnidades() throws SQLException {
        String sql = "SELECT id_unidade, nome_unidade, endereco, situacao FROM unidade ORDER BY nome_unidade";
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

    public List<Produto> listarTodosProdutos() throws SQLException {
        String sql = "SELECT id_produto, nome_produto, descricao, imagem_anexo FROM produto ORDER BY nome_produto";
        List<Produto> produtos = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                produtos.add(new Produto(
                        rs.getInt("id_produto"),
                        rs.getString("nome_produto"),
                        rs.getString("descricao"),
                        rs.getString("imagem_anexo")
                ));
            }
        }

        return produtos;
    }

    public boolean existeNomeUnidade(String nomeUnidade, Integer idIgnorar) throws SQLException {
        String sql = idIgnorar == null
                ? "SELECT 1 FROM unidade WHERE LOWER(nome_unidade) = LOWER(?) LIMIT 1"
                : "SELECT 1 FROM unidade WHERE LOWER(nome_unidade) = LOWER(?) AND id_unidade <> ? LIMIT 1";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, nomeUnidade);
            if (idIgnorar != null) {
                stmt.setInt(2, idIgnorar);
            }
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void inserir(Unidade unidade) throws SQLException {
        String sql = "INSERT INTO unidade (nome_unidade, situacao, endereco) VALUES (?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, unidade.getNome());
            stmt.setString(2, unidade.getSituacao());
            stmt.setString(3, unidade.getEndereco());
            stmt.executeUpdate();

            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    unidade.setId(rs.getInt(1));
                }
            }
        }
    }

    public void atualizar(Unidade unidade) throws SQLException {
        String sql = "UPDATE unidade SET nome_unidade = ?, endereco = ?, situacao = ? WHERE id_unidade = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, unidade.getNome());
            stmt.setString(2, unidade.getEndereco());
            stmt.setString(3, unidade.getSituacao());
            stmt.setInt(4, unidade.getId());
            stmt.executeUpdate();
        }
    }

    public List<Produto> listarServicosVinculados(int idUnidade) throws SQLException {
        String sql = """
                SELECT DISTINCT p.id_produto, p.nome_produto, p.descricao,  p.imagem_anexo
                FROM produto_unidade pu
                INNER JOIN produto p ON p.id_produto = pu.id_produto
                WHERE pu.id_unidade = ?
                ORDER BY p.nome_produto
                """;
        List<Produto> produtos = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idUnidade);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    produtos.add(new Produto(
                            rs.getInt("id_produto"),
                            rs.getString("nome_produto"),
                            rs.getString("descricao"),
                            rs.getString("imagem_anexo")
                    ));
                }
            }
        }
        return produtos;
    }

    public boolean existeVinculoServico(int idUnidade, int idProduto) throws SQLException {
        String sql = "SELECT 1 FROM produto_unidade WHERE id_unidade = ? AND id_produto = ? LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idUnidade);
            stmt.setInt(2, idProduto);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void vincularServico(int idUnidade, int idProduto) throws SQLException {
        String sql = "INSERT INTO produto_unidade (id_unidade, id_produto) VALUES (?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idUnidade);
            stmt.setInt(2, idProduto);
            stmt.executeUpdate();
        }
    }

    public boolean possuiDisponibilidadesVinculadas(int idUnidade, int idProduto) throws SQLException {
        String sql = """
                SELECT 1
                FROM produto_unidade pu
                INNER JOIN disponibilidade d ON d.id_produto_unidade = pu.id_produto_unidade
                WHERE pu.id_unidade = ?
                  AND pu.id_produto = ?
                LIMIT 1
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idUnidade);
            stmt.setInt(2, idProduto);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void desvincularServico(int idUnidade, int idProduto) throws SQLException {
        String sql = "DELETE FROM produto_unidade WHERE id_unidade = ? AND id_produto = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idUnidade);
            stmt.setInt(2, idProduto);
            stmt.executeUpdate();
        }
    }

    public boolean possuiRegistrosVinculados(int idUnidade) throws SQLException {
        String sql = "SELECT 1 FROM produto_unidade WHERE id_unidade = ? LIMIT 1";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idUnidade);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void excluir(int idUnidade) throws SQLException {
        String sql = "DELETE FROM unidade WHERE id_unidade = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idUnidade);
            stmt.executeUpdate();
        }
    }
}