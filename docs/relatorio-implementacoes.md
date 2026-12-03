# Relatório de implementações

Cada implementação tem um resumo, os arquivos e linhas principais e a validação realizada.

## Sessão de login no Redis

O Spring valida a senha no MongoDB e salva a sessão no Redis. Nos próximos acessos, o navegador envia o cookie `SESSION` e o Spring recupera a sessão pelo ID. O logout encerra a sessão. As permissões de empresa e de superusuário são verificadas no MongoDB.

| Arquivo e linha | O que faz |
| --- | --- |
| [pom.xml, linha 27](../backend/chatbot-boot/pom.xml#L27) | Ativa o Spring Session com armazenamento no Redis. |
| [application.yml, linha 21](../backend/chatbot-boot/src/main/resources/application.yml#L21) | Define o prefixo das sessões e o prazo padrão de oito horas de inatividade. |
| [ConfiguracaoSeguranca.java, linha 24](../backend/chatbot-boot/src/main/java/br/com/painel/core/configuration/ConfiguracaoSeguranca.java#L24) | Busca a conta no MongoDB para validar a senha e o estado da conta no login. |
| [ConfiguracaoSessaoPersistente.java, linha 25](../backend/chatbot-boot/src/main/java/br/com/painel/core/configuration/ConfiguracaoSessaoPersistente.java#L25) | Configura o cookie `SESSION` entregue ao navegador. |
| [compose.yml, linha 2](../infra/compose.yml#L2) | Sobe o Redis com volume persistente para o backend. |

A sessão dura oito horas de inatividade por padrão. O prazo pode ser ajustado com `SESSION_TIMEOUT`. Após a troca, quem tinha sessão no MongoDB precisa fazer login novamente.

**Validação.** O [teste de integração](../backend/chatbot-boot/src/test/java/br/com/painel/BaseIntegrationTest.java#L317) verifica o prazo da sessão no Redis, a reutilização do cookie e a remoção da sessão no logout.

## Empresas por estado do bot no MongoDB

A agregação conta quantas empresas têm o bot ativo ou pausado. Quando `bot.ativo` é `true`, a empresa entra no grupo `ATIVO`. Os demais casos, inclusive empresas sem configuração de bot, entram em `PAUSADO`.

1. `$sortByCount` agrupa as empresas pelo estado do bot, conta cada grupo e ordena do maior total para o menor.
2. `$project` devolve os campos `estadoBot` e `totalEmpresas`.

| Arquivo e linha | O que faz |
| --- | --- |
| [EmpresaRepository.java, linha 16](../backend/chatbot-repository/src/main/java/br/com/painel/empresas/repository/EmpresaRepository.java#L16) | Define as duas etapas da agregação. |
| [MetricasAtendimentoService.java, linha 29](../backend/chatbot-service/src/main/java/br/com/painel/superusuario/service/MetricasAtendimentoService.java#L29) | Chama a consulta do repositório. |
| [SuperusuarioResource.java, linha 73](../backend/chatbot-resource/src/main/java/br/com/painel/superusuario/resource/SuperusuarioResource.java#L73) | Disponibiliza a consulta para superusuários. |

No Swagger, execute `GET /api/superusuario/metricas/empresas-por-estado-bot` como superusuário.

**Validação.** O [teste de integração, linha 149](../backend/chatbot-boot/src/test/java/br/com/painel/BaseIntegrationTest.java#L149) confirmou duas empresas no grupo `PAUSADO` e uma no grupo `ATIVO`, além do bloqueio da rota para usuários comuns.

## Empresas e serviços no Neo4j

O grafo mostra quais empresas oferecem serviços em determinada categoria. Ele usa três tipos de vértice (`Empresa`, `Servico` e `Categoria`) e dois tipos de relacionamento (`OFERECE` e `PERTENCE_A`).

```text
(Empresa) -[:OFERECE]-> (Servico) -[:PERTENCE_A]-> (Categoria)
```

O [script Cypher, linha 1](grafo-neo4j.cypher#L1) cria os dados de demonstração. O `MERGE` permite rodar o script novamente com os mesmos dados sem duplicar o grafo. Os registros de demonstração têm IDs próprios e o cadastro das empresas continua no MongoDB.

Para mostrar as empresas e os serviços de manutenção preventiva no Neo4j Browser, rode a consulta abaixo. Ela atravessa os dois tipos de relacionamento em um caminho.

```cypher
MATCH (empresa:Empresa)-[:OFERECE]->(servico:Servico)
      -[:PERTENCE_A]->(categoria:Categoria {id: 'demo-preventiva'})
RETURN empresa.nome AS empresa, servico.nome AS servico
ORDER BY empresa, servico;
```

Com os dados do script, o resultado tem três linhas. A Oficina Aurora oferece revisão e troca de óleo, e o Auto Center Sul oferece troca de óleo. Para mostrar o grafo em vez da tabela, troque o `RETURN` e o `ORDER BY` por `RETURN empresa, servico, categoria;`.

### Consulta do grafo no Java

O backend recebe o ID da categoria e consulta o grafo de demonstração. O cadastro operacional das empresas continua no MongoDB. A consulta Neo4j retorna uma linha por empresa e serviço, em ordem alfabética. Se a categoria não tiver ofertas, a API retorna uma lista vazia.

| Arquivo e linha | O que faz |
| --- | --- |
| [application.yml, linha 2](../backend/chatbot-boot/src/main/resources/application.yml#L2) | Define o endereço, o usuário, a senha e o banco do Neo4j por variáveis de ambiente. |
| [ConfiguracaoNeo4j.java, linha 17](../backend/chatbot-boot/src/main/java/br/com/painel/core/configuration/ConfiguracaoNeo4j.java#L17) | Configura o cliente Java para se conectar ao Neo4j. |
| [GrafoEmpresasRepository.java, linha 28](../backend/chatbot-repository/src/main/java/br/com/painel/empresas/repository/GrafoEmpresasRepository.java#L28) | Executa o Cypher e passa o ID como parâmetro. |
| [GrafoEmpresasService.java, linha 21](../backend/chatbot-service/src/main/java/br/com/painel/empresas/service/GrafoEmpresasService.java#L21) | Valida o ID informado e chama o repositório. |
| [GrafoEmpresasResource.java, linha 31](../backend/chatbot-resource/src/main/java/br/com/painel/superusuario/resource/GrafoEmpresasResource.java#L31) | Publica a rota para superusuários no Swagger. |

Para carregar a demonstração no ambiente local, inicie o Neo4j e execute o script uma vez. Rode os comandos a partir da raiz do projeto.

```bash
docker compose -p chatbot-mongo-local -f infra/compose.local.yml up -d neo4j
docker compose -p chatbot-mongo-local -f infra/compose.local.yml exec -T neo4j \
  cypher-shell -u neo4j -p atendeflow-local < docs/grafo-neo4j.cypher
```

Inicie o backend com `NEO4J_PASSWORD=atendeflow-local`. Esse valor corresponde ao Compose de desenvolvimento. Na configuração geral, o backend também aceita `NEO4J_URI`, `NEO4J_USER` e `NEO4J_DATABASE`.

No [Swagger local](http://localhost:8087/swagger-ui/index.html), entre como superusuário. Execute `GET /api/superusuario/empresas-por-categoria` com `categoriaId=demo-preventiva`. A resposta tem as mesmas três ofertas da consulta acima, com os campos `empresa` e `servico`.

O teste de integração exercita a consulta com dados reais do Neo4j, categoria sem ofertas, ID em branco, acesso de usuário comum e presença da rota no OpenAPI. Com os dados de demonstração carregados, defina `TESTAR_NEO4J=true` para incluir o teste na execução do Maven.
