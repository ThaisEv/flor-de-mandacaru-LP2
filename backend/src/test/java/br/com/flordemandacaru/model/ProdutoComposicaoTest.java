package br.com.flordemandacaru.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ProdutoComposicaoTest {

    @Test
    void produtoRejeitaDadosObrigatoriosPrecoEEstoqueInvalidos() {
        assertThrows(IllegalArgumentException.class, () ->
            planta(" ", BigDecimal.TEN, 1)
        );
        assertThrows(NullPointerException.class, () ->
            new Planta(
                "Rosa",
                null,
                BigDecimal.TEN,
                1,
                "Rosa alba",
                "moderada",
                "sol",
                "regar",
                "flor",
                true,
                "primavera",
                "perene"
            )
        );
        assertThrows(IllegalArgumentException.class, () ->
            planta("Rosa", BigDecimal.valueOf(-1), 1)
        );
        assertThrows(IllegalArgumentException.class, () ->
            planta("Rosa", BigDecimal.TEN, -1)
        );
    }

    @Test
    void produtoValidaCodigoIdentificadorEImutabilidadeDoCodigo() {
        Planta planta = planta("Rosa", BigDecimal.TEN, 3);
        planta.setCodigo(" PLT-001 ");
        planta.setCodigo("PLT-001");

        assertEquals("PLT-001", planta.getCodigo());
        assertThrows(IllegalArgumentException.class, () ->
            planta.setCodigo("VAS-001")
        );
        assertThrows(IllegalStateException.class, () ->
            planta.setCodigo("PLT-002")
        );
        assertThrows(IllegalArgumentException.class, () -> planta.setId(0L));
        assertThrows(IllegalArgumentException.class, () ->
            planta.atualizarPreco(BigDecimal.valueOf(-2))
        );
    }

    @Test
    void produtoValidaDisponibilidadeAtivacaoEBaixaEstoque() {
        Planta planta = planta("Rosa", BigDecimal.TEN, 2);
        planta.validarDisponibilidade(2);
        planta.baixarEstoque(1);

        assertEquals(1, planta.getQuantidadeEstoque());
        assertThrows(IllegalArgumentException.class, () ->
            planta.validarDisponibilidade(0)
        );
        assertThrows(IllegalStateException.class, () ->
            planta.baixarEstoque(2)
        );
        planta.desativar();
        assertThrows(IllegalStateException.class, () ->
            planta.validarDisponibilidade(1)
        );
    }

    @Test
    void vasoExigeDimensoesPositivasAoCriarEAtualizar() {
        assertThrows(IllegalArgumentException.class, () ->
            new Vaso(
                "Vaso",
                "Cerâmica",
                BigDecimal.TEN,
                1,
                "barro",
                BigDecimal.ZERO,
                BigDecimal.ONE
            )
        );
        Vaso vaso = new Vaso(
            "Vaso",
            "Cerâmica",
            BigDecimal.TEN,
            1,
            "barro",
            BigDecimal.valueOf(20),
            BigDecimal.valueOf(15)
        );

        assertEquals("VAS-001", vasoComCodigo(vaso, "VAS-001").getCodigo());
        assertThrows(IllegalArgumentException.class, () ->
            vaso.setLargura(null)
        );
    }

    @Test
    void papelELacoValidamPrecoCodigoEDisponibilidade() {
        assertThrows(IllegalArgumentException.class, () ->
            new Papel("Kraft", BigDecimal.valueOf(-1))
        );
        assertThrows(IllegalArgumentException.class, () ->
            new Laco("Cetim", BigDecimal.valueOf(-1))
        );
        Papel papel = new Papel("Kraft", BigDecimal.ONE);
        Laco laco = new Laco("Cetim", BigDecimal.ONE);
        papel.setCodigo("PAP-001");
        laco.setCodigo("LAC-001");
        papel.setAtivo(false);
        laco.setAtivo(false);

        assertThrows(
            IllegalStateException.class,
            papel::validarDisponibilidade
        );
        assertThrows(IllegalStateException.class, laco::validarDisponibilidade);
        assertEquals("PAP-001", papel.getCodigo());
        assertEquals("LAC-001", laco.getCodigo());
    }

    @Test
    void buqueAgrupaComponentesERejeitaProdutosQueNaoSaoPlantas() {
        Buque buque = buque();
        Planta rosa = planta("Rosa", BigDecimal.TEN, 5);

        buque.adicionarComponente(rosa, 2);
        buque.adicionarComponente(rosa, 1);

        assertEquals(1, buque.getComposicao().size());
        assertEquals(3, buque.getComposicao().get(0).getQuantidade());
        assertThrows(IllegalArgumentException.class, () ->
            buque.adicionarComponente(buque, 1)
        );
        assertThrows(IllegalArgumentException.class, () ->
            buque.adicionarComponente(vaso(), 1)
        );
        assertThrows(IllegalStateException.class, () ->
            buque.adicionarComponente(rosa, 3)
        );
    }

    @Test
    void arranjoGerenciaComposicaoVasoEItensImutaveis() {
        Arranjo arranjo = new Arranjo(
            "Arranjo",
            "Flores variadas",
            BigDecimal.TEN,
            3,
            "clássico",
            "médio",
            null
        );
        Planta rosa = planta("Rosa", BigDecimal.TEN, 4);
        arranjo.adicionarComponente(rosa, 2);
        arranjo.adicionarVaso(vaso());

        assertEquals(2, arranjo.getComposicao().get(0).getQuantidade());
        assertThrows(IllegalStateException.class, () ->
            arranjo.adicionarComponente(rosa, 3)
        );
        assertEquals("Vaso", arranjo.getVasoPadrao().getNome());
        assertThrows(UnsupportedOperationException.class, () ->
            arranjo.getComposicao().clear()
        );
        arranjo.removerVaso();
        assertEquals(null, arranjo.getVasoPadrao());
    }

    @Test
    void itemComposicaoRejeitaQuantidadeNaoPositiva() {
        assertThrows(IllegalArgumentException.class, () ->
            new ItemComposicao(planta("Rosa", BigDecimal.TEN, 2), 0)
        );
        ItemComposicao item = new ItemComposicao(
            planta("Rosa", BigDecimal.TEN, 2),
            2
        );
        assertThrows(IllegalArgumentException.class, () ->
            item.atualizarQuantidade(-1)
        );
        item.atualizarQuantidade(3);
        assertEquals(3, item.getQuantidade());
    }

    private static Planta planta(String nome, BigDecimal preco, int estoque) {
        Planta planta = new Planta(
            nome,
            "Rosa de corte",
            preco,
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

    private static Buque buque() {
        Buque buque = new Buque(
            "Buquê",
            "Flores variadas",
            BigDecimal.TEN,
            3,
            "clássico",
            new Papel("Kraft", BigDecimal.ONE),
            new Laco("Cetim", BigDecimal.ONE)
        );
        buque.setCodigo("BUQ-001");
        return buque;
    }

    private static Vaso vaso() {
        return new Vaso(
            "Vaso",
            "Cerâmica",
            BigDecimal.TEN,
            2,
            "barro",
            BigDecimal.valueOf(20),
            BigDecimal.valueOf(15)
        );
    }

    private static Vaso vasoComCodigo(Vaso vaso, String codigo) {
        vaso.setCodigo(codigo);
        return vaso;
    }
}
