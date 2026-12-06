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
     * Consulta by Visita Prevista Id Order By Id Asc.
     *
     * @param visitaPrevistaId identificador da visita prevista
     * @return resultado da operação
     * @since 1.0
     */
    List<AtividadePrevista> findByVisitaPrevistaIdOrderByIdAsc(Long visitaPrevistaId);

    /**
     * Consulta by Id And Visita Prevista Id.
     *
     * @param id identificador do registro
     * @param visitaPrevistaId identificador da visita prevista
     * @return resultado da operação
     * @since 1.0
     */
    java.util.Optional<AtividadePrevista> findByIdAndVisitaPrevistaId(Long id, Long visitaPrevistaId);
}
