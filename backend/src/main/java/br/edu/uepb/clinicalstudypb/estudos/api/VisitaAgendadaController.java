package br.edu.uepb.clinicalstudypb.estudos.api;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PatchMapping;

import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.compartilhado.erro.ErroApi;
import br.edu.uepb.clinicalstudypb.estudos.service.VisitaAgendadaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Disponibiliza os endpoints de consulta, agendamento, reagendamento
 * e registro da situação das visitas.
 *
 * @author Luiz
 * @version 2.0
 * @since 29/11/2026
 */
@RestController
@RequestMapping("/estudos/{estudoId}/participacoes/{participacaoId}/visitas")
@Tag(name = "Visitas agendadas")
@SecurityRequirement(name = "sessao")
public class VisitaAgendadaController {

    private final VisitaAgendadaService visitas;

    /**
     * Inicializa o controller com o serviço de visitas.
     *
     * @param visitas serviço responsável pelas visitas agendadas
     */
    public VisitaAgendadaController(VisitaAgendadaService visitas) {
        this.visitas = visitas;
    }

    // <-------CONSULTA DE VISITA------->
    /**
     * Consulta os dados de uma visita agendada.
     *
     * @param estudoId identificador do estudo
     * @param participacaoId identificador da participação
     * @param visitaAgendadaId identificador da visita
     * @param autenticado usuário autenticado
     * @return dados da visita
     * @since 2.0
     */
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Visita encontrada"),
        @ApiResponse(responseCode = "401", description = "Usuário não autenticado"),
        @ApiResponse(responseCode = "403", description = "Acesso negado"),
        @ApiResponse(responseCode = "404", description = "Estudo, participação ou visita não encontrada")
    })
    @GetMapping("/{visitaAgendadaId}")
    @Operation(summary = "Consultar visita agendada",
            description = "A resposta inclui presencaConfirmadaEm, preenchido quando o participante confirmou "
                    + "presença na data atual da visita.")
    public VisitaAgendadaResposta consultarVisita(
            @PathVariable Long estudoId,
            @PathVariable Long participacaoId,
            @PathVariable Long visitaAgendadaId,
            @Parameter(hidden = true)
            @AuthenticationPrincipal UsuarioAutenticado autenticado) {

        return visitas.consultarVisita(
                estudoId,
                participacaoId,
                visitaAgendadaId,
                autenticado);
    }

    // <-------AGENDAMENTO DE VISITAS------->
    /**
     * Recebe uma solicitação de agendamento de visita.
     *
     * @param estudoId identificador do estudo
     * @param participacaoId identificador da participação
     * @param entrada dados para o agendamento
     * @param autenticado usuário autenticado
     * @return dados da visita agendada
     * @since 2.0
     */
    @Parameter(ref = "#/components/parameters/TokenCsrf")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Visita agendada com sucesso; a resposta inclui presencaConfirmadaEm."),
        @ApiResponse(responseCode = "400",
                description = "VALIDACAO_INVALIDA, ESTADO_ESTUDO_INVALIDO, PARTICIPACAO_INVALIDA ou DATA_VISITA_INVALIDA.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "401", description = "Usuário não autenticado.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "403", description = "Acesso negado ou CSRF inválido.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "404",
                description = "RECURSO_NAO_ENCONTRADO: estudo, participação ou visita prevista não encontrada.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "409", description = "VISITA_JA_AGENDADA: já existe agendamento pendente.",
                content = @Content(schema = @Schema(implementation = ErroApi.class)))
    })

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Agendar visita de participante",
            description = "A resposta inclui presencaConfirmadaEm, inicialmente null.")
    public VisitaAgendadaResposta agendar(
            @PathVariable Long estudoId,
            @PathVariable Long participacaoId,
            @Valid @RequestBody VisitaAgendadaCadastroEntrada entrada,
            @Parameter(hidden = true)
            @AuthenticationPrincipal UsuarioAutenticado autenticado) {

        return visitas.agendar(
                estudoId,
                participacaoId,
                entrada,
                autenticado);
    }

    // <-------REAGENDAMENTO DE VISITAS------->
    /**
     * Recebe uma solicitação para alterar a data de uma visita.
     *
     * @param estudoId identificador do estudo
     * @param participacaoId identificador da participação
     * @param visitaAgendadaId identificador da visita agendada
     * @param entrada dados do reagendamento
     * @param autenticado usuário autenticado
     * @return dados atualizados da visita
     * @since 2.0
     */
    @Parameter(ref = "#/components/parameters/TokenCsrf")
    @ApiResponses({
        @ApiResponse(responseCode = "200",
                description = "Visita reagendada com sucesso; presencaConfirmadaEm é limpa quando a data muda."),
        @ApiResponse(responseCode = "400",
                description = "ESTADO_ESTUDO_INVALIDO, PARTICIPACAO_INVALIDA, TRANSICAO_VISITA_INVALIDA, "
                        + "DATA_VISITA_INVALIDA ou VALIDACAO_INVALIDA.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "401", description = "Usuário não autenticado.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "403", description = "Acesso negado ou CSRF inválido.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "404", description = "RECURSO_NAO_ENCONTRADO: visita agendada não encontrada.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
    })

    // Altera a data de uma visita agendada
    @PutMapping("/{visitaAgendadaId}")
    @Operation(summary = "Reagendar visita de participante",
            description = "Quando a data muda, a confirmação de presença é limpa. "
                    + "A visita permanece AGENDADA e mantém o mesmo ID.")
    public VisitaAgendadaResposta reagendar(
            @PathVariable Long estudoId,
            @PathVariable Long participacaoId,
            @PathVariable Long visitaAgendadaId,
            @Valid @RequestBody VisitaAgendadaReagendamentoEntrada entrada,
            @Parameter(hidden = true)
            @AuthenticationPrincipal UsuarioAutenticado autenticado) {

        return visitas.reagendar(
                estudoId,
                participacaoId,
                visitaAgendadaId,
                entrada,
                autenticado);
    }


    // <-------REGISTRO DE SITUACAO DE VISITAS------->
    /**
     * Registra a realização, ausência ou cancelamento de uma visita.
     *
     * @param estudoId identificador do estudo
     * @param participacaoId identificador da participação
     * @param visitaAgendadaId identificador da visita agendada
     * @param entrada situação e motivo do registro
     * @param autenticado usuário autenticado
     * @return dados atualizados da visita
     * @since 2.0
     */
    @Parameter(ref = "#/components/parameters/TokenCsrf")
    @ApiResponses({
        @ApiResponse(responseCode = "200",
                description = "Situação registrada; a resposta inclui presencaConfirmadaEm. "
                        + "O pedido de reagendamento pendente da visita passa a CANCELADA, sem responsável."),
        @ApiResponse(responseCode = "400",
                description = "ESTADO_ESTUDO_INVALIDO, PARTICIPACAO_INVALIDA, TRANSICAO_VISITA_INVALIDA ou VALIDACAO_INVALIDA.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "401", description = "Usuário não autenticado.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "403", description = "Acesso negado ou CSRF inválido.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "404",
                description = "RECURSO_NAO_ENCONTRADO: estudo, participação ou visita não encontrada.",
                content = @Content(schema = @Schema(implementation = ErroApi.class)))
    })
    @PatchMapping("/{visitaAgendadaId}/situacao")
    @Operation(summary = "Registrar situação de visita",
            description = "Registra REALIZADA, AUSENTE ou CANCELADA e inclui presencaConfirmadaEm na resposta. "
                    + "O pedido de reagendamento pendente da visita passa a CANCELADA, sem responsável.")
    public VisitaAgendadaResposta registrarSituacao(
            @PathVariable Long estudoId,
            @PathVariable Long participacaoId,
            @PathVariable Long visitaAgendadaId,
            @Valid @RequestBody VisitaAgendadaSituacaoEntrada entrada,
            @Parameter(hidden = true)
            @AuthenticationPrincipal UsuarioAutenticado autenticado) {

        return visitas.registrarSituacao(
                estudoId,
                participacaoId,
                visitaAgendadaId,
                entrada,
                autenticado);
    }


    // <-------CORRECAO DE SITUACAO DE VISITAS------->
    /**
     * Corrige a situação final de uma visita.
     *
     * @param estudoId identificador do estudo
     * @param participacaoId identificador da participação
     * @param visitaAgendadaId identificador da visita
     * @param entrada dados da correção
     * @param autenticado usuário autenticado
     * @return correção registrada
     * @since 2.0
     */
    @Parameter(ref = "#/components/parameters/TokenCsrf")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Correção registrada com sucesso"),
        @ApiResponse(responseCode = "400",
                description = "ESTADO_ESTUDO_INVALIDO, PARTICIPACAO_INVALIDA, TRANSICAO_VISITA_INVALIDA, "
                        + "VALIDACAO_INVALIDA ou CORRECAO_BLOQUEADA.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "401", description = "Usuário não autenticado.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "403", description = "Acesso negado ou CSRF inválido.",
                content = @Content(schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "404",
                description = "RECURSO_NAO_ENCONTRADO: estudo, participação ou visita não encontrada.",
                content = @Content(schema = @Schema(implementation = ErroApi.class)))
    })
    @PostMapping("/{visitaAgendadaId}/correcoes")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Corrigir situação de visita")
    public CorrecaoVisitaResposta corrigirSituacao(
            @PathVariable Long estudoId,
            @PathVariable Long participacaoId,
            @PathVariable Long visitaAgendadaId,
            @Valid @RequestBody CorrecaoVisitaEntrada entrada,
            @Parameter(hidden = true)
            @AuthenticationPrincipal UsuarioAutenticado autenticado) {

        return visitas.corrigirSituacao(
                estudoId, participacaoId,
                visitaAgendadaId, entrada, autenticado);
    }


}
