package com.comandas.service;

import com.comandas.domain.enums.*;
import com.comandas.domain.model.*;
import com.comandas.repository.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

public class RelatorioService {
    private final ComandaRepository comandas;
    private final AuditoriaRepository auditoria;
    private final SessaoService sessao;

    public RelatorioService(ComandaRepository c, AuditoriaRepository a, SessaoService s) {
        comandas = c;
        auditoria = a;
        sessao = s;
    }

    private List<Comanda> fechadas(Instant inicio, Instant fim) {
        sessao.exigir(PerfilUsuario.GERENTE, PerfilUsuario.ADMIN);
        if (inicio == null || fim == null || fim.isBefore(inicio))
            throw new IllegalArgumentException("Período inválido.");
        return comandas.listar().stream().filter(c -> c.getStatus() == StatusComanda.FECHADA && c.getEncerradaEm() != null && !c.getEncerradaEm().isBefore(inicio) && !c.getEncerradaEm().isAfter(fim)).toList();
    }

    public BigDecimal faturamento(Instant inicio, Instant fim) {
        return fechadas(inicio, fim).stream().map(Comanda::calcularTotal).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add).setScale(2);
    }

    public Map<String, BigDecimal> desempenhoGarcom(Instant inicio, Instant fim) {
        Map<String, BigDecimal> out = new TreeMap<>();
        for (Comanda c : fechadas(inicio, fim))
            out.merge(c.getGarcom().getMatricula(), c.calcularTotal(), BigDecimal::add);
        return Collections.unmodifiableMap(out);
    }

    public Map<UUID, Integer> produtosMaisVendidos(Instant inicio, Instant fim) {
        Map<UUID, Integer> out = new HashMap<>();
        for (Comanda c : fechadas(inicio, fim))
            for (Pedido p : c.getPedidos())
                if (p.getStatus() == StatusPedido.ATIVO) for (ItemPedido i : p.getItens())
                    out.merge(i.getProduto().getId(), i.getQuantidade(), Integer::sum);
        return Collections.unmodifiableMap(out);
    }

    public Map<UUID, BigDecimal> faturamentoPorCliente(Instant inicio, Instant fim) {
        Map<UUID, BigDecimal> out = new HashMap<>();
        for (Comanda c : fechadas(inicio, fim))
            if (c.getCliente() != null) out.merge(c.getCliente().getId(), c.calcularTotal(), BigDecimal::add);
        return Collections.unmodifiableMap(out);
    }

    public List<AuditoriaLog> auditoria() {
        sessao.exigir(PerfilUsuario.GERENTE, PerfilUsuario.ADMIN);
        return auditoria.listar();
    }
}
