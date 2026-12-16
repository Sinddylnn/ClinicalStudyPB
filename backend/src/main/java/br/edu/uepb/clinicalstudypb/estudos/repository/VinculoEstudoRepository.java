package br.edu.uepb.clinicalstudypb.estudos.repository;

import br.edu.uepb.clinicalstudypb.estudos.PapelEstudo;
import br.edu.uepb.clinicalstudypb.estudos.VinculoEstudo;
import java.util.List;
import java.util.Optional;
import org.springframework.data.repository.Repository;

// <-------------------VÍNCULOS ENTRE CONTAS E ESTUDOS------------------->
/**
 * Consulta os vínculos entre contas e estudos (RF31).
 *
 * <p>Estende {@link Repository}, e não {@code JpaRepository}, para não oferecer
 * gravação: nesta versão os vínculos são mantidos pelo banco.</p>
 *
 * @version 1.0
 * @since 16/12/2026
 */
public interface VinculoEstudoRepository extends Repository<VinculoEstudo, Long> {

    /**
     * Lista os vínculos de uma conta em todos os estudos.
     *
     * @param usuarioId identificador da conta
     * @return vínculos da conta, em ordem de estudo
     * @since 1.0
     */
    List<VinculoEstudo> findByUsuarioIdOrderByEstudoId(Long usuarioId);

    /**
     * Lista as contas vinculadas a um estudo.
     *
     * @param estudoId identificador do estudo
     * @return vínculos do estudo, em ordem de criação
     * @since 1.0
     */
    List<VinculoEstudo> findByEstudoIdOrderById(Long estudoId);

    /**
     * Busca o papel de uma conta em um estudo.
     *
     * @param usuarioId identificador da conta
     * @param estudoId identificador do estudo
     * @return o vínculo, se a conta estiver ligada ao estudo
     * @since 1.0
     */
    Optional<VinculoEstudo> findByUsuarioIdAndEstudoId(Long usuarioId, Long estudoId);

    /**
     * Confere se a conta tem determinado papel no estudo.
     *
     * @param usuarioId identificador da conta
     * @param estudoId identificador do estudo
     * @param papel papel procurado
     * @return {@code true} se o vínculo existir
     * @since 1.0
     */
    boolean existsByUsuarioIdAndEstudoIdAndPapel(Long usuarioId, Long estudoId, PapelEstudo papel);
}
