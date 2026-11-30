package com.ucsal.ted.programas.dominio;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "programa_disciplina")
public class ProgramaDisciplina {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "disciplina_id", nullable = false, unique = true)
    private Long disciplinaId;

    @Column(name = "semestre_curso")
    private Integer semestreCurso;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "programa_pre_requisito", joinColumns = @JoinColumn(name = "programa_id"))
    @Column(name = "disciplina_id", nullable = false)
    private Set<Long> preRequisitos = new LinkedHashSet<>();

    @Column(nullable = false, columnDefinition = "text")
    private String objetivo;

    @Column(nullable = false, columnDefinition = "text")
    private String ementa;

    @Column(name = "competencias_habilidades", nullable = false, columnDefinition = "text")
    private String competenciasHabilidades;

    @Column(nullable = false, columnDefinition = "text")
    private String metodologia;

    @Column(name = "processo_avaliacao", nullable = false, columnDefinition = "text")
    private String processoAvaliacao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private StatusPrograma status = StatusPrograma.AGUARDANDO;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @Column(name = "criado_por", length = 254, updatable = false)
    private String criadoPor;

    @Column(name = "criado_por_usuario_id", updatable = false)
    private Long criadoPorUsuarioId;

    @Column(name = "em_analise_por", length = 254)
    private String emAnalisePor;

    @Column(name = "em_analise_por_usuario_id")
    private Long emAnalisePorUsuarioId;

    @Column(name = "decidido_por", length = 254)
    private String decididoPor;

    @Column(name = "decidido_em")
    private Instant decididoEm;

    @Column(name = "justificativa_reprovacao", columnDefinition = "text")
    private String justificativaReprovacao;

    @Column(name = "ativo")
    private Boolean ativo = true;

    @Column(name = "atualizado_em")
    private Instant atualizadoEm;

    @Column(name = "inativado_em")
    private Instant inativadoEm;

    @OneToMany(mappedBy = "programa", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("unidade ASC, ordem ASC")
    private List<AssuntoPrograma> assuntos = new ArrayList<>();

    @OneToMany(mappedBy = "programa", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("categoria ASC, ordem ASC")
    private List<ReferenciaBibliografica> bibliografia = new ArrayList<>();

    protected ProgramaDisciplina() {}

    public ProgramaDisciplina(Long disciplinaId, Integer semestreCurso, Set<Long> preRequisitos,
                              String objetivo, String ementa, String competenciasHabilidades,
                              String metodologia, String processoAvaliacao, String criadoPor,
                              Long criadoPorUsuarioId) {
        this.disciplinaId = disciplinaId;
        this.semestreCurso = semestreCurso;
        this.preRequisitos.addAll(preRequisitos);
        this.objetivo = objetivo.trim();
        this.ementa = ementa.trim();
        this.competenciasHabilidades = competenciasHabilidades.trim();
        this.metodologia = metodologia.trim();
        this.processoAvaliacao = processoAvaliacao.trim();
        this.criadoPor = criadoPor;
        this.criadoPorUsuarioId = criadoPorUsuarioId;
    }

    public void iniciarAnalise(String revisor, Long revisorUsuarioId) {
        status = StatusPrograma.EM_ANALISE;
        emAnalisePor = revisor;
        emAnalisePorUsuarioId = revisorUsuarioId;
    }

    public void aprovar(String revisor) {
        status = StatusPrograma.VALIDADO;
        decididoPor = revisor;
        decididoEm = Instant.now();
        justificativaReprovacao = null;
    }

    public void reprovar(String revisor, String justificativa) {
        status = StatusPrograma.INVALIDADO;
        decididoPor = revisor;
        decididoEm = Instant.now();
        justificativaReprovacao = justificativa.trim();
    }

    public void limparConteudo() {
        assuntos.clear();
        bibliografia.clear();
    }

    public void atualizarDados(Integer semestreCurso, Set<Long> novosPreRequisitos, String objetivo, String ementa,
                               String competenciasHabilidades, String metodologia,
                               String processoAvaliacao) {
        preRequisitos.clear();
        preRequisitos.addAll(novosPreRequisitos);
        this.semestreCurso = semestreCurso;
        this.objetivo = objetivo.trim();
        this.ementa = ementa.trim();
        this.competenciasHabilidades = competenciasHabilidades.trim();
        this.metodologia = metodologia.trim();
        this.processoAvaliacao = processoAvaliacao.trim();
        this.status = StatusPrograma.AGUARDANDO;
        this.emAnalisePor = null;
        this.emAnalisePorUsuarioId = null;
        this.decididoPor = null;
        this.decididoEm = null;
        this.justificativaReprovacao = null;
        this.ativo = true;
        this.inativadoEm = null;
        this.atualizadoEm = Instant.now();
    }

    public void inativar() {
        this.ativo = false;
        this.inativadoEm = Instant.now();
        this.atualizadoEm = inativadoEm;
    }

    public void adicionarAssunto(UnidadePrograma unidade, int ordem, String descricao) {
        assuntos.add(new AssuntoPrograma(this, unidade, ordem, descricao));
    }

    public void adicionarReferencia(CategoriaBibliografia categoria, int ordem,
                                    String titulo, String subtitulo, String autoria, String edicao,
                                    String localPublicacao, String editora, Integer anoPublicacao,
                                    String link) {
        bibliografia.add(new ReferenciaBibliografica(this, categoria, ordem, titulo,
                subtitulo, autoria, edicao, localPublicacao, editora, anoPublicacao, link));
    }

    @PrePersist
    void preencherDataCriacao() {
        criadoEm = Instant.now();
        atualizadoEm = criadoEm;
    }

    @PreUpdate
    void preencherDataAtualizacao() { atualizadoEm = Instant.now(); }

    public Long getId() { return id; }
    public Long getDisciplinaId() { return disciplinaId; }
    public Integer getSemestreCurso() { return semestreCurso; }
    public Set<Long> getPreRequisitos() { return Collections.unmodifiableSet(preRequisitos); }
    public String getObjetivo() { return objetivo; }
    public String getEmenta() { return ementa; }
    public String getCompetenciasHabilidades() { return competenciasHabilidades; }
    public String getMetodologia() { return metodologia; }
    public String getProcessoAvaliacao() { return processoAvaliacao; }
    public StatusPrograma getStatus() { return status; }
    public Instant getCriadoEm() { return criadoEm; }
    public String getCriadoPor() { return criadoPor; }
    public Long getCriadoPorUsuarioId() { return criadoPorUsuarioId; }
    public String getEmAnalisePor() { return emAnalisePor; }
    public Long getEmAnalisePorUsuarioId() { return emAnalisePorUsuarioId; }
    public String getDecididoPor() { return decididoPor; }
    public Instant getDecididoEm() { return decididoEm; }
    public String getJustificativaReprovacao() { return justificativaReprovacao; }
    public boolean isAtivo() { return !Boolean.FALSE.equals(ativo); }
    public Instant getAtualizadoEm() { return atualizadoEm; }
    public Instant getInativadoEm() { return inativadoEm; }
    public List<AssuntoPrograma> getAssuntos() { return Collections.unmodifiableList(assuntos); }
    public List<ReferenciaBibliografica> getBibliografia() { return Collections.unmodifiableList(bibliografia); }
}
