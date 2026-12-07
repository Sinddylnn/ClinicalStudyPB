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
     * Lista as respostas registradas na avaliação indicada.
     *
     * @param avaliacaoId identificador da avaliação
     * @return respostas associadas à avaliação
     * @since 1.0
     */
    List<RespostaElegibilidade> findByAvaliacaoId(Long avaliacaoId);

    // Busca a resposta de um critério específico.
    /**
     * Localiza a resposta de um critério na avaliação indicada.
     *
     * @param avaliacaoId identificador da avaliação
     * @param criterioId identificador do critério avaliado
     * @return resposta encontrada, ou {@code Optional.empty()} se ainda não houver resposta
     * @since 1.0
     */
    Optional<RespostaElegibilidade> findByAvaliacaoIdAndCriterioId(
            Long avaliacaoId,
            Long criterioId
    );
}
