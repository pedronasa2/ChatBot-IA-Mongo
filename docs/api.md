# Contrato HTTP

O painel usa sessão e CSRF nas mutações. A integração de métricas usa token próprio; sessão não substitui essa credencial. Não há CORS aberto.

| Método | Rota | Contrato |
| --- | --- | --- |
| GET | `/api/auth/csrf` | `{token, headerName}` |
| POST | `/api/auth/login` | Formulário com `email`, `senha`; 204 ou 401 |
| GET | `/api/auth/me` | `{email, perfil}`, com `SUPERUSUARIO` ou `USUARIO` |
| POST | `/api/auth/logout` | Invalida sessão; 204 |
| GET | `/api/empresas` | Usuário comum vê sua empresa; superusuário vê todas |
| GET / PUT | `/api/empresas/{id}` | Consulta empresa completa / atualiza dados do negócio |
| PUT | `/api/empresas/{id}/bot` | Atualiza objeto bot e devolve a empresa completa |
| PUT | `/api/superusuario/empresas/{id}/chatwoot` | Atualiza identificadores na empresa; exclusivo do superusuário |
| GET / PUT | `/api/superusuario/prompt-global` | Consulta / atualiza configuração global atual |
| GET | `/api/superusuario/prompt-global/previa/{empresaId}` | Compõe prompt global e configuração atual da empresa |
| GET | `/api/superusuario/metricas` | Totais e gráfico; exclusivo do superusuário |

GET de empresa inclui `bot`, `chatwootAccountId`, `chatwootInboxId` e `revisao`, sem dados de login ou convite. PUT de negócio recebe `nome`, `descricao`, `endereco`, `contato`, `site`, `servicos`, `fusoHorario`, `revisao`. PUT de bot recebe `nome`, `tomVoz`, `usarEmojis`, `instrucoes`, `instrucoesTransferencia`, `revisao`. PUT Chatwoot recebe `chatwootAccountId`, `chatwootInboxId`, `revisao`. IDs Chatwoot são inteiros positivos até o limite seguro de JavaScript; a combinação deve pertencer a uma única empresa.

Esses três editores compartilham a revisão da empresa. Revisão antiga retorna 409. Campos adicionais não concedem privilégio nem alteram empresa, ID ou estado ativo do bot.

A configuração global recebe `promptGlobal`, `complementarConfiguracoesEmpresa` e `revisao`. Não há endpoint de histórico. A prévia não envia mensagens nem publica configurações no n8n.

## Empresa e convite

- `POST /api/superusuario/empresas`: recebe `nome`, `responsavel`, `email`; cria empresa, usuário pendente e convite embutido em transação; 201. Retorna `empresaId`, `email`, `token`, `expiraEm`, `envioSimulado: true`.
- `GET /api/superusuario/empresas/{id}/convite`: destinatário, responsável, validade e estado; nunca retorna token/hash.
- `POST /api/superusuario/empresas/{id}/convite`: renova convite de conta ainda inativa e invalida o token anterior.
- `POST /api/auth/ativar-convite`: público com CSRF; recebe `token`, `email`, `senha`, `confirmacaoSenha`. Ativação e consumo do convite são uma única atualização condicional do usuário; 204. Token expirado, utilizado ou de outro e-mail é recusado.

Não há envio de e-mail nesta versão. O token aleatório tem 256 bits, validade de 48 horas e uso único; somente seu SHA-256 fica no banco. O link de teste usa o fragmento `/#convite=...`. Senha e token não são devolvidos em consultas da empresa.

## Mensagens e gráficos

`POST /api/integracoes/mensagens` exige `X-Token-Metricas` e `Idempotency-Key` (ObjectId de 24 caracteres hexadecimais). Gere o identificador uma vez por mensagem e o reutilize em todas as tentativas. Registre somente depois do envio confirmado:

```json
{
  "empresaId": "UUID da empresa",
  "enviadoEm": "2026-11-04T15:30:12.450Z"
}
```

Novo registro retorna 201 com `registrado: true`; repetição idêntica retorna 200 com `registrado: false`; identificador reutilizado com outro conteúdo retorna 409. Data futura, identificador inválido ou campos ausentes retornam 400. Empresa inexistente retorna 404. O token fica somente no backend e na automação, configurado por `METRICS_INGESTION_TOKEN`.

A consulta de métricas aceita `empresaId`, `de`, `ate` (ISO-8601) e `intervalo` (`minute`, `hour`, `day`). `de` é inclusivo e `ate` exclusivo. Sem datas, usa os últimos 15 minutos, 24 horas ou 30 dias, conforme o agrupamento. Período inválido, futuro ou superior a aproximadamente 1.000 intervalos retorna 400.

A resposta traz `volume: [{inicio, mensagens}]`, `fusoHorario`, `porEmpresa`, totais de mensagens, último minuto, últimas 24 horas, empresas e usuários ativos, última mensagem e instante de atualização. Não há métricas de recebimentos ou erros. O período filtra o gráfico; os cartões e a tabela mantêm os totais e janelas indicados em seus rótulos.

Falhas tratadas retornam `{mensagem}`. Sessão ausente retorna 401; CSRF inválido ou privilégio insuficiente retorna 403; empresa fora do acesso retorna 404. O cookie SESSION é HttpOnly, SameSite=Lax e Secure em produção. O Spring Session guarda no Redis a sessão associada ao identificador do cookie, com prazo padrão de oito horas de inatividade, configurável com `SESSION_TIMEOUT`. Renove CSRF depois de login/logout.

## Relatórios por agregação

As consultas exigem sessão de superusuário e aparecem no Swagger.

| Rota GET | Uso | Pipeline MongoDB |
| --- | --- | --- |
| `/api/superusuario/metricas/mensagens-semana?nomeEmpresa=Oficina%20Aurora%20%28Teste%29` | Retorna `{totalMensagens}` para o nome informado, desde segunda-feira à meia-noite no horário de São Paulo até agora. Retorna zero quando não há resultados. | Parte de `empresas` e usa `$match` pelo nome, `$lookup` dos eventos, `$unwind`, `$match` pela data e `$count`. |
| `/api/superusuario/metricas/situacao-equipes` | Mostra total de funcionários, ativos e inativos por empresa, inclusive empresas sem funcionários. | Parte de `empresas`, associa funcionários com `$lookup` e calcula as contagens por documento com `$filter`, `$size` e `$subtract`. |
| `/api/superusuario/metricas/funcionarios-empresa?nomeEmpresa=Oficina%20Aurora%20%28Teste%29` | Retorna `{totalFuncionarios}` com os usuários de perfil `USUARIO`, ativos e inativos, vinculados às empresas com o nome exato informado. Retorna zero quando não há resultados. | Parte de `empresas`, filtra nome com `$match`, busca usuários com `$lookup`, aplica `$unwind`, filtra perfil com `$match` e conta com `$count`. |
| `/api/superusuario/metricas/empresas-por-estado-bot` | Retorna o total de empresas em cada estado do bot presente nos dados. `bot.ativo: true` equivale a `ATIVO`. Os demais casos entram em `PAUSADO`. | Usa `$sortByCount` para agrupar por estado, contar e ordenar do maior total para o menor. Usa `$project` para nomear os campos da resposta. |

## Histórico de logins com Bloom Filter

O Redis usa uma chave fixa, `atendeflow:uso:logins`, sem expiração automática. Cada login bem-sucedido registra o e-mail com `BF.ADD`. A coleta nessa chave começa com os novos logins. Os filtros diários anteriores continuam sujeitos ao prazo de expiração original.

- `GET /api/superusuario/metricas/login-registrado?email=ana%40example.test` usa `BF.EXISTS` e retorna `possivelmenteFezLogin`. O valor `true` indica presença provável. O valor `false` indica que o e-mail não foi registrado no filtro atual.
- `GET /api/superusuario/metricas/usuarios-unicos` usa `BF.CARD` e retorna `usuariosUnicosEstimados` desde o início da coleta. Logins repetidos contam uma vez. Falsos positivos podem deixar a estimativa abaixo do total real.

As duas rotas exigem sessão de superusuário e retornam 503 quando a coleta está desativada. O Redis também armazena as sessões usadas para acessar essas rotas.

O Compose local inicia o Redis 8 na porta 6379. Use `REDIS_URL` para conectar a outra instância com suporte a Bloom e `BLOOM_LOGIN_ENABLED` para controlar a coleta, habilitada por padrão no perfil local.

Para rodar o teste de integração com Redis local, suba o serviço e execute:

```bash
docker compose -p chatbot-mongo-local -f infra/compose.local.yml up -d redis
TESTAR_REDIS_BLOOM=true mvn -f backend/pom.xml test
```


## Sessões no Redis

O login valida o usuário no MongoDB. Depois da autenticação, o Spring Session grava a sessão no Redis com o prefixo `atendeflow:sessions`. Nas requisições seguintes, o Spring usa o cookie `SESSION` para buscar essa sessão. O logout invalida o registro no Redis.

As permissões de empresa e de superusuário consultam o cadastro atual no MongoDB. O Redis precisa estar disponível para ler e gravar sessões. Ao trocar do MongoDB para o Redis, as sessões existentes no MongoDB exigem novo login.
