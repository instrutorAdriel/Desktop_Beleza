package org.githubio.desktop_beleza.repository;

import org.githubio.desktop_beleza.config.DatabaseConnection;
import org.githubio.desktop_beleza.model.Instrutor;
import org.githubio.desktop_beleza.model.InstrutorTurma;
import org.githubio.desktop_beleza.model.Turma;
import org.githubio.desktop_beleza.model.Usuario;
import org.githubio.desktop_beleza.model.enums.Turno;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class InstrutorTurmaRepository {
    public InstrutorTurma buscarVinculoPeloInstrutorETurma(Instrutor instrutor, Turma turma) throws SQLException {
        String sql = """
                SELECT t.id_turma, t.nome_turma, t.turno, t.situacao,
                i.id_instrutor, u.id_usuario, u.nome_usuario, u.email, u.situacao,
                igt.id_instrutor_turma
                FROM instrutor_gerencia_turma igt
                INNER JOIN turma t ON t.id_turma = igt.id_turma
                INNER JOIN instrutor i ON  i.id_instrutor = igt.id_instrutor
                INNER JOIN usuario u ON u.id_usuario = i.id_usuario
                WHERE t.id_turma = ? AND i.id_instrutor = ? AND t.situacao = 'A';
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, turma.getId_turma());
            stmt.setInt(2, instrutor.getId_instrutor());

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    InstrutorTurma instrutorTurma = new InstrutorTurma(
                            rs.getInt("id_instrutor_turma"),
                            instrutor,
                            turma
                    );
                    return instrutorTurma;
                }
                return null;
            }
        }
    }

    public List<Turma> buscarTurmasDoInstrutor(Instrutor instrutor) throws SQLException {
        String sql = """
            SELECT t.id_turma, t.nome_turma, t.turno, t.situacao
            FROM turma t
            INNER JOIN instrutor_gerencia_turma igt ON igt.id_turma = t.id_turma
            WHERE igt.id_instrutor = ?
              AND t.situacao = 'A'
            ORDER BY t.nome_turma
            """;

        List<Turma> turmas = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, instrutor.getId_instrutor());
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Turma turma = new Turma();
                    turma.setId_turma(rs.getInt("id_turma"));
                    turma.setNome_turma(rs.getString("nome_turma"));
                    String turnoStr = rs.getString("turno");
                    if (turnoStr != null) {
                        for (Turno t : Turno.values()) {
                            if (t.getNome().equalsIgnoreCase(turnoStr) || t.name().equalsIgnoreCase(turnoStr)) {
                                turma.setTurno(t);
                                break;
                            }
                        }
                    }
                    String sit = rs.getString("situacao");
                    turma.setSituacao(sit != null && !sit.isEmpty() ? sit.charAt(0) : 'A');
                    turmas.add(turma);
                }
            }
        }
        return turmas;
    }
}
