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
     * Confere se a participação já tem um pedido na situação informada (use Pendente).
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
     * Lista os pedidos das participações indicadas, dos mais recentes aos mais antigos.
     *
     * @param participacaoIds identificadores das participações cujos pedidos serão consultados
     * @return pedidos ordenados por data de solicitação decrescente e, em caso de empate, por identificador
     * @since 2.0
     */
    List<SolicitacaoRetirada> findByParticipacaoIdInOrderBySolicitadaEmDescIdDesc(
            Collection<Long> participacaoIds);

    /**
     * Lista os pedidos de retirada do estudo, dos mais recentes aos mais antigos.
     *
     * @param estudoId identificador do estudo
     * @return pedidos do estudo ordenados por data de solicitação decrescente e identificador decrescente
     * @since 2.0
     */
    @EntityGraph(attributePaths = {"participacao", "participacao.participante"})
    List<SolicitacaoRetirada> findByParticipacao_Estudo_IdOrderBySolicitadaEmDescIdDesc(
            Long estudoId);

    /**
     * Lista os pedidos do estudo com a situação indicada, dos mais recentes aos mais antigos.
     *
     * @param estudoId identificador do estudo
     * @param situacao situação usada para filtrar os pedidos
     * @return pedidos correspondentes ordenados por data de solicitação decrescente e identificador decrescente
     * @since 2.0
     */
    @EntityGraph(attributePaths = {"participacao", "participacao.participante"})
    List<SolicitacaoRetirada> findByParticipacao_Estudo_IdAndSituacaoOrderBySolicitadaEmDescIdDesc(
            Long estudoId, SituacaoSolicitacao situacao);

    /**
     * Localiza um pedido pelo identificador, limitado ao estudo indicado.
     *
     * @param id identificador do pedido de retirada
     * @param estudoId identificador do estudo
     * @return pedido encontrado, ou {@code Optional.empty()} se não pertencer ao estudo
     * @since 2.0
     */
    @Query("""
            SELECT s FROM SolicitacaoRetirada s
            WHERE s.id = :id AND s.participacao.estudo.id = :estudoId
            """)
    Optional<SolicitacaoRetirada> buscarPorIdEEstudoId(
            @Param("id") Long id, @Param("estudoId") Long estudoId);
}
