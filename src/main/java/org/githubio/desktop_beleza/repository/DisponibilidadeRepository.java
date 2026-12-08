package org.githubio.desktop_beleza.repository;

import org.githubio.desktop_beleza.config.DatabaseConnection;
import org.githubio.desktop_beleza.model.Disponibilidade;
import org.githubio.desktop_beleza.model.Produto;
import org.githubio.desktop_beleza.model.Turma;
import org.githubio.desktop_beleza.model.Unidade;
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
}