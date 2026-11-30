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

import java.text.Normalizer;
import java.util.Locale;

@Entity
@Table(name = "assunto_programa")
public class AssuntoPrograma {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "programa_id", nullable = false)
    private ProgramaDisciplina programa;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private UnidadePrograma unidade;

    @Column(nullable = false)
    private Integer ordem;

    @Column(nullable = false, length = 250)
    private String descricao;

    @Column(name = "chave_normalizada", nullable = false, unique = true, length = 250)
    private String chaveNormalizada;

    protected AssuntoPrograma() {}

    public AssuntoPrograma(ProgramaDisciplina programa, UnidadePrograma unidade,
                           int ordem, String descricao) {
        this.programa = programa;
        this.unidade = unidade;
        this.ordem = ordem;
        this.descricao = descricao.trim().replaceAll("\\s+", " ");
        this.chaveNormalizada = normalizar(descricao);
    }

    public static String normalizar(String descricao) {
        return Normalizer.normalize(descricao.trim().replaceAll("\\s+", " "), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT);
    }

    public Long getId() { return id; }
    public UnidadePrograma getUnidade() { return unidade; }
    public Integer getOrdem() { return ordem; }
    public String getDescricao() { return descricao; }
    public String getChaveNormalizada() { return chaveNormalizada; }
}
