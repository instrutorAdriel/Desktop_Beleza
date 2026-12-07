package org.githubio.desktop_beleza.controller.view;

import javafx.fxml.FXML;
import javafx.scene.layout.StackPane;
import org.githubio.desktop_beleza.util.Tela;
import org.githubio.desktop_beleza.util.ViewNavigator;

public class MainController {

    @FXML
    private StackPane contentArea;

    @FXML
    public void initialize() {
        ViewNavigator.setContentArea(contentArea);
        ViewNavigator.navegarPara(Tela.DASHBOARD);
    }
}