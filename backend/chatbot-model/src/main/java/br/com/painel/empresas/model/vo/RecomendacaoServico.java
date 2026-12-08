package br.com.painel.empresas.model.vo;

import java.util.List;

public record RecomendacaoServico(
        String servicoId,
        String servico,
        String categoria,
        double pontuacao,
        List<String> empresasSemelhantes) {}
