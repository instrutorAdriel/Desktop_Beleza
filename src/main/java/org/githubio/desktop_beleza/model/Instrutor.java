package org.githubio.desktop_beleza.model;

public class Instrutor {
    private int id_instrutor;
    private Usuario usuario;

    public Instrutor() {}

    public Instrutor(int id_instrutor, Usuario usuario) {
        this.id_instrutor = id_instrutor;
        this.usuario = usuario;
    }

    public int getId_instrutor() {
        return id_instrutor;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    @Override
    public String toString() {
        return usuario != null ? usuario.getEmail() : "";
    }
}
