-- <-------------------DADOS DE DEMONSTRAÇÃO DO PARTICIPANTE (T4063)------------------->
-- Reutiliza as contas fictícias da V4 e cria um estudo independente, com
-- recrutamento concluído, histórico de comparecimento e próximas visitas.
-- As datas são relativas ao dia da migração no fuso oficial do acompanhamento.
-- O Flyway executa esta carga uma única vez por banco; as datas não são renovadas.
-- Se alguma conta necessária não estiver disponível, a carga é ignorada sem
-- alterar os usuários existentes ou impedir a inicialização do backend.

DO $$
DECLARE
    v_pesquisador_id BIGINT;
    v_coordenador_id BIGINT;
    v_participante_id BIGINT;
    v_estudo_id BIGINT;
    v_protocolo_id BIGINT;
    v_criterio_id BIGINT;
    v_candidato_id BIGINT;
    v_avaliacao_id BIGINT;
    v_participacao_id BIGINT;
    v_visita_inicial_id BIGINT;
    v_visita_acompanhamento_id BIGINT;
    v_visita_final_id BIGINT;
    v_hoje DATE := (CURRENT_TIMESTAMP AT TIME ZONE 'America/Recife')::DATE;
BEGIN
    -- Localiza as contas ativas pelos e-mails e perfis da V4, sem depender dos IDs.
    -- O índice único de e-mail normalizado garante no máximo um registro por consulta.
    SELECT id INTO v_pesquisador_id
    FROM usuarios
    WHERE LOWER(BTRIM(email)) = 'pesquisador@clinicalstudypb.test'
      AND perfil = 'PESQUISADOR'
      AND ativo = TRUE;

    SELECT id INTO v_coordenador_id
    FROM usuarios
    WHERE LOWER(BTRIM(email)) = 'coordenador@clinicalstudypb.test'
      AND perfil = 'COORDENADOR'
      AND ativo = TRUE;

    SELECT id INTO v_participante_id
    FROM usuarios
    WHERE LOWER(BTRIM(email)) = 'participante@clinicalstudypb.test'
      AND perfil = 'PARTICIPANTE'
      AND ativo = TRUE;

    -- Verifica todas as contas antes de inserir qualquer registro da carga.
    -- Não recria, reativa ou altera credenciais de usuários existentes.
    IF v_pesquisador_id IS NULL OR v_coordenador_id IS NULL OR v_participante_id IS NULL THEN
        RAISE WARNING 'V13: carga de demonstração ignorada. Contas indisponíveis: %.',
            CONCAT_WS(', ',
                CASE WHEN v_pesquisador_id IS NULL THEN 'pesquisador' END,
                CASE WHEN v_coordenador_id IS NULL THEN 'coordenador' END,
                CASE WHEN v_participante_id IS NULL THEN 'participante' END);
        RETURN;
    END IF;

    -- Estudo próprio para não alterar os registros de demonstração da V4.
    INSERT INTO estudos (
        titulo, objetivo, responsavel_id, coordenador_id,
        data_inicio, data_fim, limite_participantes, estado
    ) VALUES (
        'Estudo de Demonstração do Participante',
        'Demonstrar o acompanhamento de um participante com dados inteiramente fictícios.',
        v_pesquisador_id, v_coordenador_id,
        v_hoje - 30, v_hoje + 120, 10, 'EXECUCAO'
    ) RETURNING id INTO v_estudo_id;

    -- Protocolo completo: inclusão, declaração de ausência de critérios de
    -- exclusão e uma atividade para cada visita prevista.
    INSERT INTO protocolos (estudo_id, sem_criterios_exclusao)
    VALUES (v_estudo_id, TRUE)
    RETURNING id INTO v_protocolo_id;

    INSERT INTO criterios (protocolo_id, tipo, descricao)
    VALUES (v_protocolo_id, 'INCLUSAO', 'Participar do cenário fictício de demonstração.')
    RETURNING id INTO v_criterio_id;

    INSERT INTO visitas_previstas (protocolo_id, nome, descricao, ordem)
    VALUES (v_protocolo_id, 'Visita inicial', 'Avaliação inicial simulada.', 1)
    RETURNING id INTO v_visita_inicial_id;

    INSERT INTO visitas_previstas (protocolo_id, nome, descricao, ordem)
    VALUES (v_protocolo_id, 'Acompanhamento', 'Acompanhamento simulado do participante.', 2)
    RETURNING id INTO v_visita_acompanhamento_id;

    INSERT INTO visitas_previstas (protocolo_id, nome, descricao, ordem)
    VALUES (v_protocolo_id, 'Avaliação final', 'Avaliação final simulada.', 3)
    RETURNING id INTO v_visita_final_id;

    INSERT INTO atividades_previstas (visita_prevista_id, descricao)
    VALUES
        (v_visita_inicial_id, 'Realizar avaliação inicial fictícia.'),
        (v_visita_acompanhamento_id, 'Registrar acompanhamento fictício.'),
        (v_visita_final_id, 'Realizar avaliação final fictícia.');

    -- Preserva a coerência entre os resumos do candidato e os históricos
    -- de elegibilidade e consentimento exigidos na inclusão.
    INSERT INTO candidatos (estudo_id, nome, email, elegibilidade, consentimento)
    VALUES (
        v_estudo_id, 'Participante Demo', 'participante@clinicalstudypb.test',
        'ELEGIVEL', 'ACEITOU'
    ) RETURNING id INTO v_candidato_id;

    INSERT INTO avaliacoes_elegibilidade (candidato_id, avaliado_por_id, avaliado_em)
    VALUES (v_candidato_id, v_coordenador_id, v_hoje - 16 + TIME '09:00')
    RETURNING id INTO v_avaliacao_id;

    INSERT INTO respostas_elegibilidade (avaliacao_id, criterio_id, resposta)
    VALUES (v_avaliacao_id, v_criterio_id, 'ATENDIDO');

    INSERT INTO consentimentos (candidato_id, resposta, observacao, registrado_por_id, registrado_em)
    VALUES (
        v_candidato_id, 'ACEITOU', 'Aceite simulado para demonstração.', v_coordenador_id,
        (v_hoje - 15 + TIME '09:00') AT TIME ZONE 'America/Recife'
    );

    INSERT INTO participacoes (estudo_id, participante_id, candidato_id, data_inclusao, situacao)
    VALUES (
        v_estudo_id, v_participante_id, v_candidato_id,
        (v_hoje - 14 + TIME '09:00') AT TIME ZONE 'America/Recife', 'ATIVA'
    ) RETURNING id INTO v_participacao_id;

    -- Visita realizada para a tela de histórico (RF18), com registro do
    -- coordenador e data de registro posterior ao horário agendado.
    INSERT INTO visitas_agendadas (
        participacao_id, visita_prevista_id, data_hora, situacao, registrado_por_id, registrado_em
    ) VALUES (
        v_participacao_id, v_visita_inicial_id,
        (v_hoje - 7 + TIME '09:00') AT TIME ZONE 'America/Recife', 'REALIZADA',
        v_coordenador_id, (v_hoje - 7 + TIME '10:00') AT TIME ZONE 'America/Recife'
    );

    -- Visitas futuras sem confirmação ou pedidos prévios, para que o app
    -- possa demonstrar a confirmação de presença e o reagendamento (RF19).
    -- A participação também fica livre para solicitar a retirada (RF20).
    INSERT INTO visitas_agendadas (participacao_id, visita_prevista_id, data_hora, situacao)
    VALUES
        (v_participacao_id, v_visita_acompanhamento_id,
         (v_hoje + 30 + TIME '09:00') AT TIME ZONE 'America/Recife', 'AGENDADA'),
        (v_participacao_id, v_visita_final_id,
         (v_hoje + 60 + TIME '09:00') AT TIME ZONE 'America/Recife', 'AGENDADA');
END;
$$;
