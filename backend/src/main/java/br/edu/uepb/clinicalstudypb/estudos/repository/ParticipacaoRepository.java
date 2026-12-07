package br.edu.uepb.clinicalstudypb.estudos.repository;

import br.edu.uepb.clinicalstudypb.estudos.Participacao;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoParticipacao;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// <-------------------HISTÓRICO DE INCLUSÕES------------------->
/**
 * Consulta inclusões históricas, sem depender da situação futura de retirada.
 *
 * @author Georis
 * @version 2.0
 * @since 29/10/2026
 */
public interface ParticipacaoRepository extends JpaRepository<Participacao, Long> {
    /**
     * Confere se o estudo já recebeu uma inclusão em qualquer momento.
     *
     * @param estudoId identificador do estudo
     * @return se há ao menos uma participação registrada
     * @since 1.0
     */
    boolean existsByEstudoId(Long estudoId);

    /**
     * Verifica a inclusão histórica do candidato, mesmo após uma futura retirada.
     *
     * @param candidatoId identificador do candidato
     * @return {@code true} se o candidato tiver uma participação registrada
     * @since 1.0
     */
    boolean existsByCandidatoId(Long candidatoId);

    /**
     * Conta inclusões históricas; uma retirada não libera a vaga.
     *
     * @param estudoId identificador do estudo
     * @return quantidade de participações históricas do estudo
     * @since 1.0
     */
    long countByEstudoId(Long estudoId);

    /**
     * Conta as participações de um estudo em determinada situação.
     *
     * @param estudoId identificador do estudo
     * @param situacao situação da participação
     * @return quantidade de participações encontradas
     * @since 2.0
     */
    long countByEstudoIdAndSituacao(Long estudoId, SituacaoParticipacao situacao);

    /**
     * Verifica se a conta participou do estudo indicado.
     *
     * @param estudoId identificador do estudo
     * @param participanteId identificador da conta participante
     * @return {@code true} se houver participação dessa conta no estudo
     * @since 1.0
     */
    boolean existsByEstudoIdAndParticipanteId(Long estudoId, Long participanteId);

    /**
     * Verifica se a conta possui participação em algum estudo.
     *
     * @param participanteId identificador da conta participante
     * @return {@code true} se houver participação dessa conta
     * @since 1.0
     */
    boolean existsByParticipanteId(Long participanteId);

    /**
     * Identifica a participação da conta no estudo, sem carregá-la na sessão.
     *
     * @param estudoId identificador do estudo
     * @param participanteId identificador da conta participante
     * @return identificador da participação, ou resultado vazio
     * @since 2.0
     */
    @Query("""
            SELECT p.id FROM Participacao p
            WHERE p.estudo.id = :estudoId AND p.participante.id = :participanteId
            """)
    Optional<Long> buscarIdDaParticipacaoDoParticipante(
            @Param("estudoId") Long estudoId,
            @Param("participanteId") Long participanteId);

    /**
     * Lista as participações de um estudo, incluindo as retiradas.
     *
     * @param estudoId identificador do estudo
     * @return participações do estudo em ordem crescente de identificador
     * @since 2.0
     */
    List<Participacao> findByEstudoIdOrderByIdAsc(Long estudoId);

    // <-------------------CONSULTAS DO PARTICIPANTE------------------->

    /**
     * Lista as participações da conta, incluindo as retiradas, com o estudo já carregado.
     *
     * @param participanteId identificador da conta de participante
     * @return participações em ordem crescente de identificador
     * @since 2.0
     */
    @EntityGraph(attributePaths = "estudo")
    List<Participacao> findByParticipanteIdOrderByIdAsc(Long participanteId);
}
