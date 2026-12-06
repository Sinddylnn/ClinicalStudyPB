package br.edu.uepb.clinicalstudypb.estudos.api;

import br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao;
import br.edu.uepb.clinicalstudypb.estudos.SolicitacaoRetirada;
import java.time.Instant;

// <-------------------RESPOSTA DO PEDIDO DE RETIRADA AO COORDENADOR------------------->
/**
 * Dados do pedido de retirada exibidos ao coordenador vinculado.
 *
 * @param id identificador do pedido
 * @param participacaoId identificador da participação
 * @param participanteId identificador do participante
 * @param participanteNome nome do participante
 * @param motivo motivo opcional informado no pedido
 * @param situacao situação atual
 * @param solicitadaEm instante em que o pedido foi feito
 * @param respondidaPorId coordenador que efetivou a retirada, ou {@code null}
 * @param encerradaEm instante de conclusão, ou {@code null}
 * @author Georis
 * @version 2.0
 * @since 28/11/2026
 */
public record SolicitacaoRetiradaResposta(
        Long id,
        Long participacaoId,
        Long participanteId,
        String participanteNome,
        String motivo,
        SituacaoSolicitacao situacao,
        Instant solicitadaEm,
        Long respondidaPorId,
        Instant encerradaEm
) {
    /**
     * Converte o pedido aos dados de gestão do coordenador.
     *
     * @param pedido pedido de retirada
     * @return dados do pedido e do participante
     * @since 2.0
     */
    public static SolicitacaoRetiradaResposta de(SolicitacaoRetirada pedido) {
        return new SolicitacaoRetiradaResposta(
                pedido.getId(),
                pedido.getParticipacao().getId(),
                pedido.getParticipacao().getParticipante().getId(),
                pedido.getParticipacao().getParticipante().getNome(),
                pedido.getMotivo(),
                pedido.getSituacao(),
                pedido.getSolicitadaEm(),
                pedido.getRespondidaPor() == null ? null : pedido.getRespondidaPor().getId(),
                pedido.getEncerradaEm());
    }
}
