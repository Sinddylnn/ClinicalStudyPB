package br.edu.uepb.clinicalstudypb.recrutamento.repository;

import br.edu.uepb.clinicalstudypb.recrutamento.Consentimento;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

// <-------------------CONSULTA DO CONSENTIMENTO------------------->
/**
 * Localiza a resposta atual e mantém as anteriores disponíveis para auditoria.
 *
 * @author Georis
 * @version 1.0
 * @since 04/11/2026
 */
public interface ConsentimentoRepository extends JpaRepository<Consentimento, Long> {
    /**
     * Consulta first By Candidato Id Order By Id Desc.
     *
     * @param candidatoId identificador do candidato
     * @return resultado da operação
     * @since 1.0
     */
    Optional<Consentimento> findFirstByCandidatoIdOrderByIdDesc(Long candidatoId);
    /**
     * Consulta by Candidato Id Order By Id Desc.
     *
     * @param candidatoId identificador do candidato
     * @return resultado da operação
     * @since 1.0
     */
    List<Consentimento> findByCandidatoIdOrderByIdDesc(Long candidatoId);
}
