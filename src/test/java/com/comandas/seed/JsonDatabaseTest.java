package com.comandas.seed;

import com.comandas.domain.enums.StatusComanda;
import com.comandas.domain.model.Comanda;
import com.comandas.domain.model.Produto;
import com.comandas.domain.model.Cliente;
import com.comandas.domain.model.Usuario;
import com.comandas.domain.enums.CategoriaProduto;
import com.comandas.domain.enums.PerfilUsuario;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class JsonDatabaseTest {
    @TempDir
    Path diretorioTemporario;

    @Test
    void persisteERecuperaDadosEEstadosAoReiniciar() {
        Path arquivo = diretorioTemporario.resolve("comandas.json");
        DataSeeder.Aplicacao original = DataSeeder.criar(arquivo);
        Produto produto = original.catalogoService().produtos().stream()
                .filter(p -> p.getNome().equals("Café coado")).findFirst().orElseThrow();
        original.catalogoService().alterarPreco(produto.getId(), new BigDecimal("7.25"));
        produto.atualizarDetalhes("Café filtrado na hora.", CategoriaProduto.BEBIDA);
        Cliente cliente = original.catalogoService().clientes().get(0);
        int pontosAnteriores = cliente.getPontosFidelidade();
        cliente.adicionarPontosFidelidade(12);
        Usuario gerente = original.sessao().usuarios().stream()
                .filter(u -> u.getPerfil() == PerfilUsuario.GERENTE).findFirst().orElseThrow();
        char[] senha = "gerente-seguro-123".toCharArray();
        gerente.configurarSenha(senha);
        original.persistir();

        DataSeeder.Aplicacao recuperada = DataSeeder.criar(arquivo);

        Produto produtoRecuperado = recuperada.catalogoService().produtos().stream()
                .filter(p -> p.getId().equals(produto.getId())).findFirst().orElseThrow();
        assertEquals(new BigDecimal("7.25"), produtoRecuperado.getPreco());
        assertEquals("Café filtrado na hora.", produtoRecuperado.getDescricao());
        assertEquals(CategoriaProduto.BEBIDA, produtoRecuperado.getCategoria());
        Cliente clienteRecuperado = recuperada.catalogoService().clientes().stream()
                .filter(c -> c.getId().equals(cliente.getId())).findFirst().orElseThrow();
        assertEquals("11988881001", clienteRecuperado.getTelefone());
        assertEquals(pontosAnteriores + 12, clienteRecuperado.getPontosFidelidade());
        Usuario gerenteRecuperado = recuperada.sessao().usuarios().stream()
                .filter(u -> u.getId().equals(gerente.getId())).findFirst().orElseThrow();
        assertTrue(gerenteRecuperado.verificarSenha("gerente-seguro-123".toCharArray()));
        assertFalse(gerenteRecuperado.getCredencialPersistida().contains("gerente-seguro-123"));
        assertEquals(8, recuperada.catalogoService().mesas().size());
        assertTrue(recuperada.comandaService().listar().stream()
                .anyMatch(c -> c.getStatus() == StatusComanda.ABERTA));
        assertTrue(recuperada.comandaService().listar().stream()
                .anyMatch(c -> c.getStatus() == StatusComanda.FECHADA));
        assertTrue(recuperada.comandaService().listar().stream()
                .anyMatch(c -> c.getStatus() == StatusComanda.CANCELADA));
        Comanda comandaFechada = recuperada.comandaService().listar().stream()
                .filter(c -> c.getStatus() == StatusComanda.FECHADA).findFirst().orElseThrow();
        assertEquals("PAGO", comandaFechada.getPagamento().orElseThrow().getSituacao().name());
        assertEquals(new BigDecimal("37.90"), recuperada.comandaService().listar().stream()
                .filter(c -> c.getStatus() == StatusComanda.ABERTA)
                .findFirst().map(Comanda::calcularTotal).orElseThrow());
        assertTrue(recuperada.relatorioService().auditoria().stream()
                .anyMatch(log -> log.getAcao().equals("ALTERACAO_PRECO")));
    }
}
