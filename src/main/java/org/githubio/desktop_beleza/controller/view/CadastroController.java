
package org.githubio.desktop_beleza.controller.view;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import org.githubio.desktop_beleza.MainApplication;
import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.service.UsuarioService;
import org.githubio.desktop_beleza.util.AlertaUtil;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Objects;

public class CadastroController {

    @FXML private TextField campoNome;
    @FXML private TextField campoEmail;
    @FXML private PasswordField campoSenha;
    @FXML private TextField campoSenhaVisivel;
    @FXML private Button btnToggleOlhoSenha;
    @FXML private ImageView imgOlhoSenha;

    @FXML private PasswordField campoConfirmarSenha;
    @FXML private TextField campoConfirmarSenhaVisivel;
    @FXML private Button btnToggleOlhoConfirmarSenha;
    @FXML private ImageView imgOlhoConfirmarSenha;

    @FXML private VBox vboxValidacoes;
    @FXML private Label lblMaiuscula;
    @FXML private Label lblMinuscula;
    @FXML private Label lblNumero;
    @FXML private Label lblEspecial;

    // Avisos de validação do e-mail
    @FXML private Label lblEmailValidacao;
    @FXML private Label lblEmailLimite;

    private final UsuarioService usuarioService = new UsuarioService();
    private boolean senhaVisivel = false;
    private boolean confirmarSenhaVisivel = false;

    // Aceita somente e-mails com o domínio institucional
    private static final String EMAIL_REGEX =
            "^[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+(?:\\.[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+)*@df\\.senac\\.br$";

    @FXML
    public void initialize() {

        campoSenhaVisivel.textProperty().bindBidirectional(campoSenha.textProperty());
        campoConfirmarSenhaVisivel.textProperty().bindBidirectional(campoConfirmarSenha.textProperty());

        // Nome: somente letras, acentos e espaços, máximo de 255 caracteres
        campoNome.setTextFormatter(new TextFormatter<>(change -> {
            String texto = change.getControlNewText();

            if (texto.matches("[\\p{L} ]*") && texto.length() <= 255) {
                return change;
            }

            return null;
        }));

        // E-mail: máximo de 255 caracteres no total
        // e máximo de 64 caracteres antes do @
        campoEmail.setTextFormatter(new TextFormatter<>(change -> {

            String texto = change.getControlNewText();

            // Limite total
            if (texto.length() > 255) {
                return null;
            }

            // Verifica a quantidade de caracteres antes do @
            int posicaoArroba = texto.indexOf("@");

            int caracteresAntesArroba = posicaoArroba >= 0
                    ? posicaoArroba
                    : texto.length();

            // Bloqueia mais de 64 caracteres antes do @
            if (caracteresAntesArroba > 64) {

                lblEmailLimite.setVisible(true);
                lblEmailLimite.setManaged(true);

                lblEmailLimite.setText(
                        "❌ Máximo de 64 caracteres antes do @"
                );

                lblEmailLimite.setTextFill(Color.web("#d9534f"));

                return null;
            }

            // Esconde o aviso quando estiver dentro do limite
            lblEmailLimite.setVisible(false);
            lblEmailLimite.setManaged(false);

            return change;
        }));

        // Atualiza as validações da senha
        campoSenha.textProperty().addListener((obs, oldVal, newVal) ->
                atualizarValidacoesSenha(newVal)
        );

        // Atualiza a validação do e-mail enquanto digita
        campoEmail.textProperty().addListener((obs, oldVal, newVal) ->
                atualizarValidacaoEmail(newVal)
        );
    }

    // Validação visual do domínio do e-mail
    private void atualizarValidacaoEmail(String email) {

        if (email == null || email.isEmpty()) {
            lblEmailValidacao.setVisible(false);
            lblEmailValidacao.setManaged(false);
            return;
        }

        lblEmailValidacao.setVisible(true);
        lblEmailValidacao.setManaged(true);

        boolean valido = email.matches(EMAIL_REGEX);

        lblEmailValidacao.setText(
                (valido ? "✔ " : "❌ ") +
                        "E-mail institucional (@df.senac.br)"
        );

        lblEmailValidacao.setTextFill(
                valido ? Color.web("#5cb85c") : Color.web("#d9534f")
        );
    }

    @FXML
    protected void alternarVisibilidadeSenha() {
        senhaVisivel = !senhaVisivel;

        campoSenha.setVisible(!senhaVisivel);
        campoSenha.setManaged(!senhaVisivel);
        campoSenhaVisivel.setVisible(senhaVisivel);
        campoSenhaVisivel.setManaged(senhaVisivel);

        String caminho = senhaVisivel
                ? "/org/githubio/desktop_beleza/images/eye-closed.png"
                : "/org/githubio/desktop_beleza/images/eye-open.png";

        imgOlhoSenha.setImage(new Image(
                Objects.requireNonNull(getClass().getResourceAsStream(caminho))
        ));
    }

    @FXML
    protected void alternarVisibilidadeConfirmarSenha() {
        confirmarSenhaVisivel = !confirmarSenhaVisivel;

        campoConfirmarSenha.setVisible(!confirmarSenhaVisivel);
        campoConfirmarSenha.setManaged(!confirmarSenhaVisivel);
        campoConfirmarSenhaVisivel.setVisible(confirmarSenhaVisivel);
        campoConfirmarSenhaVisivel.setManaged(confirmarSenhaVisivel);

        String caminho = confirmarSenhaVisivel
                ? "/org/githubio/desktop_beleza/images/eye-closed.png"
                : "/org/githubio/desktop_beleza/images/eye-open.png";

        imgOlhoConfirmarSenha.setImage(new Image(
                Objects.requireNonNull(getClass().getResourceAsStream(caminho))
        ));
    }

    private void atualizarValidacoesSenha(String senha) {

        if (senha == null || senha.isEmpty()) {
            vboxValidacoes.setVisible(false);
            vboxValidacoes.setManaged(false);
            return;
        }

        vboxValidacoes.setVisible(true);
        vboxValidacoes.setManaged(true);

        atualizarRegra(
                lblMaiuscula,
                senha.matches(".*[A-Z].*"),
                "Letra maiúscula"
        );

        atualizarRegra(
                lblMinuscula,
                senha.matches(".*[a-z].*"),
                "Letra minúscula"
        );

        atualizarRegra(
                lblNumero,
                senha.matches(".*[0-9].*"),
                "Número"
        );

        atualizarRegra(
                lblEspecial,
                senha.matches(".*[^a-zA-Z0-9].*"),
                "Caractere especial"
        );
    }

    private void atualizarRegra(Label label, boolean atendida, String texto) {
        label.setText((atendida ? "✔ " : "❌ ") + texto);
        label.setTextFill(
                atendida ? Color.web("#5cb85c") : Color.web("#d9534f")
        );
    }

    @FXML
    protected void onCadastrarClick() {

        // Verifica o e-mail antes de realizar o cadastro
        if (!campoEmail.getText().matches(EMAIL_REGEX)) {

            AlertaUtil.exibirAlerta(
                    Alert.AlertType.WARNING,
                    "E-mail Inválido",
                    "Informe um e-mail válido com o domínio @df.senac.br."
            );

            return;
        }

        try {
            usuarioService.cadastrarInstrutor(
                    campoNome.getText(),
                    campoEmail.getText(),
                    campoSenha.getText(),
                    campoConfirmarSenha.getText()
            );

            AlertaUtil.exibirAlerta(
                    Alert.AlertType.INFORMATION,
                    "Cadastro Realizado",
                    "Sua conta de instrutor foi cadastrada com sucesso!"
            );

            MainApplication.setRoot("LoginView");

        } catch (DadosInvalidosException e) {

            AlertaUtil.exibirAlerta(
                    Alert.AlertType.WARNING,
                    "Dados Inválidos",
                    e.getMessage()
            );

        } catch (SQLException e) {

            AlertaUtil.exibirAlerta(
                    Alert.AlertType.ERROR,
                    "Erro no Banco de Dados",
                    "Não foi possível concluir o cadastro: " + e.getMessage()
            );

        } catch (IOException e) {

            AlertaUtil.exibirAlerta(
                    Alert.AlertType.ERROR,
                    "Erro de Navegação",
                    "Não foi possível retornar à tela de login."
            );
        }
    }

    @FXML
    protected void onVoltarClick() throws IOException {
        MainApplication.setRoot("LoginView");
    }
}
