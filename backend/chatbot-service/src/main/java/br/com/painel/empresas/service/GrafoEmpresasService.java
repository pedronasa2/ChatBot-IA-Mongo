package br.com.painel.empresas.service;

import br.com.painel.core.model.exception.ErroNegocio;
import br.com.painel.core.model.exception.NegocioException;
import br.com.painel.empresas.model.vo.OfertaPorCategoria;
import br.com.painel.empresas.model.vo.RecomendacaoServico;
import br.com.painel.empresas.repository.GrafoEmpresasRepository;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class GrafoEmpresasService {

    private final GrafoEmpresasRepository grafo;

    public GrafoEmpresasService(GrafoEmpresasRepository grafo) {
        this.grafo = grafo;
    }

    public List<OfertaPorCategoria> buscarPorCategoria(String categoriaId) {
        if (categoriaId.isBlank()) {
            throw new NegocioException(ErroNegocio.DADOS_INVALIDOS, "Informe o ID da categoria.");
        }
        return grafo.buscarPorCategoria(categoriaId.strip());
    }

    public List<RecomendacaoServico> recomendarServicos(String empresaId) {
        if (empresaId.isBlank()) {
            throw new NegocioException(ErroNegocio.DADOS_INVALIDOS, "Informe o ID da empresa.");
        }
        return grafo.recomendarServicos(empresaId.strip());
    }
}
