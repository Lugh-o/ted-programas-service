package com.ucsal.ted.programas.infraestrutura.integracao;

import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class Dependencias {
    private final ClienteInterno cliente;
    private final String disciplinas;
    private final String cursos;
    private final String docentes;

    public Dependencias(ClienteInterno cliente,
                        @Value("${ted.servicos.disciplinas:http://disciplinas-service}") String disciplinas,
                        @Value("${ted.servicos.cursos:http://cursos-service}") String cursos,
                        @Value("${ted.servicos.docentes:http://docentes-service}") String docentes) {
        this.cliente = cliente;
        this.disciplinas = disciplinas;
        this.cursos = cursos;
        this.docentes = docentes;
    }

    public Optional<DisciplinaResumo> disciplina(Long id) {
        return cliente.buscar(disciplinas + "/internal/disciplinas/{id}", DisciplinaResumo.class, id);
    }

    public Optional<CursoResumo> curso(Long id) {
        return cliente.buscar(cursos + "/internal/cursos/{id}", CursoResumo.class, id);
    }

    public Optional<DocenteResumo> docentePorUsuario(Long usuarioId) {
        return cliente.buscar(docentes + "/internal/docentes/por-usuario/{id}", DocenteResumo.class, usuarioId);
    }
}
