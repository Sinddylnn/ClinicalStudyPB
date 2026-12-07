package br.edu.uepb.clinicalstudypb.estudos.repository;

import br.edu.uepb.clinicalstudypb.estudos.AtividadePrevista;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

// <-------------------ATIVIDADES PREVISTAS------------------->
/**
 * Acessa as atividades vinculadas às visitas previstas do protocolo.
 *
 * @author Luiz
 * @version 1.0
 * @since 03/11/2026
 */
public interface AtividadePrevistaRepository
        extends JpaRepository<AtividadePrevista, Long> {

    /**
     * Lista as atividades da visita prevista em ordem crescente de identificador.
     *
     * @param visitaPrevistaId identificador da visita prevista
     * @return atividades vinculadas à visita indicada
     * @since 1.0
     */
    List<AtividadePrevista> findByVisitaPrevistaIdOrderByIdAsc(Long visitaPrevistaId);

    /**
     * Localiza uma atividade pelo identificador e pela visita à qual pertence.
     *
     * @param id identificador da atividade prevista
     * @param visitaPrevistaId identificador da visita prevista
     * @return atividade encontrada, ou {@code Optional.empty()} se não pertencer à visita
     * @since 1.0
     */
    java.util.Optional<AtividadePrevista> findByIdAndVisitaPrevistaId(Long id, Long visitaPrevistaId);
}
