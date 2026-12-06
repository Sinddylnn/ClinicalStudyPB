package br.edu.uepb.clinicalstudypb.estudos.api;

import br.edu.uepb.clinicalstudypb.compartilhado.erro.ErroApi;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao;
import br.edu.uepb.clinicalstudypb.estudos.service.SolicitacaoReagendamentoService;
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
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// <-------------------PEDIDOS DE REAGENDAMENTO DO COORDENADOR NA API------------------->
/**
 * Expõe a listagem, a aprovação e a recusa dos pedidos de reagendamento
 * ao coordenador vinculado ao estudo.
 *
 * @author Luiz
 * @version 2.0
 * @since 28/11/2026
 */
@RestController
@RequestMapping("/estudos/{estudoId}/solicitacoes-reagendamento")
@Tag(name = "Pedidos de reagendamento")
@SecurityRequirement(name = "sessao")
@ApiResponses({
    @ApiResponse(responseCode = "401",
            description = "AUTENTICACAO_NECESSARIA: sessão ausente, expirada ou conta desativada.",
            content = @Content(schema = @Schema(implementation = ErroApi.class)))
})
public class SolicitacaoReagendamentoController {

    private final SolicitacaoReagendamentoService solicitacoes;

    /**
     * Recebe o serviço responsável pelos pedidos de reagendamento.
     *
     * @param solicitacoes serviço de gestão dos pedidos
     */
    public SolicitacaoReagendamentoController(
            SolicitacaoReagendamentoService solicitacoes) {
        this.solicitacoes = solicitacoes;
    }

    // <-------------------LISTAGEM DOS PEDIDOS------------------->

    /**
     * Lista os pedidos de reagendamento do estudo vinculado ao coordenador.
     *
     * @param estudoId identificador do estudo
     * @param situacao filtro opcional de situação
     * @param autenticado coordenador conectado
     * @return pedidos do mais recente para o mais antigo
     * @since 2.0
     */
    @GetMapping
    @Operation(
            summary = "Listar pedidos de reagendamento",
            description = "Lista pedidos do estudo vinculado ao coordenador, "
                    + "com filtro opcional por situação.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Pedidos de reagendamento."),
        @ApiResponse(responseCode = "400",
                description = "REQUISICAO_INVALIDA: filtro situacao ou identificador inválido.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "403",
                description = "ACESSO_NEGADO ou TROCA_SENHA_OBRIGATORIA: "
                        + "Perfil sem permissão ou troca de senha obrigatória pendente.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "404",
                description = "RECURSO_NAO_ENCONTRADO: estudo fora do vínculo do coordenador.",
                content = @Content(schema = @Schema(implementation = ErroApi.class)))
    })
    public List<SolicitacaoReagendamentoResposta> listar(
            @PathVariable Long estudoId,
            @Parameter(description = "Filtra pela situação atual do pedido. CONCLUIDA pertence "
                    + "ao fluxo de retirada e retorna uma lista vazia.")
            @RequestParam(required = false) SituacaoSolicitacao situacao,
            @Parameter(hidden = true)
            @AuthenticationPrincipal UsuarioAutenticado autenticado) {
        return solicitacoes.listar(estudoId, situacao, autenticado);
    }

    // <-------------------APROVAÇÃO DO PEDIDO------------------->

    /**
     * Aprova um pedido de reagendamento e atualiza a data da visita.
     *
     * @param estudoId identificador do estudo
     * @param solicitacaoId identificador do pedido
     * @param entrada nova data e hora aprovada
     * @param autenticado coordenador conectado
     * @return pedido aprovado
     * @since 2.0
     */
    @PostMapping("/{solicitacaoId}/aprovacao")
    @Operation(
            summary = "Aprovar pedido de reagendamento",
            description = "Aprova o pedido PENDENTE, atualiza a data da mesma visita "
                    + "e limpa a confirmação de presença.",
            parameters = @Parameter(ref = "#/components/parameters/TokenCsrf")
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200",
                description = "Pedido aprovado e visita reagendada.",
                content = @Content(schema = @Schema(
                        implementation = SolicitacaoReagendamentoResposta.class))),
        @ApiResponse(responseCode = "400",
                description = "SOLICITACAO_NAO_PENDENTE, PARTICIPACAO_INVALIDA, "
                        + "ESTADO_ESTUDO_INVALIDO, TRANSICAO_VISITA_INVALIDA, "
                        + "DATA_VISITA_INVALIDA, VALIDACAO_INVALIDA ou REQUISICAO_INVALIDA.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "403",
                description = "ACESSO_NEGADO, CSRF_INVALIDO ou TROCA_SENHA_OBRIGATORIA: "
                        + "perfil sem permissão, CSRF inválido ou troca de senha obrigatória pendente.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "404",
                description = "RECURSO_NAO_ENCONTRADO: estudo ou pedido fora do vínculo da rota.",
                content = @Content(schema = @Schema(implementation = ErroApi.class)))
    })
    public SolicitacaoReagendamentoResposta aprovar(
            @PathVariable Long estudoId,
            @PathVariable Long solicitacaoId,
            @Valid @RequestBody AprovacaoReagendamentoEntrada entrada,
            @Parameter(hidden = true)
            @AuthenticationPrincipal UsuarioAutenticado autenticado) {
        return solicitacoes.aprovar(
                estudoId, solicitacaoId, entrada, autenticado);
    }

    // <-------------------RECUSA DO PEDIDO------------------->

    /**
     * Recusa um pedido de reagendamento com justificativa.
     *
     * @param estudoId identificador do estudo
     * @param solicitacaoId identificador do pedido
     * @param entrada justificativa da recusa
     * @param autenticado coordenador conectado
     * @return pedido recusado
     * @since 2.0
     */
    @PostMapping("/{solicitacaoId}/recusa")
    @Operation(
            summary = "Recusar pedido de reagendamento",
            description = "Recusa o pedido PENDENTE com justificativa obrigatória, "
                    + "mantendo a data e a confirmação de presença da visita.",
            parameters = @Parameter(ref = "#/components/parameters/TokenCsrf")
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200",
                description = "Pedido recusado.",
                content = @Content(schema = @Schema(
                        implementation = SolicitacaoReagendamentoResposta.class))),
        @ApiResponse(responseCode = "400",
                description = "SOLICITACAO_NAO_PENDENTE, PARTICIPACAO_INVALIDA, "
                        + "ESTADO_ESTUDO_INVALIDO, TRANSICAO_VISITA_INVALIDA, "
                        + "JUSTIFICATIVA_RECUSA_INVALIDA ou REQUISICAO_INVALIDA.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "403",
                description = "ACESSO_NEGADO, CSRF_INVALIDO ou TROCA_SENHA_OBRIGATORIA: "
                        + "perfil sem permissão, CSRF inválido ou troca de senha obrigatória pendente.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "404",
                description = "RECURSO_NAO_ENCONTRADO: estudo ou pedido fora do vínculo da rota.",
                content = @Content(schema = @Schema(implementation = ErroApi.class)))
    })
    public SolicitacaoReagendamentoResposta recusar(
            @PathVariable Long estudoId,
            @PathVariable Long solicitacaoId,
            @RequestBody RecusaReagendamentoEntrada entrada,
            @Parameter(hidden = true)
            @AuthenticationPrincipal UsuarioAutenticado autenticado) {
        return solicitacoes.recusar(
                estudoId, solicitacaoId, entrada, autenticado);
    }
}
