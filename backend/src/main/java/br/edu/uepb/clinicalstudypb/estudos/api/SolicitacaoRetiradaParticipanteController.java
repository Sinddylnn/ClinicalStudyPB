package br.edu.uepb.clinicalstudypb.estudos.api;

import br.edu.uepb.clinicalstudypb.compartilhado.erro.ErroApi;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.service.SolicitacaoRetiradaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// <-------------------PEDIDO DE RETIRADA DO PARTICIPANTE NA API------------------->
/**
 * Expõe o pedido de retirada voluntária pela sessão do participante.
 *
 * @author Georis
 * @version 2.0
 * @since 28/11/2026
 */
@RestController
@RequestMapping("/participante/estudos")
@Tag(name = "Participante (aplicativo)",
        description = "Ações e consultas do participante autenticado no aplicativo.")
@SecurityRequirement(name = "sessao")
@ApiResponses({
    @ApiResponse(responseCode = "401",
            description = "AUTENTICACAO_NECESSARIA: sessão ausente, expirada ou conta desativada.",
            content = @Content(schema = @Schema(implementation = ErroApi.class))),
    @ApiResponse(responseCode = "403",
            description = "ACESSO_NEGADO, CSRF_INVALIDO ou TROCA_SENHA_OBRIGATORIA: "
                    + "perfil sem permissão, CSRF inválido ou troca de senha obrigatória pendente.",
            content = @Content(schema = @Schema(implementation = ErroApi.class)))
})
public class SolicitacaoRetiradaParticipanteController {

    private final SolicitacaoRetiradaService solicitacoes;

    /**
     * Recebe o serviço dos pedidos de retirada do participante.
     *
     * @param solicitacoes serviço responsável pelos pedidos
     */
    public SolicitacaoRetiradaParticipanteController(
            SolicitacaoRetiradaService solicitacoes) {
        this.solicitacoes = solicitacoes;
    }

    /**
     * Cria um pedido de retirada para o estudo da própria participação.
     *
     * @param estudoId identificador do estudo
     * @param entrada motivo opcional do pedido
     * @param autenticado participante conectado
     * @return pedido pendente criado
     * @since 2.0
     */
    @PostMapping("/{estudoId}/retirada-solicitacoes")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            summary = "Pedir retirada voluntária",
            description = "Cria um pedido PENDENTE para a participação da conta autenticada. "
                    + "O corpo e o motivo são opcionais; o pedido não retira o participante sozinho.",
            parameters = @Parameter(ref = "#/components/parameters/TokenCsrf")
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Pedido criado.",
                content = @Content(schema = @Schema(
                        implementation = SolicitacaoRetiradaParticipanteResposta.class))),
        @ApiResponse(responseCode = "400",
                description = "PARTICIPACAO_INVALIDA, ESTADO_ESTUDO_INVALIDO, "
                        + "VALIDACAO_INVALIDA ou REQUISICAO_INVALIDA.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "404",
                description = "RECURSO_NAO_ENCONTRADO: estudo sem participação da conta autenticada.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "409",
                description = "SOLICITACAO_JA_PENDENTE: já existe pedido pendente para a participação.",
                content = @Content(schema = @Schema(implementation = ErroApi.class)))
    })
    public SolicitacaoRetiradaParticipanteResposta pedir(
            @PathVariable Long estudoId,
            @Valid @RequestBody(required = false) PedidoRetiradaEntrada entrada,
            @Parameter(hidden = true)
            @AuthenticationPrincipal UsuarioAutenticado autenticado) {
        return solicitacoes.pedir(estudoId, entrada, autenticado);
    }
}
