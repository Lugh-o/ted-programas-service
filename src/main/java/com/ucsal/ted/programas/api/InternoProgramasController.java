package com.ucsal.ted.programas.api;

import com.ucsal.ted.programas.aplicacao.ProgramaDisciplinaService;
import com.ucsal.ted.programas.aplicacao.dto.ProgramaResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/programas-disciplinas")
public class InternoProgramasController {
    private final ProgramaDisciplinaService service;

    public InternoProgramasController(ProgramaDisciplinaService service) { this.service = service; }

    @GetMapping("/{id}")
    public ProgramaResponse buscar(@PathVariable Long id) { return service.buscarInterno(id); }

    @GetMapping("/validados")
    public List<ProgramaResponse> validados() { return service.listarValidados(); }

    @GetMapping("/por-autor")
    public List<ProgramaResponse> porAutor(@RequestParam Long usuarioId) {
        return service.listarPorAutorInterno(usuarioId);
    }
}
