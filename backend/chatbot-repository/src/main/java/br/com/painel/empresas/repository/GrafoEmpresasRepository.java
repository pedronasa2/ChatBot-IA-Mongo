package br.com.painel.empresas.repository;

import br.com.painel.empresas.model.vo.OfertaPorCategoria;
import br.com.painel.empresas.model.vo.RecomendacaoServico;

import org.neo4j.driver.Driver;
import org.neo4j.driver.QueryConfig;
import org.neo4j.driver.RoutingControl;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class GrafoEmpresasRepository {

    private final Driver neo4j;
    private final QueryConfig configuracao;

    public GrafoEmpresasRepository(Driver neo4j, @Value("${painel.grafo.banco}") String banco) {
        this.neo4j = neo4j;
        this.configuracao = QueryConfig.builder()
                .withDatabase(banco)
                .withRouting(RoutingControl.READ)
                .build();
    }

    public List<OfertaPorCategoria> buscarPorCategoria(String categoriaId) {
        var resultado = neo4j.executableQuery("""
                MATCH (empresa:Empresa)-[:OFERECE]->(servico:Servico)
                      -[:PERTENCE_A]->(:Categoria {id: $categoriaId})
                RETURN empresa.nome AS empresa, servico.nome AS servico
                ORDER BY empresa, servico
                """)
                .withParameters(Map.of("categoriaId", categoriaId))
                .withConfig(configuracao)
                .execute();

        return resultado.records().stream()
                .map(linha -> new OfertaPorCategoria(
                        linha.get("empresa").asString(), linha.get("servico").asString()))
                .toList();
    }

    public List<RecomendacaoServico> recomendarServicos(String empresaId) {
        var resultado = neo4j.executableQuery("""
                MATCH (origem:Empresa {id: $empresaId})-[:OFERECE]->(comum:Servico)
                      <-[:OFERECE]-(vizinha:Empresa)
                WHERE vizinha <> origem
                WITH origem, vizinha, count(DISTINCT comum) AS emComum
                WITH origem, vizinha, toFloat(emComum) / (
                    COUNT { MATCH (origem)-[:OFERECE]->(s:Servico) RETURN DISTINCT s } +
                    COUNT { MATCH (vizinha)-[:OFERECE]->(s:Servico) RETURN DISTINCT s } - emComum
                ) AS similaridade
                MATCH (vizinha)-[:OFERECE]->(sugestao:Servico)-[:PERTENCE_A]->(categoria:Categoria)
                WHERE NOT (origem)-[:OFERECE]->(sugestao)
                WITH DISTINCT sugestao, categoria, vizinha, similaridade
                ORDER BY vizinha.nome, vizinha.id
                WITH sugestao, categoria, sum(similaridade) AS pontuacao,
                     collect(vizinha.nome) AS empresasSemelhantes
                ORDER BY pontuacao DESC, sugestao.nome, sugestao.id, categoria.id
                LIMIT 10
                RETURN sugestao.id AS servicoId, sugestao.nome AS servico, categoria.nome AS categoria,
                       round(pontuacao, 4) AS pontuacao, empresasSemelhantes
                """)
                .withParameters(Map.of("empresaId", empresaId))
                .withConfig(configuracao)
                .execute();

        return resultado.records().stream()
                .map(linha -> new RecomendacaoServico(
                        linha.get("servicoId").asString(),
                        linha.get("servico").asString(),
                        linha.get("categoria").asString(),
                        linha.get("pontuacao").asDouble(),
                        linha.get("empresasSemelhantes").asList(valor -> valor.asString())))
                .toList();
    }
}
