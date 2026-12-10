package org.githubio.desktop_beleza.controller.view;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import org.githubio.desktop_beleza.MainApplication;
import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.Instrutor;
import org.githubio.desktop_beleza.service.UsuarioService;
import org.githubio.desktop_beleza.util.AlertaUtil;
import org.githubio.desktop_beleza.util.CampoUtil;

import java.io.IOException;
import java.util.Objects;

public class LoginController {

    @FXML private TextField Email;
    @FXML private PasswordField Senha;
    @FXML private TextField SenhaVisivel;
    @FXML private Button btnToggleNovaSenha;
    @FXML private ImageView imgOlho;

    private final UsuarioService usuarioService = new UsuarioService();
    private boolean senhaEstaVisivel = false;
    private boolean autenticando = false;

    @FXML
    private void initialize() {
        CampoUtil.bloquearEspacos(Email, Senha, SenhaVisivel);

        SenhaVisivel.textProperty().bindBidirectional(Senha.textProperty());
    }

    @FXML
    protected void irParaCadastro() throws IOException {
        MainApplication.setRoot("CadastroView");
    }

    @FXML
    protected void irParaAtualizarSenha() throws IOException {
        MainApplication.setRoot("RecuperarSenhaEmailView");
    }

    @FXML
    protected void alternarVisibilidadeSenha() {
        senhaEstaVisivel = !senhaEstaVisivel;

        Senha.setVisible(!senhaEstaVisivel);
        Senha.setManaged(!senhaEstaVisivel);

        SenhaVisivel.setVisible(senhaEstaVisivel);
        SenhaVisivel.setManaged(senhaEstaVisivel);

        String imagemOlho = senhaEstaVisivel
                ? "/org/githubio/desktop_beleza/images/eye-closed.png"
                : "/org/githubio/desktop_beleza/images/eye-open.png";

        imgOlho.setImage(new Image(Objects.requireNonNull(getClass().getResourceAsStream(imagemOlho))));
    }

    @FXML
    protected void onLoginButtonClick() {
        String emailDigitado = Email.getText() != null ? Email.getText().replaceAll("\\s+", "") : "";
        String senhaDigitada = Senha.getText();

        try {
            usuarioService.validarEmailInstitucional(emailDigitado);
            if (senhaDigitada == null || senhaDigitada.isEmpty()) {
                throw new DadosInvalidosException("O campo senha está em branco. Por favor, insira a sua senha.");
            }
        } catch (DadosInvalidosException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.WARNING, "Dados Inválidos", e.getMessage());
            return;
        }

        if (autenticando) {
            return;
        }
        autenticando = true;

        Stage popupLoading = criarPopupLoading();

        Task<Instrutor> tarefaLogin = new Task<>() {
            @Override
            protected Instrutor call() throws Exception {
                return usuarioService.autenticar(emailDigitado, senhaDigitada);
            }
        };

        tarefaLogin.setOnSucceeded(evento -> {
            autenticando = false;
            Instrutor instrutor = tarefaLogin.getValue();

            MainApplication.setInstrutor(instrutor);
            MainApplication.setRootAsync(
                    "MainView",
                    popupLoading::close,
                    erroCarga -> {
                        popupLoading.close();
                        AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro ao Abrir Sistema", "Não foi possível carregar a tela principal.");
                    }
            );
        });

        tarefaLogin.setOnFailed(evento -> {
            popupLoading.close();
            autenticando = false;

            Throwable erro = tarefaLogin.getException();
            if (erro instanceof DadosInvalidosException) {
                AlertaUtil.exibirAlerta(Alert.AlertType.WARNING, "Acesso Negado", erro.getMessage());
            } else {
                AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro ao Autenticar", "Não foi possível realizar o login. Tente novamente.");
            }
        });

        popupLoading.show();
        Thread threadLogin = new Thread(tarefaLogin);
        threadLogin.setDaemon(true);
        threadLogin.start();
    }

    private Stage criarPopupLoading() {
        ProgressIndicator indicador = new ProgressIndicator();
        indicador.setPrefSize(48, 48);

        Label texto = new Label("Autenticando...");

        VBox conteudo = new VBox(12, indicador, texto);
        conteudo.setAlignment(Pos.CENTER);
        conteudo.setPrefSize(200, 130);
        conteudo.setStyle("-fx-background-color: white; -fx-border-color: #004587; -fx-border-width: 1;");

        Window janelaLogin = Email.getScene().getWindow();

        Stage popup = new Stage(StageStyle.UNDECORATED);
        popup.initOwner(janelaLogin);
        popup.initModality(Modality.APPLICATION_MODAL);
        popup.setScene(new Scene(conteudo));
        popup.setOnCloseRequest(evento -> evento.consume());
        popup.setOnShown(evento -> {
            popup.setX(janelaLogin.getX() + (janelaLogin.getWidth() - popup.getWidth()) / 2);
            popup.setY(janelaLogin.getY() + (janelaLogin.getHeight() - popup.getHeight()) / 2);
        });
        return popup;
    }
}