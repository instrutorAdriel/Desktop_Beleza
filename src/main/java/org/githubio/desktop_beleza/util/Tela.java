package org.githubio.desktop_beleza.util;

public enum Tela {
    DASHBOARD("DashboardView"),
    UNIDADES("UnidadeView"),
    TURMAS("GestaoTurmaView"),
    MODELOS("GestaoModeloView"),
    PROCEDIMENTOS("ProcedimentosView"),
    DISPONIBILIDADES("DisponibilidadeView"),
    HISTORICO("HistoricoView");

    private final String nomeArquivo;

    Tela(String nomeArquivo) {
        this.nomeArquivo = nomeArquivo;
    }

    public String getCaminhoFxml() {
        return "view/" + nomeArquivo + ".fxml";
    }
}