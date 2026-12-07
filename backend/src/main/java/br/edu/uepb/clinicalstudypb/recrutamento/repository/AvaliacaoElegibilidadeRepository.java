package br.edu.uepb.clinicalstudypb.recrutamento.repository;

import br.edu.uepb.clinicalstudypb.recrutamento.AvaliacaoElegibilidade;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

// <-------------------REPOSITÓRIO DE AVALIAÇÕES------------------->
/**
 * Define consultas de persistência para avaliação elegibilidade.
 *
 * @author Luiz
 * @version 1.0
 * @since 04/11/2026
 */
public interface AvaliacaoElegibilidadeRepository
        extends JpaRepository<AvaliacaoElegibilidade, Long> {

    // Busca a avaliação vinculada ao candidato.
    /**
     * Localiza a avaliação de elegibilidade registrada para o candidato.
     *
     * @param candidatoId identificador do candidato
     * @return avaliação encontrada, ou {@code Optional.empty()} se ainda não houver avaliação
     * @since 1.0
     */
    Optional<AvaliacaoElegibilidade> findByCandidatoId(Long candidatoId);
}
