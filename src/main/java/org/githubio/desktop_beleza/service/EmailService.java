package org.githubio.desktop_beleza.service;

import io.github.cdimascio.dotenv.Dotenv;
import jakarta.mail.*;
import jakarta.mail.Session.*;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import java.util.Properties;

public class EmailService {
    private final String remetente;
    private final String senhaApp;

    public EmailService() {
        Dotenv dotenv = Dotenv.load();
        this.remetente = dotenv.get("GMAIL_USER");
        this.senhaApp = dotenv.get("GMAIL_APP_PASSWORD");

        if (remetente == null || senhaApp == null) {
            throw new IllegalStateException("Falha ao criar serviço de e-mail.");
        }
    }

    public void enviarCodigoRecuperacao(String emailDestino, String codigoOtp) {
        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", "smtp.gmail.com");
        props.put("mail.smtp.port", "587");
        props.put("mail.smtp.ssl.trust", "smtp.gmail.com");

        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(remetente, senhaApp);
            }
        });

        try {
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(remetente, "SENAC Beleza - Suporte"));
            message.setRecipient(Message.RecipientType.TO, new InternetAddress(emailDestino));
            message.setSubject("Código de Recuperação de Senha - SENAC Beleza");

            String corpoHtml = """
                <div style="font-family: Arial, sans-serif; padding: 20px; color: #333;">
                    <h2 style="color: #004a8d;">Recuperação de Senha</h2>
                    <p>Você solicitou a redefinição de senha para o seu acesso ao sistema <strong>SENAC Beleza</strong>.</p>
                    <p>Utilize o código de verificação abaixo para continuar:</p>
                    <div style="background-color: #f7941d; color: #ffffff; font-size: 24px; font-weight: bold; 
                                padding: 15px; text-align: center; border-radius: 8px; width: 200px; letter-spacing: 4px;">
                        %s
                    </div>
                    <p style="margin-top: 20px; font-size: 12px; color: #777;">
                        Este código é válido por 10 minutos. Se você não solicitou esta redefinição, ignore este e-mail.
                    </p>
                </div>
                """.formatted(codigoOtp);

            message.setContent(corpoHtml, "text/html; charset=utf-8");

            Transport.send(message);
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Erro ao enviar e-mail: " + e.getMessage(), e);
        }
    }

    public void enviarCredenciaisModelo(String emailDestino, String nomeModelo, String senhaGerada) {
        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", "smtp.gmail.com");
        props.put("mail.smtp.port", "587");
        props.put("mail.smtp.ssl.trust", "smtp.gmail.com");

        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(remetente, senhaApp);
            }
        });

        try {
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(remetente, "SENAC Beleza - Acesso"));
            message.setRecipient(Message.RecipientType.TO, new InternetAddress(emailDestino));
            message.setSubject("Bem-vindo(a) ao SENAC Beleza - Seus Dados de Acesso");

            String corpoHtml = """
                <div style="font-family: Arial, sans-serif; padding: 20px; color: #333;">
                    <h2 style="color: #004a8d;">Cadastro Realizado com Sucesso</h2>
                    <p>Olá, <strong>%s</strong>!</p>
                    <p>Seu cadastro como modelo no sistema <strong>SENAC Beleza</strong> foi concluído.</p>
                    <p>Utilize os dados abaixo para acessar o sistema:</p>
                    <div style="background-color: #f4f6f9; border-left: 4px solid #004a8d; padding: 15px; border-radius: 6px; margin: 16px 0;">
                        <p style="margin: 4px 0;"><strong>E-mail:</strong> %s</p>
                        <p style="margin: 4px 0;"><strong>Senha provisória:</strong> <span style="color: #f7941d; font-size: 18px; font-weight: bold;">%s</span></p>
                    </div>
                    <p style="font-size: 12px; color: #777;">
                        Recomendamos alterar sua senha após o primeiro acesso.
                    </p>
                </div>
                """.formatted(nomeModelo, emailDestino, senhaGerada);

            message.setContent(corpoHtml, "text/html; charset=utf-8");
            Transport.send(message);
        } catch (Exception e) {
            throw new RuntimeException("Erro ao enviar e-mail com a senha de acesso: " + e.getMessage(), e);
        }
    }
}
