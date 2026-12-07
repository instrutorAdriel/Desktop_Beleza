package org.githubio.desktop_beleza.repository;

import org.githubio.desktop_beleza.config.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

public class PasswordResetTokenRepository {

    public void salvarCodigoOtp(int idUsuario, String codigoOtp, LocalDateTime dataExpiracao) throws SQLException {
        inativarTokensDoUsuario(idUsuario);

        String sql = """
                INSERT INTO passwordresettoken (id_usuario, token, data_expiracao)
                VALUES (?, ?, ?)
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idUsuario);
            stmt.setString(2, codigoOtp);
            stmt.setTimestamp(3, Timestamp.valueOf(dataExpiracao));
            stmt.executeUpdate();
        }
    }

    public boolean validarCodigoOtp(int idUsuario, String codigoOtpDigitado) throws SQLException {
        String sql = """
                SELECT 1
                FROM passwordresettoken
                WHERE id_usuario = ?
                  AND token = ?
                  AND data_expiracao > ?
                LIMIT 1
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idUsuario);
            stmt.setString(2, codigoOtpDigitado);
            stmt.setTimestamp(3, Timestamp.valueOf(LocalDateTime.now()));

            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void inativarTokensDoUsuario(int idUsuario) throws SQLException {
        String sql = "DELETE FROM passwordresettoken WHERE id_usuario = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idUsuario);
            stmt.executeUpdate();
        }
    }
}