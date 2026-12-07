package br.edu.uepb.clinicalstudypb.estudos.api;

import br.edu.uepb.clinicalstudypb.estudos.EstadoEstudo;
import br.edu.uepb.clinicalstudypb.estudos.Participacao;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoParticipacao;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

// <-------------------ESTUDO VISTO PELO PARTICIPANTE------------------->
/**
 * Representa um estudo em que o participante está ou esteve incluído.
 *
 * <p>Não expõe responsável, limite de vagas nem dados de outros participantes.</p>
 *
 * @param estudoId identificador do estudo
 * @param titulo título do estudo
 * @param objetivo objetivo do estudo
 * @param estado estado atual do estudo
 * @param dataInicio data prevista de início
 * @param dataFim data prevista de término
 * @param situacaoParticipacao situação da participação no estudo
 * @param dataInclusao instante em que a participação foi incluída no estudo
 * @param dataRetirada instante em que a retirada foi registrada, ou null enquanto a participação estiver ativa
 * @param solicitacoesRetirada pedidos de retirada, do mais recente para o mais antigo
 * @author Georis
 * @version 2.0
 * @since 29/11/2026
 */
public record ParticipanteEstudoResposta(
        Long estudoId,
        String titulo,
        String objetivo,
        EstadoEstudo estado,
        LocalDate dataInicio,
        LocalDate dataFim,
        SituacaoParticipacao situacaoParticipacao,
        Instant dataInclusao,
        Instant dataRetirada,
        List<SolicitacaoRetiradaParticipanteResposta> solicitacoesRetirada
) {

    /**
     * Converte uma participação nos dados exibidos no aplicativo.
     *
     * @param participacao participação da conta autenticada
     * @param solicitacoesRetirada pedidos de retirada da participação, do mais recente para o mais antigo
     * @return estudo com a situação da participação e os pedidos de retirada
     * @since 2.0
     */
    public static ParticipanteEstudoResposta de(
            Participacao participacao,
            List<SolicitacaoRetiradaParticipanteResposta> solicitacoesRetirada) {
        return new ParticipanteEstudoResposta(
                participacao.getEstudo().getId(),
                participacao.getEstudo().getTitulo(),
                participacao.getEstudo().getObjetivo(),
                participacao.getEstudo().getEstado(),
                participacao.getEstudo().getDataInicio(),
                participacao.getEstudo().getDataFim(),
                participacao.getSituacao(),
                participacao.getDataInclusao(),
                participacao.getDataRetirada(),
                solicitacoesRetirada
        );
    }
}
