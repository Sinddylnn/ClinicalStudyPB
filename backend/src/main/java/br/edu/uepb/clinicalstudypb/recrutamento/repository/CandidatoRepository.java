package br.edu.uepb.clinicalstudypb.recrutamento.repository;

import br.edu.uepb.clinicalstudypb.recrutamento.Candidato;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

// <-------------------REPOSITÓRIO DE CANDIDATOS------------------->
/**
 * Acesso aos candidatos cadastrados nos estudos.
 *
 * @author Luiz
 * @version 2.0
 * @since 04/11/2026
 */
public interface CandidatoRepository extends JpaRepository<Candidato, Long> {

    // Lista os candidatos vinculados ao estudo.
    /**
     * Lista os candidatos cadastrados no estudo em ordem crescente de identificador.
     *
     * @param estudoId identificador do estudo
     * @return candidatos vinculados ao estudo
     * @since 1.0
     */
    List<Candidato> findByEstudoIdOrderByIdAsc(Long estudoId);

    // Verifica se o e-mail já foi cadastrado no mesmo estudo.
    /**
     * Verifica se o e-mail já está cadastrado no estudo, sem distinguir maiúsculas de minúsculas.
     *
     * @param estudoId identificador do estudo
     * @param email endereço de e-mail a verificar
     * @return {@code true} se o estudo já tiver um candidato com esse e-mail
     * @since 1.0
     */
    boolean existsByEstudoIdAndEmailIgnoreCase(Long estudoId, String email);

    /**
     * Conta os candidatos cadastrados em um estudo.
     *
     * @param estudoId identificador do estudo
     * @return quantidade de candidatos cadastrados
     * @since 2.0
     */
    long countByEstudoId(Long estudoId);
}
