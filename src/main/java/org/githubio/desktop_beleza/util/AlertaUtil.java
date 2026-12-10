package org.githubio.desktop_beleza.util;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import org.githubio.desktop_beleza.MainApplication;

import java.util.Optional;

public class AlertaUtil {

    private AlertaUtil() {}

    public static void exibirAlerta(Alert.AlertType tipoAlerta, String titulo, String mensagem) {
        Alert alert = new Alert(tipoAlerta);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensagem);
        Image appIcon = new Image(MainApplication.class.getResource("images/icon.png").toString());
        Stage stage = (Stage) alert.getDialogPane().getScene().getWindow();
        stage.getIcons().add(appIcon);
        alert.showAndWait();
    }

    public static boolean exibirConfirmacaoAlerta(String titulo, String cabecalho, String mensagem) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(titulo);
        alert.setHeaderText(cabecalho);
        alert.setContentText(mensagem);
        alert.getButtonTypes().setAll(ButtonType.YES, ButtonType.NO);
        Image appIcon = new Image(MainApplication.class.getResource("images/icon.png").toString());
        Stage stage = (Stage) alert.getDialogPane().getScene().getWindow();
        stage.getIcons().add(appIcon);

        Optional<ButtonType> resultado = alert.showAndWait();
        return resultado.isPresent() && resultado.get() == ButtonType.YES;
    }
}
