package com.ucsal.ted.programas.aplicacao.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Set;

public record ProgramaCadastroRequest(
        @NotNull @Positive Long disciplinaId,
        @Positive Integer semestreCurso,
        @NotNull Set<@NotNull @Positive Long> preRequisitoIds,
        @NotBlank String objetivo,
        @NotBlank String ementa,
        @NotBlank String competenciasHabilidades,
        @NotEmpty List<@NotBlank @Size(max = 250) String> unidade1,
        @NotEmpty List<@NotBlank @Size(max = 250) String> unidade2,
        @NotBlank String metodologia,
        @NotBlank String processoAvaliacao,
        @NotNull @Size(min = 3, max = 3) List<@NotNull @Valid ReferenciaBibliograficaRequest> bibliografiaBasica,
        @NotNull @Size(min = 5, max = 5) List<@NotNull @Valid ReferenciaBibliograficaRequest> bibliografiaComplementar
) {}
