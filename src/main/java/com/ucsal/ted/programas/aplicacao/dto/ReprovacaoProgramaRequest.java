package com.ucsal.ted.programas.aplicacao.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReprovacaoProgramaRequest(
        @NotBlank @Size(max = 2000) String justificativa
) {}
