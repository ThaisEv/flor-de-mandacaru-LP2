package br.com.flordemandacaru.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ClienteCarrinhoTest {

    @Test
    void normalizaEmailERejeitaEmailInvalido() {
        Cliente cliente = cliente("THAIS@EXEMPLO.COM");

        assertEquals("thais@exemplo.com", cliente.getEmail());
        assertThrows(IllegalArgumentException.class, () ->
            cliente.setEmail("email-invalido")
        );
        assertThrows(IllegalArgumentException.class, () ->
            new Cliente("Thais", "sem-arroba", "hash", "85999999999")
        );
    }

    @Test
    void atualizaPerfilEValidaCamposObrigatorios() {
        Cliente cliente = cliente("thais@example.com");
        cliente.atualizarPerfil("Maria", "MARIA@example.com", "85988887777");

        assertEquals("Maria", cliente.getNome());
        assertEquals("maria@example.com", cliente.getEmail());
        assertEquals("85988887777", cliente.getTelefone());
        assertThrows(IllegalArgumentException.class, () ->
            cliente.atualizarPerfil(" ", "maria@example.com", "85988887777")
        );
    }

    @Test
    void validaEnderecoEImpededuplicacaoNoCliente() {
        Cliente cliente = cliente("thais@example.com");
        Endereco endereco = endereco();

        cliente.adicionarEndereco(endereco);
        cliente.adicionarEndereco(endereco);

        assertEquals(1, cliente.getEnderecos().size());
        assertTrue(endereco.validar());
        endereco.setCep("invalido");
        assertFalse(endereco.validar());
    }

    @Test
    void rejeitaRemoverEnderecoDeOutroCliente() {
        Cliente cliente = cliente("thais@example.com");
        assertThrows(IllegalArgumentException.class, () ->
            cliente.removerEndereco(endereco())
        );
    }

    @Test
    void carrinhoSeAssociaAoClienteEImpedeOutroCarrinhoAtivo() {
        Cliente cliente = cliente("thais@example.com");
        Carrinho primeiro = new Carrinho(cliente);

        assertSame(primeiro, cliente.getCarrinho());
        assertThrows(IllegalStateException.class, () -> new Carrinho(cliente));

        cliente.definirCarrinho(null);
        Carrinho segundo = new Carrinho(cliente);
        assertSame(segundo, cliente.getCarrinho());
    }

    @Test
    void carrinhoSomaItensAtualizaQuantidadeEPermiteLimpar() {
        Cliente cliente = cliente("thais@example.com");
        Carrinho carrinho = new Carrinho(cliente);
        ItemCarrinho item = carrinho.adicionarItem(planta(5), 2);

        assertEquals(new BigDecimal("20"), carrinho.calcularTotal());
        carrinho.atualizarQuantidade(item, 3);
        assertEquals(new BigDecimal("30"), carrinho.calcularTotal());

        carrinho.limpar();
        assertTrue(carrinho.getItens().isEmpty());
        assertEquals(BigDecimal.ZERO, carrinho.calcularTotal());
    }

    @Test
    void carrinhoRejeitaQuantidadeSemEstoqueEItemDeOutroCarrinho() {
        Cliente cliente = cliente("thais@example.com");
        Carrinho carrinho = new Carrinho(cliente);
        ItemCarrinho item = carrinho.adicionarItem(planta(2), 1);
        Cliente outroCliente = cliente("outra@example.com");
        ItemCarrinho itemDeOutroCarrinho = new Carrinho(
            outroCliente
        ).adicionarItem(planta(2), 1);

        assertThrows(IllegalStateException.class, () ->
            carrinho.atualizarQuantidade(item, 3)
        );
        assertThrows(IllegalArgumentException.class, () ->
            carrinho.atualizarQuantidade(itemDeOutroCarrinho, 1)
        );
    }

    @Test
    void itemCarrinhoCalculaSubtotalERejeitaPrecoOuQuantidadeInvalidos() {
        ItemCarrinho item = new ItemCarrinho(
            planta(5),
            2,
            BigDecimal.valueOf(4)
        );
        assertEquals(BigDecimal.valueOf(8), item.calcularSubtotal());

        item.setPrecoUnitario(BigDecimal.valueOf(6));
        assertEquals(BigDecimal.valueOf(12), item.calcularSubtotal());
        assertThrows(IllegalArgumentException.class, () ->
            item.setPrecoUnitario(BigDecimal.valueOf(-1))
        );
        assertThrows(IllegalArgumentException.class, () ->
            item.setQuantidade(0)
        );
    }

    private static Cliente cliente(String email) {
        return new Cliente("Thais", email, "hash", "85999999999");
    }

    private static Endereco endereco() {
        return new Endereco(
            "60000-000",
            "Rua das Flores",
            "10",
            null,
            "Centro",
            "Fortaleza",
            "CE"
        );
    }

    private static Planta planta(int estoque) {
        Planta planta = new Planta(
            "Rosa",
            "Rosa de corte",
            BigDecimal.TEN,
            estoque,
            "Rosa alba",
            "moderada",
            "sol",
            "regar",
            "flor",
            true,
            "primavera",
            "perene"
        );
        planta.setCodigo("PLT-001");
        return planta;
    }
}
