package br.com.painel.empresas.repository;

import br.com.painel.empresas.model.vo.OfertaPorCategoria;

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
}
