package com.ucsal.ted.programas.aplicacao.dto;

import com.ucsal.ted.programas.dominio.*;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

public record ProgramaResponse(
        Long id, Long disciplinaId, Integer semestreCurso, List<Long> preRequisitoIds,
        String objetivo, String ementa, String competenciasHabilidades,
        List<String> unidade1, List<String> unidade2,
        String metodologia, String processoAvaliacao,
        List<ReferenciaBibliograficaResponse> bibliografiaBasica,
        List<ReferenciaBibliograficaResponse> bibliografiaComplementar,
        StatusPrograma status, Instant criadoEm, String criadoPor,
        String emAnalisePor, String decididoPor, Instant decididoEm,
        String justificativaReprovacao, boolean ativo, Instant atualizadoEm, Instant inativadoEm
) {
    public static ProgramaResponse de(ProgramaDisciplina programa) {
        return new ProgramaResponse(programa.getId(), programa.getDisciplinaId(),
                programa.getSemestreCurso(),
                programa.getPreRequisitos().stream().sorted().toList(),
                programa.getObjetivo(), programa.getEmenta(), programa.getCompetenciasHabilidades(),
                assuntos(programa, UnidadePrograma.PRIMEIRA),
                assuntos(programa, UnidadePrograma.SEGUNDA),
                programa.getMetodologia(), programa.getProcessoAvaliacao(),
                referencias(programa, CategoriaBibliografia.BASICA),
                referencias(programa, CategoriaBibliografia.COMPLEMENTAR),
                programa.getStatus(), programa.getCriadoEm(), programa.getCriadoPor(),
                programa.getEmAnalisePor(), programa.getDecididoPor(), programa.getDecididoEm(),
                programa.getJustificativaReprovacao(), programa.isAtivo(),
                programa.getAtualizadoEm(), programa.getInativadoEm());
    }

    private static List<String> assuntos(ProgramaDisciplina programa, UnidadePrograma unidade) {
        return programa.getAssuntos().stream()
                .filter(assunto -> assunto.getUnidade() == unidade)
                .sorted(Comparator.comparingInt(AssuntoPrograma::getOrdem))
                .map(AssuntoPrograma::getDescricao).toList();
    }

    private static List<ReferenciaBibliograficaResponse> referencias(
            ProgramaDisciplina programa, CategoriaBibliografia categoria) {
        return programa.getBibliografia().stream()
                .filter(referencia -> referencia.getCategoria() == categoria)
                .sorted(Comparator.comparingInt(ReferenciaBibliografica::getOrdem))
                .map(ReferenciaBibliograficaResponse::de).toList();
    }
}
