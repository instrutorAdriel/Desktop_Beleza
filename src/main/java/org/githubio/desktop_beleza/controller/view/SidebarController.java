package org.githubio.desktop_beleza.controller.view;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import org.githubio.desktop_beleza.MainApplication;
import org.githubio.desktop_beleza.util.AlertaUtil;
import org.githubio.desktop_beleza.util.Tela;
import org.githubio.desktop_beleza.util.ViewNavigator;

import java.io.IOException;
import java.util.List;

public class SidebarController {

    @FXML private Button btnDashboard;
    @FXML private Button btnUnidades;
    @FXML private Button btnTurmas;
    @FXML private Button btnModelos;
    @FXML private Button btnProcedimentos;
    @FXML private Button btnDisponibilidades;
    @FXML private Button btnHistorico;

    private List<Button> botoesMenu;

    @FXML
    public void initialize() {
        botoesMenu = List.of(btnDashboard, btnUnidades, btnTurmas, btnModelos, btnProcedimentos, btnDisponibilidades, btnHistorico);
        marcarAtivo(btnDashboard);
    }

    @FXML public void navegarDashboard()     { trocar(Tela.DASHBOARD, btnDashboard); }
    @FXML public void navegarUnidades()      { trocar(Tela.UNIDADES, btnUnidades); }
    @FXML public void navegarTurmas()        { trocar(Tela.TURMAS, btnTurmas); }
    @FXML public void navegarModelos()       { trocar(Tela.MODELOS, btnModelos); }
    @FXML public void navegarProcedimentos() { trocar(Tela.PROCEDIMENTOS, btnProcedimentos); }
    @FXML public void navegarDisponibilidades() { trocar(Tela.DISPONIBILIDADES, btnDisponibilidades); }
    @FXML public void navegarHistorico()     { trocar(Tela.HISTORICO, btnHistorico); }

    private void trocar(Tela tela, Button botaoClicado) {
        marcarAtivo(botaoClicado);
        ViewNavigator.navegarPara(tela);
    }

    private void marcarAtivo(Button ativo) {
        for (Button btn : botoesMenu) {
            btn.getStyleClass().remove("active");
        }
        if (ativo != null && !ativo.getStyleClass().contains("active")) {
            ativo.getStyleClass().add("active");
        }
    }

    @FXML
    public void logout() {
        boolean confirmado = AlertaUtil.exibirConfirmacaoAlerta(
                "Confirmar Saída",
                "Deseja realmente sair do sistema?",
                "Sua sessão atual será encerrada e você voltará para a tela de login."
        );

        if (!confirmado) {
            return;
        }

        ViewNavigator.clearCache();
        MainApplication.setUsuario("");
        try {
            MainApplication.setRoot("LoginView");
        } catch (IOException e) {
            AlertaUtil.exibirAlerta(
                    Alert.AlertType.ERROR,
                    "Erro de Navegação",
                    "Não foi possível retornar à tela de login: " + e.getMessage()
            );
        }
    }
}