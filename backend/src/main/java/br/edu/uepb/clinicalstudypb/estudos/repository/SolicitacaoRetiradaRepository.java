package br.edu.uepb.clinicalstudypb.estudos.repository;

import br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao;
import br.edu.uepb.clinicalstudypb.estudos.SolicitacaoRetirada;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// <-------------------PEDIDOS DE RETIRADA VOLUNTÁRIA------------------->
/**
 * Repositório responsável pelos pedidos de retirada voluntária.
 *
 * @author Georis
 * @version 2.0
 * @since 29/11/2026
 */
public interface SolicitacaoRetiradaRepository
        extends JpaRepository<SolicitacaoRetirada, Long> {

    /**
     * Confere se a participação já tem um pedido na situação informada (use PENDENTE).
     *
     * @param participacaoId identificador da participação
     * @param situacao situação procurada
     * @return se existe ao menos um pedido nessa situação
     * @since 2.0
     */
    boolean existsByParticipacaoIdAndSituacao(Long participacaoId, SituacaoSolicitacao situacao);

    /**
     * Conta pedidos de retirada do estudo na situação informada.
     *
     * @param estudoId identificador do estudo
     * @param situacao situação dos pedidos
     * @return quantidade de pedidos encontrados
     * @since 2.0
     */
    long countByParticipacao_Estudo_IdAndSituacao(Long estudoId, SituacaoSolicitacao situacao);

    /**
     * Busca o pedido pendente da participação; o índice único parcial garante no máximo um
     *
     * @param participacaoId identificador da participação
     * @return o pedido pendente, se existir
     * @since 2.0
     */
    @Query("""
            SELECT s FROM SolicitacaoRetirada s
            WHERE s.participacao.id = :participacaoId
              AND s.situacao = br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao.PENDENTE
            """)
    Optional<SolicitacaoRetirada> buscarPendentePorParticipacao(
            @Param("participacaoId") Long participacaoId);

    /**
     * Consulta by Participacao Id In Order By Solicitada Em Desc Id Desc.
     *
     * @param participacaoIds valor de participacao ids
     * @return resultado da operação
     * @since 2.0
     */
    List<SolicitacaoRetirada> findByParticipacaoIdInOrderBySolicitadaEmDescIdDesc(
            Collection<Long> participacaoIds);

    /**
     * Consulta by Participacao Estudo Id Order By Solicitada Em Desc Id Desc.
     *
     * @param estudoId identificador do estudo
     * @return resultado da operação
     * @since 2.0
     */
    @EntityGraph(attributePaths = {"participacao", "participacao.participante"})
    List<SolicitacaoRetirada> findByParticipacao_Estudo_IdOrderBySolicitadaEmDescIdDesc(
            Long estudoId);

    /**
     * Consulta by Participacao Estudo Id And Situacao Order By Solicitada Em Desc Id Desc.
     *
     * @param estudoId identificador do estudo
     * @param situacao situação usada na operação
     * @return resultado da operação
     * @since 2.0
     */
    @EntityGraph(attributePaths = {"participacao", "participacao.participante"})
    List<SolicitacaoRetirada> findByParticipacao_Estudo_IdAndSituacaoOrderBySolicitadaEmDescIdDesc(
            Long estudoId, SituacaoSolicitacao situacao);

    /**
     * Consulta por Id E Estudo Id.
     *
     * @param id identificador do registro
     * @param estudoId identificador do estudo
     * @return resultado da operação
     * @since 2.0
     */
    @Query("""
            SELECT s FROM SolicitacaoRetirada s
            WHERE s.id = :id AND s.participacao.estudo.id = :estudoId
            """)
    Optional<SolicitacaoRetirada> buscarPorIdEEstudoId(
            @Param("id") Long id, @Param("estudoId") Long estudoId);
}
