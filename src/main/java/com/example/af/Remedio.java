package com.example.af;

public class Remedio {
    private String id;
    private String nome;
    private String  descricao;
    private String horario;

    public Remedio() {
    }

    public String getId() {
        return id;
    }

    public Boolean getConsumido() {
        return consumido;
    }

    public void setId(String id) {
        this.id = id;
    }

    public Remedio(Boolean consumido, String descricao, String horario, String nome) {
        this.consumido = consumido;
        this.descricao = descricao;
        this.horario = horario;
        this.nome = nome;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setConsumido(Boolean consumido) {
        this.consumido = consumido;
    }

    private Boolean consumido;

    public void setNome(String nome) {
        this.nome = nome;
    }

    public void setHorario(String horario) {
        this.horario = horario;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public String getNome() {
        return nome;
    }

    public String getHorario() {
        return horario;
    }
}
