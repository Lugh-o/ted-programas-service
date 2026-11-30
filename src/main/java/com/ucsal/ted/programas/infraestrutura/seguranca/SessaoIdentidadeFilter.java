package com.ucsal.ted.programas.infraestrutura.seguranca;

import com.ucsal.ted.programas.infraestrutura.integracao.ServicoIndisponivelException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

final class SessaoIdentidadeFilter extends OncePerRequestFilter {
    private final ValidadorSessao validador;
    private final String nomeCookie;

    SessaoIdentidadeFilter(ValidadorSessao validador, String nomeCookie) {
        this.validador = validador;
        this.nomeCookie = nomeCookie;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String sessao = cookie(request);
        if (sessao != null) {
            try {
                UsuarioAutenticado usuario = validador.validar(sessao, request.getMethod(),
                        request.getHeader("X-CSRF-TOKEN"), request.getHeader("X-Request-ID"));
                var autenticacao = UsernamePasswordAuthenticationToken.authenticated(usuario, null,
                        usuario.perfis().stream().map(perfil -> new SimpleGrantedAuthority("ROLE_" + perfil)).toList());
                SecurityContextHolder.getContext().setAuthentication(autenticacao);
            } catch (ValidadorSessao.SessaoInvalidaException ignored) {
                SecurityContextHolder.clearContext();
            } catch (ValidadorSessao.CsrfInvalidoException e) {
                problema(response, 403, "Token CSRF ausente ou inválido");
                return;
            } catch (ServicoIndisponivelException e) {
                problema(response, 503, "Identidade indisponível; tente novamente");
                return;
            }
        }
        chain.doFilter(request, response);
    }

    private String cookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        for (Cookie cookie : cookies) {
            if (nomeCookie.equals(cookie.getName()) && cookie.getValue() != null && !cookie.getValue().isBlank()) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private static void problema(HttpServletResponse response, int status, String detalhe) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/problem+json");
        response.getWriter().write("{\"status\":" + status + ",\"detail\":\"" + detalhe + "\"}");
    }
}
