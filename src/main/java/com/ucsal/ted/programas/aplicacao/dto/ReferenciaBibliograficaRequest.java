package com.ucsal.ted.programas.aplicacao.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReferenciaBibliograficaRequest(
        @NotBlank @Size(max = 300) String titulo,
        @Size(max = 300) String subtitulo,
        @NotBlank @Size(max = 300) String autoria,
        @Size(max = 50) String edicao,
        @NotBlank @Size(max = 150) String localPublicacao,
        @NotBlank @Size(max = 150) String editora,
        @NotNull @Min(1) @Max(9999) Integer anoPublicacao,
        @Size(max = 1000) String link
) {}
