package org.githubio.desktop_beleza.util;

public enum Tela {
    DASHBOARD("DashboardView"),
    UNIDADES("UnidadesView"),
    TURMAS("GestaoTurmaView"),
    MODELOS("GestaoModeloView"),
    PROCEDIMENTOS("ServicosView"),
    HISTORICO("HistoricoView");

    private final String nomeArquivo;

    Tela(String nomeArquivo) {
        this.nomeArquivo = nomeArquivo;
    }

    public String getCaminhoFxml() {
        return "view/" + nomeArquivo + ".fxml";
    }
}