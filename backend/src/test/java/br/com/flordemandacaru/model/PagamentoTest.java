package br.com.flordemandacaru.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import br.com.flordemandacaru.enums.MetodoPagamento;
import br.com.flordemandacaru.enums.StatusPagamento;
import br.com.flordemandacaru.enums.StatusPedido;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PagamentoTest {

    @Test
    void exigeValorPositivoEMetodo() {
        assertThrows(IllegalArgumentException.class, () ->
            new Pagamento(BigDecimal.ZERO, MetodoPagamento.PIX)
        );
        assertThrows(IllegalArgumentException.class, () ->
            new Pagamento(null, MetodoPagamento.PIX)
        );
        assertThrows(NullPointerException.class, () ->
            new Pagamento(BigDecimal.ONE, null)
        );
    }

    @Test
    void exigeAssociacaoAntesDeProcessarEConfirmacaoAprovaPedido() {
        Pedido pedido = pedidoDeDezReais();
        Pagamento pagamento = new Pagamento(
            BigDecimal.TEN,
            MetodoPagamento.PIX
        );

        assertEquals(StatusPagamento.PENDENTE, pagamento.getStatus());
        assertThrows(IllegalStateException.class, pagamento::processar);

        pedido.adicionarPagamento(pagamento);
        pagamento.processar();
        assertNotNull(pagamento.getDataPagamento());
        pagamento.confirmar();

        assertEquals(StatusPagamento.APROVADO, pagamento.getStatus());
        assertEquals(StatusPedido.PAGO, pedido.getStatus());
        assertThrows(IllegalStateException.class, pagamento::confirmar);
    }

    @Test
    void recusaPagamentoPendenteEImpedeEstorno() {
        Pagamento pagamento = new Pagamento(
            BigDecimal.TEN,
            MetodoPagamento.CARTAO_CREDITO
        );
        pedidoDeDezReais().adicionarPagamento(pagamento);

        pagamento.recusar();

        assertEquals(StatusPagamento.RECUSADO, pagamento.getStatus());
        assertThrows(IllegalStateException.class, pagamento::processar);
        assertThrows(IllegalStateException.class, pagamento::estornar);
    }

    @Test
    void permiteEstornoSomenteDepoisDaAprovacao() {
        Pagamento pagamento = new Pagamento(
            BigDecimal.TEN,
            MetodoPagamento.DINHEIRO
        );
        assertThrows(IllegalStateException.class, pagamento::estornar);

        pedidoDeDezReais().adicionarPagamento(pagamento);
        pagamento.processar();
        pagamento.confirmar();
        pagamento.estornar();

        assertEquals(StatusPagamento.ESTORNADO, pagamento.getStatus());
    }

    @Test
    void pagamentoParcialNaoQuitaPedidoEValorAcimaDoTotalERejeitado() {
        Pedido pedido = pedidoDeDezReais();
        Pagamento parcial = new Pagamento(
            BigDecimal.valueOf(3),
            MetodoPagamento.PIX
        );
        pedido.adicionarPagamento(parcial);
        parcial.processar();
        parcial.confirmar();

        assertEquals(StatusPagamento.APROVADO, parcial.getStatus());
        assertEquals(StatusPedido.AGUARDANDO_PAGAMENTO, pedido.getStatus());

        Pagamento acimaDoTotal = new Pagamento(
            BigDecimal.valueOf(11),
            MetodoPagamento.PIX
        );
        assertThrows(IllegalArgumentException.class, () ->
            pedido.adicionarPagamento(acimaDoTotal)
        );
        assertNull(acimaDoTotal.getPedido());
    }

    @Test
    void pagamentoNaoPodeSerAssociadoADoisPedidos() {
        Pagamento pagamento = new Pagamento(
            BigDecimal.TEN,
            MetodoPagamento.PIX
        );
        pedidoDeDezReais().adicionarPagamento(pagamento);

        assertThrows(IllegalStateException.class, () ->
            pedidoDeDezReais().adicionarPagamento(pagamento)
        );
    }

    private static Pedido pedidoDeDezReais() {
        Cliente cliente = new Cliente(
            "Cliente",
            "cliente@example.com",
            "hash",
            "85999999999"
        );
        Endereco endereco = new Endereco(
            "60000-000",
            "Rua das Flores",
            "10",
            null,
            "Centro",
            "Fortaleza",
            "CE"
        );
        cliente.adicionarEndereco(endereco);

        Planta rosa = new Planta(
            "Rosa",
            "Rosa de corte",
            BigDecimal.TEN,
            5,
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
        Carrinho carrinho = new Carrinho(cliente);
        carrinho.adicionarItem(rosa, 1);
        return Pedido.criarDoCarrinho(carrinho, endereco);
    }
}
