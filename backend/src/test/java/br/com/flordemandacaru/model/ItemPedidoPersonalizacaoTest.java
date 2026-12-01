package br.com.flordemandacaru.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ItemPedidoPersonalizacaoTest {

    @Test
    void itemPedidoCalculaSubtotalEPreservaSnapshotDoProduto() {
        Planta rosa = planta();
        ItemPedido item = new ItemPedido(rosa, 3, BigDecimal.valueOf(12), null);
        rosa.setNome("Nome novo");

        assertEquals("PLT-001", item.getProdutoCodigoSnapshot());
        assertEquals("Rosa", item.getProdutoNomeSnapshot());
        assertEquals(BigDecimal.valueOf(36), item.calcularSubtotal());
        assertEquals(BigDecimal.valueOf(36), item.getSubtotal());
    }

    @Test
    void restauracaoPermiteSnapshotSemReferenciaVivaEValidaEntradas() {
        ItemPedido item = ItemPedido.restaurar(
            null,
            "PLT-009",
            "Rosa antiga",
            2,
            BigDecimal.valueOf(7),
            null
        );

        assertFalse(item.getProduto().isPresent());
        assertEquals(BigDecimal.valueOf(14), item.getSubtotal());
        assertThrows(IllegalArgumentException.class, () ->
            ItemPedido.restaurar(null, " ", "Rosa", 1, BigDecimal.ONE, null)
        );
        assertThrows(IllegalArgumentException.class, () ->
            ItemPedido.restaurar(
                null,
                "PLT-009",
                "Rosa",
                0,
                BigDecimal.ONE,
                null
            )
        );
        assertThrows(IllegalArgumentException.class, () ->
            ItemPedido.restaurar(
                null,
                "PLT-009",
                "Rosa",
                1,
                BigDecimal.valueOf(-1),
                null
            )
        );
    }

    @Test
    void copiaItemCarrinhoParaSnapshotDePedido() {
        ItemCarrinho doCarrinho = new ItemCarrinho(
            planta(),
            2,
            BigDecimal.valueOf(8)
        );
        ItemPedido doPedido = ItemPedido.copiarDe(doCarrinho);

        assertEquals("PLT-001", doPedido.getProdutoCodigoSnapshot());
        assertEquals(2, doPedido.getQuantidade());
        assertEquals(BigDecimal.valueOf(16), doPedido.getSubtotal());
    }

    @Test
    void itemPersonalizacaoAgrupadoCalculaSubtotalEValidaQuantidade() {
        ItemPersonalizacao item = new ItemPersonalizacao(
            planta(),
            3,
            BigDecimal.valueOf(2)
        );

        assertEquals(BigDecimal.valueOf(6), item.calcularSubtotal());
        assertThrows(IllegalArgumentException.class, () ->
            item.atualizarQuantidade(0)
        );
        assertThrows(IllegalArgumentException.class, () ->
            item.atualizarPrecoUnitario(null)
        );
        item.atualizarQuantidade(4);
        assertEquals(4, item.getQuantidade());
        assertEquals(BigDecimal.valueOf(8), item.calcularSubtotal());
    }

    @Test
    void itemPersonalizacaoPosicionadoRepresentaUmaFlor() {
        PosicaoBuque posicao = new PosicaoBuque(1, 1, 1);
        ItemPersonalizacao item = new ItemPersonalizacao(
            planta(),
            posicao,
            BigDecimal.TEN
        );

        assertEquals(posicao, item.getPosicao());
        assertEquals(1, item.getQuantidade());
        assertThrows(IllegalArgumentException.class, () ->
            item.atualizarQuantidade(2)
        );
        assertThrows(NullPointerException.class, () ->
            new ItemPersonalizacao(
                planta(),
                (PosicaoBuque) null,
                BigDecimal.ONE
            )
        );
    }

    private static Planta planta() {
        Planta rosa = new Planta(
            "Rosa",
            "Rosa de corte",
            BigDecimal.TEN,
            10,
            "Rosa alba",
            "moderada",
            "sol",
            "regar",
            "flor",
            true,
            "primavera",
            "perene"
        );
        rosa.setCodigo("PLT-001");
        return rosa;
    }
}
