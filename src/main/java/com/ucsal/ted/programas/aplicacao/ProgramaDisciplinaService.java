package com.ucsal.ted.programas.aplicacao;

import com.ucsal.ted.programas.aplicacao.dto.*;
import com.ucsal.ted.programas.dominio.*;
import com.ucsal.ted.programas.infraestrutura.auditoria.AuditoriaOutbox;
import com.ucsal.ted.programas.infraestrutura.integracao.*;
import com.ucsal.ted.programas.infraestrutura.persistencia.*;
import com.ucsal.ted.programas.infraestrutura.seguranca.UsuarioAutenticado;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProgramaDisciplinaService {
    private final ProgramaDisciplinaRepository programas;
    private final AssuntoProgramaRepository assuntos;
    private final Dependencias dependencias;
    private final AuditoriaOutbox auditoria;

    public ProgramaDisciplinaService(ProgramaDisciplinaRepository programas,
                                     AssuntoProgramaRepository assuntos, Dependencias dependencias,
                                     AuditoriaOutbox auditoria) {
        this.programas = programas;
        this.assuntos = assuntos;
        this.dependencias = dependencias;
        this.auditoria = auditoria;
    }

    @Transactional
    public ProgramaResponse cadastrar(ProgramaCadastroRequest request, Authentication auth) {
        var disciplina = disciplinaAtiva(request.disciplinaId());
        verificarPermissao(auth, disciplina);
        if (programas.existsByDisciplinaId(disciplina.id())) conflito("A disciplina já possui um programa cadastrado");
        Set<Long> pre = preRequisitos(request.preRequisitoIds(), disciplina);
        validarAssuntos(request.unidade1(), request.unidade2(), null);
        var programa = new ProgramaDisciplina(disciplina.id(), request.semestreCurso(), pre,
                request.objetivo(), request.ementa(), request.competenciasHabilidades(),
                request.metodologia(), request.processoAvaliacao(), usuario(auth).email(), usuario(auth).id());
        preencher(programa, request);
        ProgramaResponse resposta = salvar(programa);
        auditoria.registrar("CADASTRO", "POST", "/api/programas-disciplinas", resposta.id(), 201);
        return resposta;
    }

    @Transactional(readOnly = true)
    public ProgramaResponse buscar(Long id, Authentication auth) {
        var programa = programas.findById(id).orElseThrow(() -> naoEncontrado());
        verificarConsulta(auth, programa);
        return ProgramaResponse.de(programa);
    }

    @Transactional(readOnly = true)
    public ProgramaResponse buscarPorDisciplina(Long disciplinaId, Authentication auth) {
        var programa = programas.findByDisciplinaId(disciplinaId).orElseThrow(() -> naoEncontrado());
        verificarConsulta(auth, programa);
        return ProgramaResponse.de(programa);
    }

    @Transactional
    public ProgramaResponse atualizar(Long id, ProgramaCadastroRequest request, Authentication auth) {
        var programa = buscarBloqueado(id);
        verificarAutor(auth, programa);
        if (!programa.getDisciplinaId().equals(request.disciplinaId()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Não é possível alterar a disciplina de um programa");
        if (programa.isAtivo() && (programa.getStatus() == StatusPrograma.EM_ANALISE ||
                programa.getStatus() == StatusPrograma.VALIDADO))
            conflito("Programa em análise ou validado deve ser inativado antes de nova edição");
        var disciplina = disciplinaAtiva(programa.getDisciplinaId());
        verificarPermissao(auth, disciplina);
        var pre = preRequisitos(request.preRequisitoIds(), disciplina);
        validarAssuntos(request.unidade1(), request.unidade2(), id);
        programa.limparConteudo();
        programas.flush();
        programa.atualizarDados(request.semestreCurso(), pre, request.objetivo(), request.ementa(),
                request.competenciasHabilidades(), request.metodologia(), request.processoAvaliacao());
        preencher(programa, request);
        ProgramaResponse resposta = salvar(programa);
        auditoria.registrar("ALTERACAO", "PUT", "/api/programas-disciplinas/{id}", id, 200);
        return resposta;
    }

    @Transactional
    public void inativar(Long id, Authentication auth) {
        var programa = buscarBloqueado(id);
        verificarAutor(auth, programa);
        verificarPermissao(auth, disciplina(programa.getDisciplinaId()));
        if (!programa.isAtivo()) conflito("Programa já está inativo");
        programa.inativar();
        programas.saveAndFlush(programa);
        auditoria.registrar("REMOCAO", "DELETE", "/api/programas-disciplinas/{id}", id, 204);
    }

    @Transactional(readOnly = true)
    public List<ProgramaResponse> listarAguardando(Authentication auth) {
        return programas.findAtivosByStatus(StatusPrograma.AGUARDANDO).stream()
                .filter(p -> podeRevisar(auth, p)).map(ProgramaResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public List<ProgramaResponse> listarValidados() {
        return programas.findAtivosByStatus(StatusPrograma.VALIDADO).stream().map(ProgramaResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public List<ProgramaResponse> listarMeus(Authentication auth) {
        return programas.findCriadosPor(usuario(auth).id()).stream().map(ProgramaResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public ProgramaResponse buscarInterno(Long id) {
        return ProgramaResponse.de(programas.findById(id).orElseThrow(() -> naoEncontrado()));
    }

    @Transactional(readOnly = true)
    public List<ProgramaResponse> listarPorAutorInterno(Long usuarioId) {
        return programas.findCriadosPor(usuarioId).stream().map(ProgramaResponse::de).toList();
    }

    @Transactional
    public ProgramaResponse iniciarAnalise(Long id, Authentication auth) {
        var programa = buscarBloqueado(id);
        verificarAtivo(programa);
        verificarRevisor(auth, programa);
        if (programa.getStatus() != StatusPrograma.AGUARDANDO) conflito("Programa não está aguardando análise");
        programa.iniciarAnalise(usuario(auth).email(), usuario(auth).id());
        ProgramaResponse resposta = salvar(programa);
        auditoria.registrar("ALTERACAO", "PATCH", "/api/programas-disciplinas/{id}/iniciar-analise", id, 200);
        return resposta;
    }

    @Transactional
    public ProgramaResponse aprovar(Long id, Authentication auth) {
        var programa = buscarBloqueado(id);
        verificarAtivo(programa);
        verificarRevisor(auth, programa);
        verificarDecisao(auth, programa);
        programa.aprovar(usuario(auth).email());
        ProgramaResponse resposta = salvar(programa);
        auditoria.registrar("ALTERACAO", "PATCH", "/api/programas-disciplinas/{id}/aprovar", id, 200);
        return resposta;
    }

    @Transactional
    public ProgramaResponse reprovar(Long id, String justificativa, Authentication auth) {
        var programa = buscarBloqueado(id);
        verificarAtivo(programa);
        verificarRevisor(auth, programa);
        verificarDecisao(auth, programa);
        programa.reprovar(usuario(auth).email(), justificativa);
        ProgramaResponse resposta = salvar(programa);
        auditoria.registrar("ALTERACAO", "PATCH", "/api/programas-disciplinas/{id}/reprovar", id, 200);
        return resposta;
    }

    private ProgramaResponse salvar(ProgramaDisciplina programa) {
        try { return ProgramaResponse.de(programas.saveAndFlush(programa)); }
        catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Disciplina ou assunto já cadastrado", e);
        }
    }

    private ProgramaDisciplina buscarBloqueado(Long id) {
        return programas.buscarParaDecisao(id).orElseThrow(() -> naoEncontrado());
    }

    private static ResponseStatusException naoEncontrado() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Programa da disciplina não encontrado");
    }

    private static void conflito(String mensagem) { throw new ResponseStatusException(HttpStatus.CONFLICT, mensagem); }

    private static UsuarioAutenticado usuario(Authentication auth) {
        return (UsuarioAutenticado) auth.getPrincipal();
    }

    private static boolean administrador(Authentication auth) { return usuario(auth).possui("ADMINISTRADOR"); }

    private void verificarAtivo(ProgramaDisciplina programa) {
        if (!programa.isAtivo()) conflito("Programa inativo");
    }

    private void verificarAutor(Authentication auth, ProgramaDisciplina programa) {
        if (!administrador(auth) && !usuario(auth).id().equals(programa.getCriadoPorUsuarioId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Somente o autor ou administrador pode alterar o programa");
    }

    private void verificarConsulta(Authentication auth, ProgramaDisciplina programa) {
        if (!programa.isAtivo()) {
            if (!administrador(auth) && !usuario(auth).id().equals(programa.getCriadoPorUsuarioId())) throw naoEncontrado();
        } else if (programa.getStatus() != StatusPrograma.VALIDADO) {
            verificarPermissao(auth, disciplinaAtiva(programa.getDisciplinaId()));
        }
    }

    private DisciplinaResumo disciplinaAtiva(Long id) {
        var disciplina = disciplina(id);
        if (!disciplina.ativo() || !"ATIVA".equals(disciplina.status()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Disciplina inativa");
        var curso = dependencias.curso(disciplina.cursoId()).orElseThrow(() ->
                new ServicoIndisponivelException("Curso da disciplina não encontrado"));
        if (!curso.ativo()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Curso, centro ou IES inativos");
        return disciplina;
    }

    private DisciplinaResumo disciplina(Long id) {
        return dependencias.disciplina(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.BAD_REQUEST, "Disciplina não encontrada"));
    }

    private Set<Long> preRequisitos(Set<Long> ids, DisciplinaResumo disciplina) {
        if (ids.contains(disciplina.id())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "A disciplina não pode ser pré-requisito de si mesma");
        for (Long id : ids) disciplinaAtiva(id);
        return new LinkedHashSet<>(ids);
    }

    private void verificarPermissao(Authentication auth, DisciplinaResumo disciplina) {
        if (administrador(auth)) return;
        var curso = dependencias.curso(disciplina.cursoId()).orElseThrow(() ->
                new ServicoIndisponivelException("Curso da disciplina não encontrado"));
        var docente = docente(auth);
        if (!curso.centroAcademicoId().equals(docente.centroId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Docente não vinculado ao centro da disciplina");
    }

    private DocenteResumo docente(Authentication auth) {
        try {
            var docente = dependencias.docentePorUsuario(usuario(auth).id()).orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.FORBIDDEN, "Docente ativo não encontrado"));
            if (!"ATIVO".equals(docente.status()))
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Docente inativo");
            return docente;
        } catch (ClienteInterno.ConflitoInternoException e) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Docente indisponível para esta operação");
        }
    }

    private boolean podeRevisar(Authentication auth, ProgramaDisciplina programa) {
        if (administrador(auth)) return true;
        if (usuario(auth).id().equals(programa.getCriadoPorUsuarioId())) return false;
        var disciplina = dependencias.disciplina(programa.getDisciplinaId());
        if (disciplina.isEmpty() || !disciplina.get().ativo() || !"ATIVA".equals(disciplina.get().status()))
            return false;
        var curso = dependencias.curso(disciplina.get().cursoId()).orElseThrow(() ->
                new ServicoIndisponivelException("Curso da disciplina não encontrado"));
        if (!curso.ativo()) return false;
        try {
            var docente = docente(auth);
            return docente.id().equals(curso.centroCoordenadorDocenteId()) &&
                    docente.centroId().equals(curso.centroAcademicoId());
        } catch (ResponseStatusException e) {
            if (e.getStatusCode() == HttpStatus.FORBIDDEN) return false;
            throw e;
        }
    }

    private void verificarRevisor(Authentication auth, ProgramaDisciplina programa) {
        if (!administrador(auth) && usuario(auth).id().equals(programa.getCriadoPorUsuarioId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "O autor não pode revisar o próprio programa");
        disciplinaAtiva(programa.getDisciplinaId());
        if (!podeRevisar(auth, programa)) throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "A revisão exige outro docente ativo coordenador do centro ou administrador");
    }

    private void verificarDecisao(Authentication auth, ProgramaDisciplina programa) {
        if (programa.getStatus() != StatusPrograma.AGUARDANDO && programa.getStatus() != StatusPrograma.EM_ANALISE)
            conflito("Programa já recebeu uma decisão");
        if (programa.getStatus() == StatusPrograma.EM_ANALISE && !administrador(auth) &&
                !usuario(auth).id().equals(programa.getEmAnalisePorUsuarioId()))
            conflito("Programa está em análise por outro docente");
    }

    private void validarAssuntos(List<String> unidade1, List<String> unidade2, Long ignorar) {
        Set<String> chaves = new HashSet<>();
        for (String descricao : unidade1) if (!chaves.add(AssuntoPrograma.normalizar(descricao))) conflito("Assunto repetido");
        for (String descricao : unidade2) if (!chaves.add(AssuntoPrograma.normalizar(descricao))) conflito("Assunto repetido");
        boolean existe = ignorar == null ? assuntos.existsByChaveNormalizadaIn(chaves)
                : assuntos.existsByChaveNormalizadaInAndProgramaIdNot(chaves, ignorar);
        if (existe) conflito("Assunto já cadastrado em outra disciplina");
    }

    private void preencher(ProgramaDisciplina programa, ProgramaCadastroRequest request) {
        for (int i = 0; i < request.unidade1().size(); i++)
            programa.adicionarAssunto(UnidadePrograma.PRIMEIRA, i + 1, request.unidade1().get(i));
        for (int i = 0; i < request.unidade2().size(); i++)
            programa.adicionarAssunto(UnidadePrograma.SEGUNDA, i + 1, request.unidade2().get(i));
        referencias(programa, CategoriaBibliografia.BASICA, request.bibliografiaBasica());
        referencias(programa, CategoriaBibliografia.COMPLEMENTAR, request.bibliografiaComplementar());
    }

    private void referencias(ProgramaDisciplina programa, CategoriaBibliografia categoria,
                             List<ReferenciaBibliograficaRequest> lista) {
        for (int i = 0; i < lista.size(); i++) {
            var r = lista.get(i);
            programa.adicionarReferencia(categoria, i + 1, r.titulo(), r.subtitulo(), r.autoria(),
                    r.edicao(), r.localPublicacao(), r.editora(), r.anoPublicacao(), r.link());
        }
    }
}
