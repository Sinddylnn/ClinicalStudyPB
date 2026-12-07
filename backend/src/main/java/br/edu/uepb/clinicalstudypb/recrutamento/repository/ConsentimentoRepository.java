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
     * Localiza o registro de consentimento mais recente do candidato.
     *
     * @param candidatoId identificador do candidato
     * @return registro mais recente, ou {@code Optional.empty()} se o candidato ainda não tiver respondido
     * @since 1.0
     */
    Optional<Consentimento> findFirstByCandidatoIdOrderByIdDesc(Long candidatoId);
    /**
     * Lista o histórico de consentimento do candidato, do registro mais recente ao mais antigo.
     *
     * @param candidatoId identificador do candidato
     * @return registros de consentimento ordenados por identificador decrescente
     * @since 1.0
     */
    List<Consentimento> findByCandidatoIdOrderByIdDesc(Long candidatoId);
}
