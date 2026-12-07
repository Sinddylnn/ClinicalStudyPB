package br.edu.uepb.clinicalstudypb.estudos;

// <-------------------SITUAÇÃO DOS PEDIDOS DO PARTICIPANTE------------------->
/**
 * Situação de um pedido feito pelo participante pelo aplicativo.
 *
 * <p>O reagendamento usa {@code Pendente}, {@code Aprovada}, {@code RECUSADA} e
 * {@code CANCELADA}. A retirada voluntária usa apenas {@code Pendente} e
 * {@code CONCLUIDA}, pois não existe recusa. Cada tabela restringe as situações
 * válidas com uma restrição CHECK.</p>
 *
 *
 * <ul>
 * <li>{@code Pendente}: pedido aguardando resposta</li>
 * <li>{@code Aprovada}: pedido aprovado</li>
 * <li>{@code RECUSADA}: pedido recusado</li>
 * <li>{@code CONCLUIDA}: pedido concluído</li>
 * <li>{@code CANCELADA}: pedido cancelado porque a visita deixou de estar agendada</li>
 * </ul>
 * @author Georis
 * @version 2.0
 * @since 25/11/2026
 */
public enum SituacaoSolicitacao {
    PENDENTE,
    APROVADA,
    RECUSADA,
    CONCLUIDA,
    CANCELADA
}
