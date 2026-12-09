package org.githubio.desktop_beleza.model;

public class InstrutorTurma {
    private int id_instrutor_turma;
    private Instrutor instrutor;
    private Turma turma;

    public InstrutorTurma() {}

    public InstrutorTurma(int id_instrutor_turma, Instrutor instrutor, Turma turma) {
        this.id_instrutor_turma = id_instrutor_turma;
        this.instrutor = instrutor;
        this.turma = turma;
    }

    public InstrutorTurma(Instrutor instrutor, Turma turma) {
        this.id_instrutor_turma = 0;
        this.instrutor = instrutor;
        this.turma = turma;
    }

    public int getId_instrutor_turma() {
        return id_instrutor_turma;
    }

    public Instrutor getInstrutor() {
        return instrutor;
    }

    public void setInstrutor(Instrutor instrutor) {
        this.instrutor = instrutor;
    }

    public Turma getTurma() {
        return turma;
    }

    public void setTurma(Turma turma) {
        this.turma = turma;
    }
}
