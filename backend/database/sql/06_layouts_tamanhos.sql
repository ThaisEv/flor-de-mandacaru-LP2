-- Flor de Mandacaru
-- 06_layouts_tamanhos.sql
-- Completa as coordenadas que faltavam para os tamanhos de buquê.
-- Mantém as cinco coordenadas do tamanho P já definidas no DER.

BEGIN;

-- PP: uma flor central.
INSERT INTO posicao_buque (tamanho_buque_id, ordem_selecao, linha, coluna)
SELECT id, 1, 1, 1 FROM tamanho_buque WHERE codigo = 'PP'
ON CONFLICT (tamanho_buque_id, ordem_selecao) DO NOTHING;

-- M: sete posições em uma composição compacta, com o centro primeiro.
INSERT INTO posicao_buque (tamanho_buque_id, ordem_selecao, linha, coluna)
SELECT tb.id, p.ordem, p.linha, p.coluna
FROM tamanho_buque tb
CROSS JOIN (VALUES
    (1,3,3),(2,2,3),(3,3,2),(4,3,4),(5,4,3),(6,2,2),(7,2,4)
) AS p(ordem,linha,coluna)
WHERE tb.codigo = 'M'
ON CONFLICT (tamanho_buque_id, ordem_selecao) DO NOTHING;

-- G: grade 3 x 5, preenchida da linha central para fora.
INSERT INTO posicao_buque (tamanho_buque_id, ordem_selecao, linha, coluna)
SELECT tb.id, p.ordem, p.linha, p.coluna
FROM tamanho_buque tb
CROSS JOIN (VALUES
    (1,2,3),(2,2,2),(3,2,4),(4,1,3),(5,3,3),
    (6,1,2),(7,1,4),(8,3,2),(9,3,4),(10,2,1),
    (11,2,5),(12,1,1),(13,1,5),(14,3,1),(15,3,5)
) AS p(ordem,linha,coluna)
WHERE tb.codigo = 'G'
ON CONFLICT (tamanho_buque_id, ordem_selecao) DO NOTHING;

-- GG: grade 4 x 5, do miolo para as bordas.
INSERT INTO posicao_buque (tamanho_buque_id, ordem_selecao, linha, coluna)
SELECT tb.id, p.ordem, p.linha, p.coluna
FROM tamanho_buque tb
CROSS JOIN (VALUES
    (1,2,3),(2,2,2),(3,2,4),(4,3,3),(5,3,2),
    (6,3,4),(7,1,3),(8,4,3),(9,1,2),(10,1,4),
    (11,4,2),(12,4,4),(13,2,1),(14,2,5),(15,3,1),
    (16,3,5),(17,1,1),(18,1,5),(19,4,1),(20,4,5)
) AS p(ordem,linha,coluna)
WHERE tb.codigo = 'GG'
ON CONFLICT (tamanho_buque_id, ordem_selecao) DO NOTHING;

COMMIT;
