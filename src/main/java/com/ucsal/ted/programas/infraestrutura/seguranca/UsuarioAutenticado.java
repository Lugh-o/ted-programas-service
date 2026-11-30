package com.ucsal.ted.programas.infraestrutura.seguranca;

import java.util.Set;

public record UsuarioAutenticado(Long id, String nomeCompleto, String email, Set<String> perfis) {
    public boolean possui(String perfil) {
        return perfis.contains(perfil);
    }

    @Override
    public String toString() {
        return email;
    }
}
