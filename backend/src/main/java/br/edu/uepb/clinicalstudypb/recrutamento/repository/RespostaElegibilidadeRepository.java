package br.edu.uepb.clinicalstudypb.recrutamento.repository;

import br.edu.uepb.clinicalstudypb.recrutamento.RespostaElegibilidade;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

// <-------------------REPOSITÓRIO DE RESPOSTAS------------------->
/**
 * Define consultas de persistência para resposta elegibilidade.
 *
 * @author Luiz
 * @version 1.0
 * @since 04/11/2026
 */
public interface RespostaElegibilidadeRepository
        extends JpaRepository<RespostaElegibilidade, Long> {

    // Lista as respostas registradas em uma avaliação.
    /**
     * Consulta by Avaliacao Id.
     *
     * @param avaliacaoId valor de avaliacao id
     * @return resultado da operação
     * @since 1.0
     */
    List<RespostaElegibilidade> findByAvaliacaoId(Long avaliacaoId);

    // Busca a resposta de um critério específico.
    /**
     * Consulta by Avaliacao Id And Criterio Id.
     *
     * @param avaliacaoId valor de avaliacao id
     * @param criterioId valor de criterio id
     * @return resultado da operação
     * @since 1.0
     */
    Optional<RespostaElegibilidade> findByAvaliacaoIdAndCriterioId(
            Long avaliacaoId,
            Long criterioId
    );
}
