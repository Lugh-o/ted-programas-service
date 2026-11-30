package com.ucsal.ted.programas.infraestrutura.persistencia;

import com.ucsal.ted.programas.dominio.ProgramaDisciplina;
import com.ucsal.ted.programas.dominio.StatusPrograma;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProgramaDisciplinaRepository extends JpaRepository<ProgramaDisciplina, Long> {
    boolean existsByDisciplinaId(Long disciplinaId);
    Optional<ProgramaDisciplina> findByDisciplinaId(Long disciplinaId);
    @Query("select p from ProgramaDisciplina p where p.status = :status and p.ativo = true order by p.criadoEm, p.id")
    List<ProgramaDisciplina> findAtivosByStatus(@Param("status") StatusPrograma status);
    @Query("select p from ProgramaDisciplina p where p.criadoPorUsuarioId = :usuarioId order by p.criadoEm desc, p.id desc")
    List<ProgramaDisciplina> findCriadosPor(@Param("usuarioId") Long usuarioId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ProgramaDisciplina p where p.id = :id")
    Optional<ProgramaDisciplina> buscarParaDecisao(@Param("id") Long id);
}
