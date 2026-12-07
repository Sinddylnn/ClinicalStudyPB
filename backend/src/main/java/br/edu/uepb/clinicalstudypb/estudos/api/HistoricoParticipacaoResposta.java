package br.edu.uepb.clinicalstudypb.estudos.api;

import java.util.List;

/**
 * Representa o histórico completo de uma participação.
 *
 * @param participacaoId identificador da participação
 * @param itens visitas e retirada em ordem cronologica
 * @author Luiz
 * @version 2.0
 * @since 18/11/2026
 */
public record HistoricoParticipacaoResposta(
        Long participacaoId,
        List<ItemHistoricoResposta> itens
) {
}
