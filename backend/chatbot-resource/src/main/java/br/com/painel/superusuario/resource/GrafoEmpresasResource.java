package br.com.painel.superusuario.resource;

import br.com.painel.core.service.security.AcessoSuperusuario;
import br.com.painel.empresas.model.vo.OfertaPorCategoria;
import br.com.painel.empresas.model.vo.RecomendacaoServico;
import br.com.painel.empresas.service.GrafoEmpresasService;


import org.neo4j.driver.exceptions.ServiceUnavailableException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/superusuario")
public class GrafoEmpresasResource {

    private final AcessoSuperusuario acesso;
    private final GrafoEmpresasService grafo;

    public GrafoEmpresasResource(AcessoSuperusuario acesso, GrafoEmpresasService grafo) {
        this.acesso = acesso;
        this.grafo = grafo;
    }

    @GetMapping("/empresas-por-categoria")
    public List<OfertaPorCategoria> buscarPorCategoria(
            Principal usuario,
            @RequestParam String categoriaId) {
        acesso.exigir(usuario);
        try {
            return grafo.buscarPorCategoria(categoriaId);
        } catch (ServiceUnavailableException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Neo4j indisponível.", e);
        }
    }

    @GetMapping("/servicos-recomendados")
    public List<RecomendacaoServico> recomendarServicos(
            Principal usuario, @RequestParam String empresaId) {
        acesso.exigir(usuario);
        try {
            return grafo.recomendarServicos(empresaId);
        } catch (ServiceUnavailableException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Neo4j indisponível.", e);
        }
    }
}
