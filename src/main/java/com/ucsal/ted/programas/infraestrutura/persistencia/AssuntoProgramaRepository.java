package com.ucsal.ted.programas.infraestrutura.persistencia;

import com.ucsal.ted.programas.dominio.AssuntoPrograma;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;

public interface AssuntoProgramaRepository extends JpaRepository<AssuntoPrograma, Long> {
    boolean existsByChaveNormalizadaIn(Collection<String> chaves);
    boolean existsByChaveNormalizadaInAndProgramaIdNot(Collection<String> chaves, Long programaId);
}
