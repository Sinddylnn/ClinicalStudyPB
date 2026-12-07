package br.edu.uepb.clinicalstudypb.estudos.api;

import br.edu.uepb.clinicalstudypb.compartilhado.erro.ErroApi;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao;
import br.edu.uepb.clinicalstudypb.estudos.service.RetiradaParticipanteService;
import br.edu.uepb.clinicalstudypb.estudos.service.SolicitacaoRetiradaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// <-------------------PEDIDOS DE RETIRADA DO COORDENADOR NA API------------------->
/**
 * Expõe a listagem e a conclusão de pedidos ao coordenador vinculado.
 *
 * @author Georis
 * @version 2.0
 * @since 28/11/2026
 */
@RestController
@RequestMapping("/estudos/{estudoId}/solicitacoes-retirada")
@Tag(name = "Pedidos de retirada voluntária")
@SecurityRequirement(name = "sessao")
@ApiResponses({
    @ApiResponse(responseCode = "401",
            description = "AUTENTICACAO_NECESSARIA: sessão ausente, expirada ou conta desativada.",
            content = @Content(schema = @Schema(implementation = ErroApi.class)))
})
public class SolicitacaoRetiradaController {

    private final SolicitacaoRetiradaService solicitacoes;
    private final RetiradaParticipanteService retiradas;

    /**
     * Recebe os serviços de consulta e conclusão dos pedidos.
     *
     * @param solicitacoes serviço de listagem dos pedidos
     * @param retiradas serviço que efetiva a retirada pelo RF16
     */
    public SolicitacaoRetiradaController(
            SolicitacaoRetiradaService solicitacoes,
            RetiradaParticipanteService retiradas) {
        this.solicitacoes = solicitacoes;
        this.retiradas = retiradas;
    }

    /**
     * Lista os pedidos de retirada do estudo vinculado ao coordenador.
     *
     * @param estudoId identificador do estudo
     * @param situacao filtro opcional de situação
     * @param autenticado coordenador conectado
     * @return pedidos do mais recente para o mais antigo
     * @since 2.0
     */
    @GetMapping
    @Operation(summary = "Listar pedidos de retirada",
            description = "Lista pedidos do estudo vinculado ao coordenador, com filtro opcional por situação.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Pedidos de retirada."),
        @ApiResponse(responseCode = "400",
                description = "REQUISICAO_INVALIDA: identificador do estudo ou filtro situacao inválido.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "403",
                description = "ACESSO_NEGADO ou TROCA_SENHA_OBRIGATORIA: "
                        + "Perfil sem permissão ou troca de senha obrigatória pendente.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "404",
                description = "RECURSO_NAO_ENCONTRADO: estudo fora do vínculo do coordenador.",
                content = @Content(schema = @Schema(implementation = ErroApi.class)))
    })
    public List<SolicitacaoRetiradaResposta> listar(
            @PathVariable Long estudoId,
            @Parameter(description = "Filtra pela situação atual do pedido. "
                    + "APROVADA, RECUSADA e CANCELADA são aceitas pelo enum, "
                    + "mas retornam uma lista vazia neste fluxo.")
            @RequestParam(required = false) SituacaoSolicitacao situacao,
            @Parameter(hidden = true)
            @AuthenticationPrincipal UsuarioAutenticado autenticado) {
        return solicitacoes.listar(estudoId, situacao, autenticado);
    }

    /**
     * Efetiva pelo RF16 a retirada solicitada pelo participante.
     *
     * @param estudoId identificador do estudo
     * @param solicitacaoId identificador do pedido
     * @param autenticado coordenador conectado
     * @return pedido concluído
     * @since 2.0
     */
    @PostMapping("/{solicitacaoId}/conclusao")
    @Operation(
            summary = "Concluir pedido de retirada",
            description = "Usa a mesma retirada do RF16, retirando a participação e cancelando visitas "
                    + "AGENDADA e pedidos de reagendamento PENDENTE da participação na mesma transação. "
                    + "Não existe recusa do pedido.",
            parameters = @Parameter(ref = "#/components/parameters/TokenCsrf")
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Retirada efetivada e pedido concluído.",
                content = @Content(schema = @Schema(implementation = SolicitacaoRetiradaResposta.class))),
        @ApiResponse(responseCode = "400",
                description = "SOLICITACAO_NAO_PENDENTE, ESTADO_ESTUDO_INVALIDO, "
                        + "PARTICIPACAO_JA_RETIRADA ou REQUISICAO_INVALIDA.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "403",
                description = "ACESSO_NEGADO, CSRF_INVALIDO ou TROCA_SENHA_OBRIGATORIA: "
                        + "perfil sem permissão, CSRF inválido ou troca de senha obrigatória pendente.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "404",
                description = "RECURSO_NAO_ENCONTRADO: estudo ou pedido fora do vínculo da rota.",
                content = @Content(schema = @Schema(implementation = ErroApi.class)))
    })
    public SolicitacaoRetiradaResposta concluir(
            @PathVariable Long estudoId,
            @PathVariable Long solicitacaoId,
            @Parameter(hidden = true)
            @AuthenticationPrincipal UsuarioAutenticado autenticado) {
        return retiradas.concluirSolicitacao(estudoId, solicitacaoId, autenticado);
    }
}
