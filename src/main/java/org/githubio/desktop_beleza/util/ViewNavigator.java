package org.githubio.desktop_beleza.util;

import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import org.githubio.desktop_beleza.MainApplication;

import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;

public class ViewNavigator {

    private static StackPane contentArea;
    private static final Map<Tela, Node> viewCache = new EnumMap<>(Tela.class);
    private static final Map<Tela, Object> controllerCache = new EnumMap<>(Tela.class);

    public static void setContentArea(StackPane area) {
        contentArea = area;
    }

    public static void navegarPara(Tela tela) {
        if (contentArea == null) {
            System.err.println("Erro: contentArea não foi inicializado no MainController.");
            return;
        }

        try {
            Node targetView = viewCache.get(tela);

            if (targetView == null) {
                FXMLLoader loader = new FXMLLoader(MainApplication.class.getResource(tela.getCaminhoFxml()));
                targetView = loader.load();
                viewCache.put(tela, targetView);
                controllerCache.put(tela, loader.getController());
            }

            if (!contentArea.getChildren().contains(targetView)) {
                contentArea.getChildren().add(targetView);
            }

            for (Node child : contentArea.getChildren()) {
                boolean ativa = (child == targetView);
                child.setVisible(ativa);
                child.setManaged(ativa);
            }

            // Se o controller implementar Atualizavel, recarrega os dados ao exibir a tela
            Object controller = controllerCache.get(tela);
            if (controller instanceof Atualizavel atualizavel) {
                atualizavel.aoExibirTela();
            }

        } catch (IOException e) {
            System.err.println("Erro ao carregar a tela: " + tela.getCaminhoFxml());
            e.printStackTrace();
        }
    }

    public static void clearCache() {
        viewCache.clear();
        controllerCache.clear();
        if (contentArea != null) {
            contentArea.getChildren().clear();
        }
    }

    // Interface opcional para telas que precisam recarregar tabelas ao serem reabertas
    public interface Atualizavel {
        void aoExibirTela();
    }
}