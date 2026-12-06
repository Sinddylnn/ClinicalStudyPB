package br.edu.uepb.clinicalstudypb.estudos.api;

import br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao;
import br.edu.uepb.clinicalstudypb.estudos.SolicitacaoRetirada;
import java.time.Instant;

// <-------------------RESPOSTA DO PEDIDO DE RETIRADA AO PARTICIPANTE------------------->
/**
 * Dados do pedido de retirada visíveis à conta participante.
 *
 * @param id identificador do pedido
 * @param situacao situação atual
 * @param motivo motivo opcional informado no pedido
 * @param solicitadaEm instante em que o pedido foi feito
 * @param encerradaEm instante em que o pedido foi concluído, ou {@code null}
 * @author Georis
 * @version 2.0
 * @since 28/11/2026
 */
public record SolicitacaoRetiradaParticipanteResposta(
        Long id,
        SituacaoSolicitacao situacao,
        String motivo,
        Instant solicitadaEm,
        Instant encerradaEm
) {
    /**
     * Converte o pedido aos dados permitidos na resposta do participante.
     *
     * @param pedido pedido de retirada
     * @return dados públicos do pedido
     * @since 2.0
     */
    public static SolicitacaoRetiradaParticipanteResposta de(SolicitacaoRetirada pedido) {
        return new SolicitacaoRetiradaParticipanteResposta(
                pedido.getId(),
                pedido.getSituacao(),
                pedido.getMotivo(),
                pedido.getSolicitadaEm(),
                pedido.getEncerradaEm());
    }
}
