-- Sequências de negócio independentes do ID técnico. Sequências PostgreSQL
-- são atômicas e não reutilizam valores após exclusões ou rollback.
BEGIN;
CREATE SEQUENCE IF NOT EXISTS codigo_plt_seq START 1;
CREATE SEQUENCE IF NOT EXISTS codigo_vas_seq START 1;
CREATE SEQUENCE IF NOT EXISTS codigo_buq_seq START 1;
CREATE SEQUENCE IF NOT EXISTS codigo_arr_seq START 1;
CREATE SEQUENCE IF NOT EXISTS codigo_pap_seq START 1;
CREATE SEQUENCE IF NOT EXISTS codigo_lac_seq START 1;
SELECT setval('codigo_plt_seq', GREATEST(COALESCE((SELECT max(substring(codigo from 5)::bigint) FROM produto WHERE codigo ~ '^PLT-[0-9]+$'),0),1), COALESCE((SELECT max(substring(codigo from 5)::bigint) FROM produto WHERE codigo ~ '^PLT-[0-9]+$'),0)>0);
SELECT setval('codigo_vas_seq', GREATEST(COALESCE((SELECT max(substring(codigo from 5)::bigint) FROM produto WHERE codigo ~ '^VAS-[0-9]+$'),0),1), COALESCE((SELECT max(substring(codigo from 5)::bigint) FROM produto WHERE codigo ~ '^VAS-[0-9]+$'),0)>0);
SELECT setval('codigo_buq_seq', GREATEST(COALESCE((SELECT max(substring(codigo from 5)::bigint) FROM produto WHERE codigo ~ '^BUQ-[0-9]+$'),0),1), COALESCE((SELECT max(substring(codigo from 5)::bigint) FROM produto WHERE codigo ~ '^BUQ-[0-9]+$'),0)>0);
SELECT setval('codigo_arr_seq', GREATEST(COALESCE((SELECT max(substring(codigo from 5)::bigint) FROM produto WHERE codigo ~ '^ARR-[0-9]+$'),0),1), COALESCE((SELECT max(substring(codigo from 5)::bigint) FROM produto WHERE codigo ~ '^ARR-[0-9]+$'),0)>0);
SELECT setval('codigo_pap_seq', GREATEST(COALESCE((SELECT max(substring(codigo from 5)::bigint) FROM papel WHERE codigo ~ '^PAP-[0-9]+$'),0),1), COALESCE((SELECT max(substring(codigo from 5)::bigint) FROM papel WHERE codigo ~ '^PAP-[0-9]+$'),0)>0);
SELECT setval('codigo_lac_seq', GREATEST(COALESCE((SELECT max(substring(codigo from 5)::bigint) FROM laco WHERE codigo ~ '^LAC-[0-9]+$'),0),1), COALESCE((SELECT max(substring(codigo from 5)::bigint) FROM laco WHERE codigo ~ '^LAC-[0-9]+$'),0)>0);
COMMIT;
