package com.ucsal.ted.programas.aplicacao.dto;

import com.ucsal.ted.programas.dominio.CategoriaBibliografia;
import com.ucsal.ted.programas.dominio.ReferenciaBibliografica;

public record ReferenciaBibliograficaResponse(
        Long id, CategoriaBibliografia categoria, Integer ordem,
        String titulo, String subtitulo, String autoria, String edicao,
        String localPublicacao, String editora, Integer anoPublicacao, String link
) {
    public static ReferenciaBibliograficaResponse de(ReferenciaBibliografica referencia) {
        return new ReferenciaBibliograficaResponse(referencia.getId(), referencia.getCategoria(),
                referencia.getOrdem(), referencia.getTitulo(), referencia.getSubtitulo(),
                referencia.getAutoria(), referencia.getEdicao(), referencia.getLocalPublicacao(),
                referencia.getEditora(), referencia.getAnoPublicacao(), referencia.getLink());
    }
}
