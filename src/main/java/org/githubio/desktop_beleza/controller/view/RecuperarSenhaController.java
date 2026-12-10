package org.githubio.desktop_beleza.controller.view;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import org.githubio.desktop_beleza.MainApplication;
import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.service.EmailService;
import org.githubio.desktop_beleza.service.UsuarioService;
import org.githubio.desktop_beleza.util.AlertaUtil;
import org.githubio.desktop_beleza.util.CampoUtil;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Objects;

public class RecuperarSenhaController {

    @FXML private TextField txtEmail;
    @FXML private Button btnEnviarCodigo;

    @FXML private TextField txtCodigo;
    @FXML private Button btnConfirmarCodigo;
    @FXML private Button btnReenviarCodigo;

    @FXML private PasswordField campoNovaSenha;
    @FXML private TextField campoNovaSenhaVisivel;
    @FXML private Button btnToggleNovaSenha;
    @FXML private ImageView imgOlhoNova;

    @FXML private PasswordField campoConfirmarSenha;
    @FXML private TextField campoConfirmarSenhaVisivel;
    @FXML private Button btnToggleConfirmarSenha;
    @FXML private ImageView imgOlhoConfirmar;

    @FXML private Button btnAlterarSenha;

    @FXML private VBox vboxValidacoes;
    @FXML private Label lblMaiuscula;
    @FXML private Label lblMinuscula;
    @FXML private Label lblNumero;
    @FXML private Label lblEspecial;

    private static String emailEmRecuperacao;
    private static long ultimoEnvioMillis;
    private static final long INTERVALO_REENVIO_MILLIS = 3 * 60 * 1000L;
    private static int idUsuarioEmRecuperacao;

    private Timeline contadorReenvio;
    private boolean novaSenhaVisivel = false;
    private boolean confirmarSenhaVisivel = false;

    private final Image imagemOlhoAberto = new Image(Objects.requireNonNull(MainApplication.class.getResource("images/eye-open.png")).toExternalForm());
    private final Image imagemOlhoFechado = new Image(Objects.requireNonNull(MainApplication.class.getResource("images/eye-closed.png")).toExternalForm());

    private final UsuarioService usuarioService = new UsuarioService();
    private final EmailService emailService = new EmailService();

    @FXML
    public void initialize() {
        CampoUtil.bloquearEspacos(txtEmail, campoNovaSenha, campoNovaSenhaVisivel,
                campoConfirmarSenha, campoConfirmarSenhaVisivel);

        if (btnReenviarCodigo != null) {
            iniciarContadorReenvio();
        }
        if (campoNovaSenha != null) {
            configurarMecanismoOlhoSenha();
            configurarValidacoesSenhaTempoReal();
        }
    }

    @FXML
    public void onEnviarCodigo() {
        String emailDigitado = txtEmail.getText() != null ? txtEmail.getText().replaceAll("\\s+", "") : "";

        String emailValido;
        try {
            emailValido = usuarioService.validarEmailInstitucional(emailDigitado);
        } catch (DadosInvalidosException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.WARNING, "E-mail Inválido", e.getMessage());
            return;
        }

        txtEmail.setDisable(true);
        btnEnviarCodigo.setDisable(true);
        btnEnviarCodigo.setText("Enviando...");

        Task<Void> tarefaEnvio = new Task<>() {
            @Override
            protected Void call() throws Exception {
                Integer idUsuario = usuarioService.iniciarRecuperacaoSenha(emailValido);
                if (idUsuario == null) {
                    Platform.runLater(() -> {
                        AlertaUtil.exibirAlerta(
                                Alert.AlertType.INFORMATION,
                                "Solicitação Enviada",
                                "Se o e-mail informado estiver cadastrado, o código de verificação será enviado."
                        );
                        restaurarEstadoBotao();
                    });
                    return null;
                }

                emailEmRecuperacao = emailValido;
                idUsuarioEmRecuperacao = idUsuario;

                String codigoOtp = usuarioService.gerarESalvarCodigoOtp(idUsuarioEmRecuperacao);
                emailService.enviarCodigoRecuperacao(emailEmRecuperacao, codigoOtp);
                ultimoEnvioMillis = System.currentTimeMillis();

                Platform.runLater(() -> {
                    AlertaUtil.exibirAlerta(Alert.AlertType.INFORMATION, "Código Enviado", "Enviamos um código de recuperação para o seu e-mail.");
                    try {
                        MainApplication.setRoot("RecuperarSenhaCodigoView");
                    } catch (IOException e) {
                        AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro de Navegação", "Não foi possível abrir a tela de verificação.");
                    }
                });

                return null;
            }
        };

        tarefaEnvio.setOnFailed(event -> {
            restaurarEstadoBotao();
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro no Envio", "Não foi possível enviar o código de recuperação.");
        });

        Thread thread = new Thread(tarefaEnvio);
        thread.setDaemon(true);
        thread.start();
    }

    @FXML
    public void onReenviarCodigo() {
        if (emailEmRecuperacao == null || System.currentTimeMillis() - ultimoEnvioMillis < INTERVALO_REENVIO_MILLIS) {
            return;
        }

        btnReenviarCodigo.setDisable(true);
        btnReenviarCodigo.setText("Reenviando...");

        Task<Void> tarefaReenvio = new Task<>() {
            @Override
            protected Void call() throws Exception {
                String codigoOtp = usuarioService.gerarESalvarCodigoOtp(idUsuarioEmRecuperacao);
                emailService.enviarCodigoRecuperacao(emailEmRecuperacao, codigoOtp);
                ultimoEnvioMillis = System.currentTimeMillis();
                return null;
            }
        };

        tarefaReenvio.setOnSucceeded(event -> {
            iniciarContadorReenvio();
            AlertaUtil.exibirAlerta(Alert.AlertType.INFORMATION, "Código Reenviado", "Enviamos um novo código para o seu e-mail.");
        });

        tarefaReenvio.setOnFailed(event -> {
            iniciarContadorReenvio();
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro no Envio", "Não foi possível reenviar o código de recuperação.");
        });

        Thread thread = new Thread(tarefaReenvio);
        thread.setDaemon(true);
        thread.start();
    }

    private void iniciarContadorReenvio() {
        if (contadorReenvio != null) {
            contadorReenvio.stop();
        }

        atualizarBotaoReenvio();
        contadorReenvio = new Timeline(new KeyFrame(Duration.seconds(1), e -> atualizarBotaoReenvio()));
        contadorReenvio.setCycleCount(Timeline.INDEFINITE);
        contadorReenvio.play();
    }

    private void atualizarBotaoReenvio() {
        long restanteSegundos = (INTERVALO_REENVIO_MILLIS - (System.currentTimeMillis() - ultimoEnvioMillis) + 999) / 1000;

        if (restanteSegundos <= 0) {
            btnReenviarCodigo.setDisable(false);
            btnReenviarCodigo.setText("Reenviar código");
            if (contadorReenvio != null) {
                contadorReenvio.stop();
            }
        } else {
            btnReenviarCodigo.setDisable(true);
            btnReenviarCodigo.setText(String.format("Reenviar código (%d:%02d)", restanteSegundos / 60, restanteSegundos % 60));
        }
    }

    @FXML
    public void onConfirmarCodigo() {
        try {
            usuarioService.validarCodigoOtp(idUsuarioEmRecuperacao, txtCodigo.getText());
            MainApplication.setRoot("RedefinirSenhaView");
        } catch (DadosInvalidosException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.WARNING, "Código Inválido", e.getMessage());
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro no Banco de Dados", "Não foi possível validar o código: " + e.getMessage());
        } catch (IOException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro de Navegação", "Não foi possível abrir a tela de redefinição de senha.");
        }
    }

    @FXML
    public void onAlterarSenha() {
        try {
            usuarioService.redefinirSenha(
                    idUsuarioEmRecuperacao,
                    campoNovaSenha.getText(),
                    campoConfirmarSenha.getText()
            );

            idUsuarioEmRecuperacao = 0;
            emailEmRecuperacao = null;

            AlertaUtil.exibirAlerta(Alert.AlertType.INFORMATION, "Sucesso", "Sua senha foi alterada com sucesso.");
            voltarParaLogin();
        } catch (DadosInvalidosException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.WARNING, "Dados Inválidos", e.getMessage());
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro no Banco de Dados", "Não foi possível atualizar a senha: " + e.getMessage());
        }
    }

    @FXML
    public void voltarParaLogin() {
        try {
            MainApplication.setRoot("LoginView");
        } catch (IOException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro de Navegação", "Não foi possível retornar para o login.");
        }
    }

    private void configurarMecanismoOlhoSenha() {
        campoNovaSenhaVisivel.textProperty().bindBidirectional(campoNovaSenha.textProperty());
        btnToggleNovaSenha.setOnAction(e -> {
            novaSenhaVisivel = !novaSenhaVisivel;
            campoNovaSenhaVisivel.setVisible(novaSenhaVisivel);
            campoNovaSenhaVisivel.setManaged(novaSenhaVisivel);
            campoNovaSenha.setVisible(!novaSenhaVisivel);
            campoNovaSenha.setManaged(!novaSenhaVisivel);
            imgOlhoNova.setImage(novaSenhaVisivel ? imagemOlhoFechado : imagemOlhoAberto);
        });

        campoConfirmarSenhaVisivel.textProperty().bindBidirectional(campoConfirmarSenha.textProperty());
        btnToggleConfirmarSenha.setOnAction(e -> {
            confirmarSenhaVisivel = !confirmarSenhaVisivel;
            campoConfirmarSenhaVisivel.setVisible(confirmarSenhaVisivel);
            campoConfirmarSenhaVisivel.setManaged(confirmarSenhaVisivel);
            campoConfirmarSenha.setVisible(!confirmarSenhaVisivel);
            campoConfirmarSenha.setManaged(!confirmarSenhaVisivel);
            imgOlhoConfirmar.setImage(confirmarSenhaVisivel ? imagemOlhoFechado : imagemOlhoAberto);
        });
    }

    private void configurarValidacoesSenhaTempoReal() {
        campoNovaSenha.textProperty().addListener((obs, oldVal, newVal) -> atualizarEstadoValidacoes(newVal));
    }

    private void atualizarEstadoValidacoes(String senha) {
        if (senha == null || senha.isEmpty()) {
            vboxValidacoes.setVisible(false);
            vboxValidacoes.setManaged(false);
            return;
        }

        vboxValidacoes.setVisible(true);
        vboxValidacoes.setManaged(true);

        atualizarRegra(lblMaiuscula, senha.matches(".*[A-Z].*"), "Letra maiúscula");
        atualizarRegra(lblMinuscula, senha.matches(".*[a-z].*"), "Letra minúscula");
        atualizarRegra(lblNumero, senha.matches(".*[0-9].*"), "Número");
        atualizarRegra(lblEspecial, senha.matches(".*[^a-zA-Z0-9\\s].*"), "Caractere especial");
    }

    private void atualizarRegra(Label label, boolean atendida, String texto) {
        label.setText((atendida ? "✔ " : "❌ ") + texto);
        label.setTextFill(atendida ? Color.web("#5cb85c") : Color.web("#d9534f"));
    }

    private void restaurarEstadoBotao() {
        txtEmail.setDisable(false);
        btnEnviarCodigo.setDisable(false);
        btnEnviarCodigo.setText("Enviar Código");
    }
}