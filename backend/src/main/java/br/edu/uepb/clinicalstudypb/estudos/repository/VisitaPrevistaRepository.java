package br.edu.uepb.clinicalstudypb.estudos.repository;

import br.edu.uepb.clinicalstudypb.estudos.VisitaPrevista;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

// <-------------------COMPLETUDE DAS VISITAS PREVISTAS------------------->
/**
 * Verifica modelos de visita sem confundi-los com visitas agendadas de
 * participantes.
 *
 * @author Georis
 * @version 1.0
 * @since 29/10/2026
 */
public interface VisitaPrevistaRepository extends JpaRepository<VisitaPrevista, Long> {
    /**
     * Confere se o protocolo já possui alguma visita prevista.
     *
     * @param protocoloId identificador do protocolo
     * @return se existe ao menos uma visita
     * @since 1.0
     */
    boolean existsByProtocoloId(Long protocoloId);

    /**
     * Identifica visitas incompletas para orientar a mensagem devolvida à web.
     *
     * @param protocoloId identificador do protocolo
     * @return nomes das visitas sem atividade, na ordem de apresentação
     * @since 1.0
     */
    @Query("select v.nome from VisitaPrevista v where v.protocolo.id = :protocoloId "
            + "and not exists (select a.id from AtividadePrevista a where a.visitaPrevista.id = v.id) "
            + "order by v.ordem")
    List<String> buscarNomesSemAtividades(@Param("protocoloId") Long protocoloId);

    /**
     * Lista as visitas previstas do protocolo na ordem definida.
     *
     * @param protocoloId identificador do protocolo
     * @return visitas previstas ordenadas pela posição no protocolo
     * @since 1.0
     */
    List<VisitaPrevista> findByProtocoloIdOrderByOrdemAsc(Long protocoloId);

    /**
     * Verifica se o protocolo já contém uma visita na ordem indicada.
     *
     * @param protocoloId identificador do protocolo
     * @param ordem posição na sequência
     * @return {@code true} se já houver visita nessa ordem
     * @since 1.0
     */
    boolean existsByProtocoloIdAndOrdem(Long protocoloId, Integer ordem);

    /**
     * Localiza uma visita prevista pelo identificador e pelo protocolo ao qual pertence.
     *
     * @param id identificador da visita prevista
     * @param protocoloId identificador do protocolo
     * @return visita encontrada, ou {@code Optional.empty()} se não pertencer ao protocolo
     * @since 1.0
     */
    java.util.Optional<VisitaPrevista> findByIdAndProtocoloId(Long id, Long protocoloId);


    /**
     * Verifica se outra visita do protocolo já utiliza a ordem indicada.
     *
     * @param protocoloId identificador do protocolo
     * @param ordem posição na sequência
     * @param id identificador da visita excluída da verificação
     * @return {@code true} se outra visita já utilizar essa ordem
     * @since 1.0
     */
    boolean existsByProtocoloIdAndOrdemAndIdNot(Long protocoloId, Integer ordem, Long id);
}
