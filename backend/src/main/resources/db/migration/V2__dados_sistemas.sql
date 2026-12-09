-- Dados iniciais dos sistemas onde os robôs trabalham.
-- A função pode ser chamada de novo para restaurar o estado original (usada nos testes e na rotina de manutenção).

CREATE OR REPLACE FUNCTION semear_sistemas() RETURNS void AS $$
DECLARE
    lojas TEXT[] := ARRAY['Mercadinho Bom Preço', 'Empório Santa Luzia', 'Casa do Norte Paulista',
                          'Super Econômico Vila Nova', 'Armazém do Centro', 'Quitanda Jardim das Flores',
                          'Mercado Família Rocha', 'Conveniência Ponto Certo'];
    i INT;
    emitido TIMESTAMPTZ;
    st TEXT;
BEGIN
    DELETE FROM portal_pedido;
    DELETE FROM gestao_cliente;

    -- 36 pedidos antigos, já em andamento ou concluídos
    FOR i IN 1..36 LOOP
        emitido := date_trunc('hour', now()) - ((40 - i) * INTERVAL '19 hours');
        -- os mais antigos já foram entregues; os mais recentes estão a caminho ou em separação
        st := CASE
                WHEN i <= 20 AND i % 9 = 0 THEN 'Cancelado'
                WHEN i <= 20 THEN 'Entregue'
                WHEN i <= 30 AND i % 7 = 0 THEN 'Cancelado'
                WHEN i <= 30 THEN 'Enviado'
                ELSE 'Em separação'
              END;
        INSERT INTO portal_pedido (numero, emitido_em, loja, itens, valor, status, previsao, rastreio)
        VALUES ('HZ-' || (10200 + i), emitido, lojas[1 + (i * 5) % array_length(lojas, 1)],
                3 + (i * 7) % 18, round((180 + (i * 137.35) % 2400)::numeric, 2), st,
                (emitido + INTERVAL '4 days')::date,
                CASE WHEN st IN ('Enviado', 'Entregue') THEN 'BR' || (884120 + i * 31) || 'HZ' END);
    END LOOP;

    -- 7 pedidos novos, esperando confirmação de recebimento
    FOR i IN 37..43 LOOP
        emitido := date_trunc('minute', now()) - ((44 - i) * INTERVAL '47 minutes');
        INSERT INTO portal_pedido (numero, emitido_em, loja, itens, valor, status, previsao)
        VALUES ('HZ-' || (10200 + i), emitido, lojas[1 + (i * 5) % array_length(lojas, 1)],
                3 + (i * 7) % 18, round((180 + (i * 137.35) % 2400)::numeric, 2), 'Novo',
                (emitido + INTERVAL '4 days')::date);
    END LOOP;

    INSERT INTO gestao_cliente (codigo, nome, documento, email, telefone, cidade, uf, criado_em) VALUES
        ('C-000101', 'Padaria Pão Dourado Ltda', '11.222.333/0001-81', 'contato@paodourado.com.br', '(11) 3456-7788', 'São Paulo', 'SP', now() - INTERVAL '90 days'),
        ('C-000102', 'Marcos Antônio Ferreira', '529.982.247-25', 'marcos.ferreira@email.com', '(19) 99812-4433', 'Campinas', 'SP', now() - INTERVAL '60 days'),
        ('C-000103', 'Oficina Roda Viva ME', '45.723.174/0001-10', 'financeiro@rodaviva.com.br', '(31) 3222-1090', 'Belo Horizonte', 'MG', now() - INTERVAL '30 days');
END;
$$ LANGUAGE plpgsql;

SELECT semear_sistemas();
