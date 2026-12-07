package br.edu.uepb.clinicalstudypb.estudos.repository;

import br.edu.uepb.clinicalstudypb.estudos.Estudo;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Centraliza o acesso aos estudos persistidos no PostgreSQL.
 *
 * @author Luiz
 * @version 2.0
 * @since 25/10/2026
 */
public interface EstudoRepository extends JpaRepository<Estudo, Long> {

    /**
     * Bloqueia um estudo pelas operações do participante.
     *
     * <p>O mesmo bloqueio pessimista é usado pelo RF07 e pelas tarefas RF12 a RF16,
     * evitando leitura do estado antigo durante operações coordenadas.</p>
     *
     * @param id identificador do estudo
     * @return estudo com bloqueio de escrita, ou resultado vazio
     * @since 2.0
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Estudo e where e.id = :id")
    Optional<Estudo> bloquearPorId(@Param("id") Long id);


    // Carrega o nome do responsável junto da lista, evitando uma consulta por estudo
    /**
     * Lista os estudos do pesquisador pela ordem decrescente dos IDs de cadastro.
     *
     * @param responsavelId identificador do pesquisador responsável
     * @return estudos associados ao pesquisador informado
     * @since 1.0
     */
    @EntityGraph(attributePaths = "responsavel")
    List<Estudo> findByResponsavelIdOrderByIdDesc(Long responsavelId);

    /**
     * Lista os estudos do coordenador pela ordem decrescente dos IDs de cadastro.
     *
     * @param coordenadorId identificador do coordenador autenticado
     * @return estudos vinculados à conta, ou lista vazia
     * @since 1.0
     */
    @EntityGraph(attributePaths = "responsavel")
    List<Estudo> findByCoordenadorIdOrderByIdDesc(Long coordenadorId);

    /**
     * Localiza um estudo sem permitir acesso a outro pesquisador.
     *
     * @param id identificador do estudo
     * @param responsavelId identificador do pesquisador autenticado
     * @return estudo próprio, ou resultado vazio
     * @since 1.0
     */
    Optional<Estudo> findByIdAndResponsavelId(Long id, Long responsavelId);

    // <-------------------ALTERAÇÕES COORDENADAS DO ESTUDO------------------->

    /**
     * Bloqueia um estudo próprio até a transação terminar, antes de ler seu estado.
     *
     * <p>As alterações de protocolo e inclusões devem adotar o mesmo bloqueio.
     * Quando houver bloqueios de contas, adquiri-los antes do estudo e em ordem de ID.</p>
     *
     * @param id identificador do estudo
     * @param responsavelId pesquisador autenticado
     * @return estudo próprio com bloqueio de escrita, ou resultado vazio
     * @since 1.0
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Estudo e where e.id = :id and e.responsavel.id = :responsavelId")
    Optional<Estudo> bloquearPorIdEResponsavelId(@Param("id") Long id,
            @Param("responsavelId") Long responsavelId);

    /**
     * Verifica vínculos que impedem retirar o perfil de pesquisador.
     *
     * @param responsavelId identificador da conta em edição
     * @return {@code true} quando a conta é responsável por algum estudo
     * @since 1.0
     */
    boolean existsByResponsavelId(Long responsavelId);

    /**
     * Verifica vínculos que impedem retirar o perfil de coordenador.
     *
     * @param coordenadorId identificador da conta em edição
     * @return {@code true} quando a conta coordena algum estudo
     * @since 1.0
     */
    boolean existsByCoordenadorId(Long coordenadorId);

    /**
     * Localiza o estudo apenas quando o coordenador está vinculado a ele.
     *
     * @param id identificador do estudo a localizar
     * @param coordenadorId identificador do coordenador
     * @return estudo somente quando o identificador e o vínculo do coordenador corresponderem
     * @since 1.0
     */
    Optional<Estudo> findByIdAndCoordenadorId(Long id, Long coordenadorId);

    // Bloqueia o estudo vinculado ao coordenador durante o cadastro.
    /**
     * Busca e bloqueia para escrita o estudo associado ao coordenador informado.
     *
     * @param id identificador do estudo a localizar e bloquear
     * @param coordenadorId identificador do coordenador
     * @return estudo bloqueado quando existir e pertencer ao coordenador
     * @since 1.0
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT e FROM Estudo e
            WHERE e.id = :id
            AND e.coordenador.id = :coordenadorId
            """)
    Optional<Estudo> bloquearPorIdECoordenadorId(
            @Param("id") Long id,
            @Param("coordenadorId") Long coordenadorId
);
}
