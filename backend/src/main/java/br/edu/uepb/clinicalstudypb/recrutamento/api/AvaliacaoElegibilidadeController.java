package br.edu.uepb.clinicalstudypb.recrutamento.api;

import br.edu.uepb.clinicalstudypb.compartilhado.erro.ErroApi;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.recrutamento.service.AvaliacaoElegibilidadeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// <-------------------AVALIAÇÃO DE ELEGIBILIDADE------------------->
/**
 * Expõe as operações HTTP relacionadas a avaliação elegibilidade.
 *
 * @author Luiz
 * @version 1.0
 * @since 04/11/2026
 */
@RestController
@RequestMapping("/estudos/{estudoId}/candidatos/{candidatoId}/elegibilidade")
@Tag(
        name = "Elegibilidade",
        description = "Consulta e avaliação dos critérios de elegibilidade dos candidatos."
)
@SecurityRequirement(name = "sessao")
@ApiResponses({
    @ApiResponse(
            responseCode = "401",
            description = "Sessão ausente ou expirada.",
            content = @Content(schema = @Schema(implementation = ErroApi.class))
    ),
    @ApiResponse(
            responseCode = "403",
            description = "Perfil sem permissão ou CSRF inválido.",
            content = @Content(schema = @Schema(implementation = ErroApi.class))
    )
})
public class AvaliacaoElegibilidadeController {

    private final AvaliacaoElegibilidadeService avaliacoes;

    /**
     * Inicializa o controller com o serviço de avaliação de elegibilidade.
     *
     * @param avaliacoes serviço que consulta e registra avaliações
     */
    public AvaliacaoElegibilidadeController(
            AvaliacaoElegibilidadeService avaliacoes) {
        this.avaliacoes = avaliacoes;
    }

    // <-------------------CONSULTAR AVALIAÇÃO------------------->

    /**
     * Consulta critérios, respostas e situação de elegibilidade do candidato.
     *
     * @param estudoId identificador do estudo
     * @param candidatoId identificador do candidato
     * @param autenticado pesquisador responsável ou coordenador vinculado
     * @return avaliação e situação de elegibilidade do candidato
     * @since 1.0
     */
    @GetMapping
    @Operation(
            summary = "Consultar avaliação de elegibilidade",
            description = "Consulta os critérios, as respostas e a situação "
                    + "de elegibilidade de um candidato. Leitura permitida ao pesquisador responsável "
                    + "ou ao coordenador vinculado, inclusive após a inclusão."
    )
    @ApiResponses({
        @ApiResponse(
                responseCode = "200",
                description = "Avaliação consultada com sucesso."
        ),
        @ApiResponse(
                responseCode = "404",
                description = "Estudo ou candidato não encontrado.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))
        )
    })
    public AvaliacaoElegibilidadeResposta consultar(
            @PathVariable Long estudoId,
            @PathVariable Long candidatoId,
            @Parameter(hidden = true)
            @AuthenticationPrincipal UsuarioAutenticado autenticado) {

        return avaliacoes.obter(estudoId, candidatoId, autenticado);
    }

    // <-------------------SALVAR AVALIAÇÃO------------------->

    /**
     * Registra as respostas dos critérios e recalcula a elegibilidade do candidato.
     *
     * @param estudoId identificador do estudo
     * @param candidatoId identificador do candidato
     * @param entrada respostas informadas para os critérios avaliados
     * @param autenticado coordenador vinculado ao estudo
     * @return avaliação salva com a situação de elegibilidade atualizada
     * @since 1.0
     */
    @PutMapping
    @Operation(
            summary = "Salvar avaliação de elegibilidade",
            description = "Registra as respostas dos critérios e calcula "
                    + "a situação de elegibilidade do candidato. "
                    + "Operação exclusiva do coordenador vinculado, "
                    + "durante o recrutamento e antes da inclusão do candidato.",
            parameters = @Parameter(ref = "#/components/parameters/TokenCsrf")
    )
    @ApiResponses({
        @ApiResponse(
                responseCode = "200",
                description = "Avaliação salva com sucesso."
        ),
        @ApiResponse(
                responseCode = "400",
                description = "Respostas inválidas, estudo fora de recrutamento ou CANDIDATO_JA_INCLUIDO.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))
        ),
        @ApiResponse(
                responseCode = "404",
                description = "Estudo ou candidato não encontrado.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))
        )
    })
    public AvaliacaoElegibilidadeResposta salvar(
            @PathVariable Long estudoId,
            @PathVariable Long candidatoId,
            @Valid @RequestBody AvaliacaoElegibilidadeEntrada entrada,
            @Parameter(hidden = true)
            @AuthenticationPrincipal UsuarioAutenticado autenticado) {

        return avaliacoes.salvar(
                estudoId,
                candidatoId,
                entrada,
                autenticado
        );
    }
}
