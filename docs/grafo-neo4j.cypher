CREATE CONSTRAINT empresa_id IF NOT EXISTS
FOR (empresa:Empresa) REQUIRE empresa.id IS UNIQUE;

CREATE CONSTRAINT servico_id IF NOT EXISTS
FOR (servico:Servico) REQUIRE servico.id IS UNIQUE;

CREATE CONSTRAINT categoria_id IF NOT EXISTS
FOR (categoria:Categoria) REQUIRE categoria.id IS UNIQUE;

UNWIND [
  {id: 'demo-oficina-aurora', nome: 'Oficina Aurora (Demo)'},
  {id: 'demo-auto-center-sul', nome: 'Auto Center Sul (Demo)'},
  {id: 'demo-clinica-ipe', nome: 'Clínica Ipê (Demo)'}
] AS dados
MERGE (empresa:Empresa {id: dados.id})
SET empresa.nome = dados.nome;

UNWIND [
  {id: 'demo-preventiva', nome: 'Manutenção preventiva'},
  {id: 'demo-consultas', nome: 'Consultas clínicas'}
] AS dados
MERGE (categoria:Categoria {id: dados.id})
SET categoria.nome = dados.nome;

UNWIND [
  {id: 'demo-troca-oleo', nome: 'Troca de óleo', categoriaId: 'demo-preventiva'},
  {id: 'demo-revisao', nome: 'Revisão', categoriaId: 'demo-preventiva'},
  {id: 'demo-consulta-geral', nome: 'Consulta geral', categoriaId: 'demo-consultas'}
] AS dados
MATCH (categoria:Categoria {id: dados.categoriaId})
MERGE (servico:Servico {id: dados.id})
SET servico.nome = dados.nome
MERGE (servico)-[:PERTENCE_A]->(categoria);

UNWIND [
  {empresaId: 'demo-oficina-aurora', servicoId: 'demo-troca-oleo'},
  {empresaId: 'demo-oficina-aurora', servicoId: 'demo-revisao'},
  {empresaId: 'demo-auto-center-sul', servicoId: 'demo-troca-oleo'},
  {empresaId: 'demo-clinica-ipe', servicoId: 'demo-consulta-geral'}
] AS oferta
MATCH (empresa:Empresa {id: oferta.empresaId})
MATCH (servico:Servico {id: oferta.servicoId})
MERGE (empresa)-[:OFERECE]->(servico);

// Serviços e vizinhos usados na demonstração da recomendação.
MERGE (empresa:Empresa {id: 'demo-oficina-via-norte'})
SET empresa.nome = 'Oficina Via Norte (Demo)';

MERGE (categoria:Categoria {id: 'demo-eletrica'})
SET categoria.nome = 'Elétrica automotiva'
WITH categoria
UNWIND [
  {id: 'demo-diagnostico-eletrico', nome: 'Diagnóstico elétrico'},
  {id: 'demo-troca-bateria', nome: 'Troca de bateria'},
  {id: 'demo-reparo-alternador', nome: 'Reparo de alternador'}
] AS dados
MERGE (servico:Servico {id: dados.id})
SET servico.nome = dados.nome
MERGE (servico)-[:PERTENCE_A]->(categoria);

UNWIND [
  {empresaId: 'demo-oficina-aurora', servicoId: 'demo-diagnostico-eletrico'},
  {empresaId: 'demo-auto-center-sul', servicoId: 'demo-troca-bateria'},
  {empresaId: 'demo-oficina-via-norte', servicoId: 'demo-diagnostico-eletrico'},
  {empresaId: 'demo-oficina-via-norte', servicoId: 'demo-troca-bateria'},
  {empresaId: 'demo-oficina-via-norte', servicoId: 'demo-reparo-alternador'}
] AS oferta
MATCH (empresa:Empresa {id: oferta.empresaId})
MATCH (servico:Servico {id: oferta.servicoId})
MERGE (empresa)-[:OFERECE]->(servico);
