package org.githubio.desktop_beleza.model.enums;

public enum SituacaoAgendamento {
    CONFIRMADO("Confirmado"),
    REALIZADO("Realizado"),
    CANCELADO("Cancelado"),
    NAO_COMPARECEU("Não Compareceu");

    private String situacao;

    SituacaoAgendamento(String situacao) {
        this.situacao = situacao;
    }

    public String getSituacao() {
        return situacao;
    }

    public static SituacaoAgendamento fromSituacao(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }

        for (SituacaoAgendamento situacao : values()) {
            if (situacao.situacao.equalsIgnoreCase(valor.trim()) || situacao.name().equalsIgnoreCase(valor.trim())) {
                return situacao;
            }
        }

        throw new IllegalArgumentException("Situação de agendamento desconhecida: " + valor);
    }

    @Override
    public String toString() {
        return situacao;
    }
}
