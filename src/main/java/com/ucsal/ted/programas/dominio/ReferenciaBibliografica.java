package com.ucsal.ted.programas.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "referencia_bibliografica")
public class ReferenciaBibliografica {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "programa_id", nullable = false)
    private ProgramaDisciplina programa;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private CategoriaBibliografia categoria;

    @Column(nullable = false)
    private Integer ordem;

    @Column(nullable = false, length = 300)
    private String titulo;

    @Column(length = 300)
    private String subtitulo;

    @Column(nullable = false, length = 300)
    private String autoria;

    @Column(length = 50)
    private String edicao;

    @Column(nullable = false, length = 150)
    private String localPublicacao;

    @Column(nullable = false, length = 150)
    private String editora;

    @Column(nullable = false)
    private Integer anoPublicacao;

    @Column(length = 1000)
    private String link;

    protected ReferenciaBibliografica() {}

    public ReferenciaBibliografica(ProgramaDisciplina programa, CategoriaBibliografia categoria,
                                   int ordem, String titulo, String subtitulo, String autoria,
                                   String edicao, String localPublicacao, String editora,
                                   Integer anoPublicacao, String link) {
        this.programa = programa;
        this.categoria = categoria;
        this.ordem = ordem;
        this.titulo = titulo.trim();
        this.subtitulo = limparOpcional(subtitulo);
        this.autoria = autoria.trim();
        this.edicao = limparOpcional(edicao);
        this.localPublicacao = localPublicacao.trim();
        this.editora = editora.trim();
        this.anoPublicacao = anoPublicacao;
        this.link = limparOpcional(link);
    }

    private static String limparOpcional(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    public Long getId() { return id; }
    public CategoriaBibliografia getCategoria() { return categoria; }
    public Integer getOrdem() { return ordem; }
    public String getTitulo() { return titulo; }
    public String getSubtitulo() { return subtitulo; }
    public String getAutoria() { return autoria; }
    public String getEdicao() { return edicao; }
    public String getLocalPublicacao() { return localPublicacao; }
    public String getEditora() { return editora; }
    public Integer getAnoPublicacao() { return anoPublicacao; }
    public String getLink() { return link; }
}
