package org.githubio.desktop_beleza.model;

import org.githubio.desktop_beleza.model.enums.Turno;

public class Turma {
    private int id_turma;
    private String nome_turma;
    private Turno turno;
    private char situacao = 'A'; // A = ativo; C = concluido;

    public Turma() {}

    public Turma(int id_turma, String nome_turma, Turno turno, char situacao) {
        this.id_turma = id_turma;
        this.nome_turma = nome_turma;
        this.turno = turno;
        this.situacao = situacao;
    }

    public String getSituacaoFormatada() {
        return this.situacao == 'A' ? "Ativo" : "Concluido";
    }

    public int getId_turma() {
        return id_turma;
    }

    public String getNome_turma() {
        return nome_turma;
    }

    public void setNome_turma(String nome_turma) {
        this.nome_turma = nome_turma;
    }

    public Turno getTurno() {
        return turno;
    }

    public void setTurno(Turno turno) {
        this.turno = turno;
    }

    public char getSituacao() {
        return situacao;
    }

    public void setSituacao(char situacao) {
        this.situacao = situacao;
    }

    @Override
    public String toString() {
        return super.toString();
    }
}
