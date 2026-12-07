package br.edu.uepb.clinicalstudypb.estudos.api;

import br.edu.uepb.clinicalstudypb.compartilhado.erro.ErroApi;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.service.CriterioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// <-------------------CRITÉRIOS DOS ESTUDOS------------------->
/**
 * Expõe as operações de configuração dos critérios dos estudos.
 *
 * @author Luiz
 * @version 1.0
 * @since 03/11/2026
 */
@RestController
@RequestMapping("/estudos/{estudoId}/criterios")
@Tag(name = "Critérios", description = "Configuração dos critérios de inclusão e exclusão dos estudos.")
@SecurityRequirement(name = "sessao")
@ApiResponses({
    @ApiResponse(responseCode = "401", description = "Sessão ausente ou expirada.",
            content = @Content(schema = @Schema(implementation = ErroApi.class))),
    @ApiResponse(responseCode = "403", description = "Perfil sem permissão ou CSRF inválido.",
            content = @Content(schema = @Schema(implementation = ErroApi.class)))
})
public class CriterioController {

    private final CriterioService criterios;

    /**
     * Inicializa o controller com o serviço de critérios.
     *
     * @param criterios serviço que cadastra, consulta, edita e remove critérios
     */
    public CriterioController(CriterioService criterios) {
        this.criterios = criterios;
    }

    // <-------------------CADASTRO------------------->

    /**
     * Cadastra um critério de inclusão ou exclusão no protocolo de um estudo em planejamento.
     *
     * @param estudoId identificador do estudo
     * @param entrada tipo e descrição do critério
     * @param usuarioAutenticado pesquisador responsável autenticado
     * @return dados do critério cadastrado
     * @since 1.0
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            summary = "Cadastrar critério",
            description = "Cadastra um critério de inclusão ou exclusão no protocolo de um estudo "
                    + "do pesquisador autenticado. O estudo deve estar em planejamento.",
            parameters = @Parameter(ref = "#/components/parameters/TokenCsrf")
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Critério cadastrado com sucesso."),
        @ApiResponse(responseCode = "400",
                description = "Dados inválidos ou estudo fora do estado de planejamento.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "404",
                description = "Estudo inexistente ou pertencente a outro pesquisador.",
                content = @Content(schema = @Schema(implementation = ErroApi.class)))
    })
    public CriterioResposta cadastrar(
            @PathVariable Long estudoId,
            @Valid @RequestBody CriterioCadastroEntrada entrada,
            @Parameter(hidden = true)
            @AuthenticationPrincipal UsuarioAutenticado usuarioAutenticado) {

        return criterios.cadastrar(estudoId, entrada, usuarioAutenticado);
    }

    // <-------------------CONFIGURAÇÃO DE EXCLUSÃO------------------->

    /**
     * Atualiza a declaração de ausência de critérios de exclusão do protocolo.
     *
     * @param estudoId identificador do estudo
     * @param entrada declaração sobre a existência de critérios de exclusão
     * @param usuarioAutenticado pesquisador responsável autenticado
     * @return configuração atualizada do protocolo
     * @since 1.0
     */
    @PutMapping("/exclusao")
    @Operation(
            summary = "Configurar critérios de exclusão",
            description = "Define se o protocolo do estudo não possui critérios de exclusão. "
                    + "A configuração só pode ser alterada enquanto o estudo estiver em planejamento.",
            parameters = @Parameter(ref = "#/components/parameters/TokenCsrf")
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200",
                description = "Configuração atualizada com sucesso."),
        @ApiResponse(responseCode = "400",
                description = "Configuração inconsistente ou estudo fora do estado de planejamento.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "404",
                description = "Estudo inexistente ou pertencente a outro pesquisador.",
                content = @Content(schema = @Schema(implementation = ErroApi.class)))
    })
    public CriterioExclusaoConfiguracaoResposta configurarExclusao(
            @PathVariable Long estudoId,
            @Valid @RequestBody CriterioExclusaoConfiguracaoEntrada entrada,
            @Parameter(hidden = true)
            @AuthenticationPrincipal UsuarioAutenticado usuarioAutenticado) {

        return criterios.configurarExclusao(
                estudoId,
                entrada,
                usuarioAutenticado
        );
    }

    // <-------------------LISTAGEM------------------->

    /**
     * Lista os critérios do protocolo de um estudo acessível ao usuário autenticado.
     *
     * @param estudoId identificador do estudo
     * @param usuarioAutenticado pesquisador responsável ou coordenador vinculado
     * @return critérios em ordem crescente de identificador, ou lista vazia
     * @since 1.0
     */
    @GetMapping
    @Operation(
            summary = "Listar critérios",
            description = "Lista os critérios cadastrados no protocolo de um estudo "
                    + "do pesquisador responsável ou do coordenador vinculado."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200",
                description = "Critérios cadastrados; pode retornar uma lista vazia."),
        @ApiResponse(responseCode = "404",
                description = "Estudo inexistente ou pertencente a outro pesquisador.",
                content = @Content(schema = @Schema(implementation = ErroApi.class)))
    })
    public List<CriterioResposta> listar(
            @PathVariable Long estudoId,
            @Parameter(hidden = true)
            @AuthenticationPrincipal UsuarioAutenticado usuarioAutenticado) {

        return criterios.listar(estudoId, usuarioAutenticado);
    }

    // <-------------------CONSULTA DA DECLARAÇÃO------------------->

    /**
     * Consulta a declaração de ausência de critérios de exclusão do protocolo.
     *
     * @param estudoId identificador do estudo
     * @param autenticado pesquisador responsável ou coordenador vinculado
     * @return declaração atual, ou {@code false} quando ainda não houver protocolo
     * @since 1.0
     */
    @ApiResponse(responseCode = "404", description = "Estudo inexistente ou fora do vínculo permitido.",
            content = @Content(schema = @Schema(implementation = ErroApi.class)))
    @GetMapping("/exclusao")
    @Operation(summary = "Consultar declaração de ausência de exclusões",
            description = "Disponível ao pesquisador responsável e ao coordenador vinculado, inclusive após o planejamento.")
    public CriterioExclusaoConfiguracaoResposta consultarExclusao(@PathVariable Long estudoId,
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioAutenticado autenticado) {
        return criterios.consultarExclusao(estudoId, autenticado);
    }

    // <-------------------EDIÇÃO E REMOÇÃO------------------->

    /**
     * Atualiza o tipo e a descrição de um critério do estudo.
     *
     * @param estudoId identificador do estudo
     * @param criterioId identificador do critério a editar
     * @param entrada novo tipo e descrição do critério
     * @param autenticado pesquisador responsável pelo estudo
     * @return dados atualizados do critério
     * @since 1.0
     */
    @ApiResponses({
        @ApiResponse(responseCode = "400", description = "Dados inválidos, inconsistência ou estudo fora de planejamento.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "404", description = "Registro inexistente ou fora do vínculo permitido.",
                content = @Content(schema = @Schema(implementation = ErroApi.class)))
    })
    @PutMapping("/{criterioId}")
    @Operation(summary = "Editar critério", description = "Somente o responsável, durante o planejamento.",
            parameters = @Parameter(ref = "#/components/parameters/TokenCsrf"))
    public CriterioResposta editar(@PathVariable Long estudoId, @PathVariable Long criterioId,
            @Valid @RequestBody CriterioCadastroEntrada entrada,
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioAutenticado autenticado) {
        return criterios.editar(estudoId, criterioId, entrada, autenticado);
    }

    /**
     * Remove um critério do protocolo do estudo.
     *
     * @param estudoId identificador do estudo
     * @param criterioId identificador do critério a remover
     * @param autenticado pesquisador responsável pelo estudo
     * @since 1.0
     */
    @ApiResponses({
        @ApiResponse(responseCode = "400", description = "Dados inválidos, inconsistência ou estudo fora de planejamento.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "404", description = "Registro inexistente ou fora do vínculo permitido.",
                content = @Content(schema = @Schema(implementation = ErroApi.class)))
    })
    @DeleteMapping("/{criterioId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remover critério", description = "Somente o responsável, durante o planejamento.",
            parameters = @Parameter(ref = "#/components/parameters/TokenCsrf"))
    public void remover(@PathVariable Long estudoId, @PathVariable Long criterioId,
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioAutenticado autenticado) {
        criterios.remover(estudoId, criterioId, autenticado);
    }
}
