
package br.edu.uepb.clinicalstudypb.estudos.repository;

import br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao;
import br.edu.uepb.clinicalstudypb.estudos.SolicitacaoReagendamento;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// <-------------------PEDIDOS DE REAGENDAMENTO------------------->
/**
 * Repositório responsável pelos pedidos de reagendamento de visitas.
 *
 * <p>Disponibiliza consultas dos pedidos por visita, participação e estudo.</p>
 *
 * @author Georis
 * @version 2.0
 * @since 29/11/2026
 */
public interface SolicitacaoReagendamentoRepository
        extends JpaRepository<SolicitacaoReagendamento, Long> {

    /**
     * Lista os pedidos das visitas informadas, do mais recente para o mais antigo.
     *
     * @param visitaIds identificadores das visitas
     * @return pedidos das visitas, com todos os estados encerrados
     * @since 2.0
     */
    List<SolicitacaoReagendamento> findByVisitaAgendadaIdInOrderBySolicitadaEmDescIdDesc(
            Collection<Long> visitaIds);

    /**
     * Confere se a visita já tem um pedido na situação informada (use Pendente).
     *
     * @param visitaAgendadaId identificador da visita
     * @param situacao situação procurada
     * @return se existe ao menos um pedido nessa situação
     * @since 2.0
     */
    boolean existsByVisitaAgendadaIdAndSituacao(Long visitaAgendadaId, SituacaoSolicitacao situacao);

    /**
     * Conta pedidos de reagendamento do estudo na situação informada.
     *
     * @param estudoId identificador do estudo
     * @param situacao situação dos pedidos
     * @return quantidade de pedidos encontrados
     * @since 2.0
     */
    long countByVisitaAgendada_Participacao_Estudo_IdAndSituacao(
            Long estudoId, SituacaoSolicitacao situacao);

    /**
     * Busca o pedido pendente da visita; o índice único parcial garante no máximo um
     *
     * @param visitaAgendadaId identificador da visita
     * @return o pedido pendente, se existir
     * @since 2.0
     */
    @Query("""
            SELECT s FROM SolicitacaoReagendamento s
            WHERE s.visitaAgendada.id = :visitaAgendadaId
              AND s.situacao = br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao.PENDENTE
            """)
    Optional<SolicitacaoReagendamento> buscarPendentePorVisita(
            @Param("visitaAgendadaId") Long visitaAgendadaId);

    /**
     * Lista os pedidos de uma participação em uma situação, usado para cancelar os pendentes na retirada.
     *
     * @param participacaoId identificador da participação
     * @param situacao situação procurada
     * @return pedidos encontrados, do mais antigo para o mais recente
     * @since 2.0
     */
    List<SolicitacaoReagendamento> findByVisitaAgendada_Participacao_IdAndSituacaoOrderByIdAsc(
            Long participacaoId, SituacaoSolicitacao situacao);

    /**
     * Lista os pedidos com participação e protocolo vinculados ao mesmo estudo.
     *
     * @param estudoId identificador do estudo
     * @return pedidos do mais recente para o mais antigo
     * @since 2.0
     */
    @EntityGraph(attributePaths = {
            "visitaAgendada",
            "visitaAgendada.visitaPrevista",
            "visitaAgendada.participacao",
            "visitaAgendada.participacao.participante"
    })
    @Query("""
            SELECT s FROM SolicitacaoReagendamento s
            WHERE s.visitaAgendada.participacao.estudo.id = :estudoId
              AND s.visitaAgendada.visitaPrevista.protocolo.estudo.id = :estudoId
            ORDER BY s.solicitadaEm DESC, s.id DESC
            """)
    List<SolicitacaoReagendamento>
            findByVisitaAgendada_Participacao_Estudo_IdOrderBySolicitadaEmDescIdDesc(
                    @Param("estudoId") Long estudoId);

    /**
     * Lista os pedidos de um estudo pela situação, conferindo também o protocolo.
     *
     * @param estudoId identificador do estudo
     * @param situacao situação procurada
     * @return pedidos do mais recente para o mais antigo
     * @since 2.0
     */
    @EntityGraph(attributePaths = {
            "visitaAgendada",
            "visitaAgendada.visitaPrevista",
            "visitaAgendada.participacao",
            "visitaAgendada.participacao.participante"
    })
    @Query("""
            SELECT s FROM SolicitacaoReagendamento s
            WHERE s.visitaAgendada.participacao.estudo.id = :estudoId
              AND s.visitaAgendada.visitaPrevista.protocolo.estudo.id = :estudoId
              AND s.situacao = :situacao
            ORDER BY s.solicitadaEm DESC, s.id DESC
            """)
    List<SolicitacaoReagendamento>
            findByVisitaAgendada_Participacao_Estudo_IdAndSituacaoOrderBySolicitadaEmDescIdDesc(
                    @Param("estudoId") Long estudoId, @Param("situacao") SituacaoSolicitacao situacao);

    /**
     * Busca um pedido cujo estudo da participação e do protocolo coincide com o informado.
     *
     * @param id identificador do pedido
     * @param estudoId identificador do estudo
     * @return pedido encontrado, se pertencer ao estudo
     * @since 2.0
     */
    @Query("""
            SELECT s FROM SolicitacaoReagendamento s
            WHERE s.id = :id
              AND s.visitaAgendada.participacao.estudo.id = :estudoId
              AND s.visitaAgendada.visitaPrevista.protocolo.estudo.id = :estudoId
            """)
    Optional<SolicitacaoReagendamento> buscarPorIdEEstudoId(
            @Param("id") Long id, @Param("estudoId") Long estudoId);
}
