package com.ucsal.ted.programas.api;

import com.ucsal.ted.programas.aplicacao.ProgramaDisciplinaService;
import com.ucsal.ted.programas.aplicacao.dto.ProgramaCadastroRequest;
import com.ucsal.ted.programas.aplicacao.dto.ProgramaResponse;
import com.ucsal.ted.programas.aplicacao.dto.ReprovacaoProgramaRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/programas-disciplinas")
public class ProgramaDisciplinaController {
    private final ProgramaDisciplinaService service;

    public ProgramaDisciplinaController(ProgramaDisciplinaService service) { this.service = service; }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'USUARIO')")
    public ResponseEntity<ProgramaResponse> cadastrar(@Valid @RequestBody ProgramaCadastroRequest request,
                                                       Authentication autenticacao) {
        ProgramaResponse response = service.cadastrar(request, autenticacao);
        return ResponseEntity.created(URI.create("/api/programas-disciplinas/" + response.id()))
                .body(response);
    }

    @GetMapping("/{id}")
    public ProgramaResponse buscar(@PathVariable Long id, Authentication autenticacao) {
        return service.buscar(id, autenticacao);
    }

    @GetMapping("/disciplina/{disciplinaId}")
    public ProgramaResponse buscarPorDisciplina(@PathVariable Long disciplinaId,
                                                 Authentication autenticacao) {
        return service.buscarPorDisciplina(disciplinaId, autenticacao);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'USUARIO')")
    public ProgramaResponse atualizar(@PathVariable Long id,
                                      @Valid @RequestBody ProgramaCadastroRequest request,
                                      Authentication autenticacao) {
        return service.atualizar(id, request, autenticacao);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'USUARIO')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void inativar(@PathVariable Long id, Authentication autenticacao) {
        service.inativar(id, autenticacao);
    }

    @GetMapping("/aguardando")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'COLABORADOR')")
    public List<ProgramaResponse> listarAguardando(Authentication autenticacao) {
        return service.listarAguardando(autenticacao);
    }

    @GetMapping("/validados")
    public List<ProgramaResponse> listarValidados() {
        return service.listarValidados();
    }

    @GetMapping("/meus")
    public List<ProgramaResponse> listarMeus(Authentication autenticacao) {
        return service.listarMeus(autenticacao);
    }

    @PatchMapping("/{id}/iniciar-analise")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'COLABORADOR')")
    public ProgramaResponse iniciarAnalise(@PathVariable Long id, Authentication autenticacao) {
        return service.iniciarAnalise(id, autenticacao);
    }

    @PatchMapping("/{id}/aprovar")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'COLABORADOR')")
    public ProgramaResponse aprovar(@PathVariable Long id, Authentication autenticacao) {
        return service.aprovar(id, autenticacao);
    }

    @PatchMapping("/{id}/reprovar")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'COLABORADOR')")
    public ProgramaResponse reprovar(@PathVariable Long id,
                                     @Valid @RequestBody ReprovacaoProgramaRequest request,
                                     Authentication autenticacao) {
        return service.reprovar(id, request.justificativa(), autenticacao);
    }
}
