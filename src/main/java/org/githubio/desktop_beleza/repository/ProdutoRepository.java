package org.githubio.desktop_beleza.repository;

import org.githubio.desktop_beleza.config.DatabaseConnection;
import org.githubio.desktop_beleza.model.Produto;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class ProdutoRepository {

    public List<Produto> listarTodos() throws SQLException {
        String sql = "SELECT id_produto, nome_produto, descricao, imagem_anexo FROM produto ORDER BY nome_produto";
        List<Produto> lista = new ArrayList<>();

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
        }
        return lista;
    }

    public List<Produto> listarPorUnidade(int idUnidade) throws SQLException {
        String sql = """
                SELECT DISTINCT p.id_produto, p.nome_produto, p.descricao, p.imagem_anexo
                FROM produto p
                INNER JOIN produto_unidade pu ON pu.id_produto = p.id_produto
                WHERE pu.id_unidade = ?
                ORDER BY p.nome_produto
                """;
        List<Produto> lista = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idUnidade);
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

    public boolean existeNomeServico(String nome, Integer idIgnorar) throws SQLException {
        String sql = idIgnorar == null
                ? "SELECT 1 FROM produto WHERE LOWER(nome_produto) = LOWER(?) LIMIT 1"
                : "SELECT 1 FROM produto WHERE LOWER(nome_produto) = LOWER(?) AND id_produto <> ? LIMIT 1";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, nome);
            if (idIgnorar != null) {
                stmt.setInt(2, idIgnorar);
            }
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean possuiVinculos(int idProduto) throws SQLException {
        String sql = "SELECT 1 FROM produto_unidade WHERE id_produto = ? LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idProduto);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void inserir(Produto produto) throws SQLException {
        String sql = "INSERT INTO produto (nome_produto, descricao, imagem_anexo) VALUES (?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, produto.getNome());
            stmt.setString(2, produto.getDescricao());
            stmt.setString(3, produto.getImagemAnexo());
            stmt.executeUpdate();

            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    produto.setId(rs.getInt(1));
                }
            }
            AgendamentoRepository.limparCacheCombos();
        }
    }

    public void atualizar(Produto produto) throws SQLException {
        String sql = "UPDATE produto SET nome_produto = ?, descricao = ?, imagem_anexo = ? WHERE id_produto = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, produto.getNome());
            stmt.setString(2, produto.getDescricao());
            stmt.setString(3, produto.getImagemAnexo());
            stmt.setInt(4, produto.getId());
            stmt.executeUpdate();
            AgendamentoRepository.limparCacheCombos();
        }
    }

    public void excluir(int idProduto) throws SQLException {
        String sql = "DELETE FROM produto WHERE id_produto = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idProduto);
            stmt.executeUpdate();
            AgendamentoRepository.limparCacheCombos();
        }
    }
}