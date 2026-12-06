package br.edu.uepb.clinicalstudypb.estudos.api;

import br.edu.uepb.clinicalstudypb.compartilhado.erro.ErroApi;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.service.RelatorioEstudoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Disponibiliza o relatório PDF de um estudo com as permissões do painel.
 *
 * @author Luiz
 * @version 2.0
 * @since 30/11/2026
 */
@RestController
@RequestMapping("/estudos/{estudoId}/relatorio")
@Tag(name = "Relatório do estudo")
@SecurityRequirement(name = "sessao")
public class RelatorioEstudoController {

    private final RelatorioEstudoService relatorios;

    /**
     * Inicializa o controller com o serviço de relatórios.
     *
     * @param relatorios serviço responsável pela geração do PDF
     */
    public RelatorioEstudoController(RelatorioEstudoService relatorios) {
        this.relatorios = relatorios;
    }

    /**
     * Gera e disponibiliza o relatório de um estudo acessível ao usuário.
     *
     * @param estudoId identificador do estudo
     * @param autenticado usuário autenticado
     * @return arquivo PDF para download
     * @since 2.0
     */
    @GetMapping
    @Operation(
            summary = "Gerar relatório PDF do estudo",
            description = "Disponível ao pesquisador responsável ou ao coordenador "
                    + "vinculado. O relatório contém a identificação, o estado, a data "
                    + "de geração em UTC e as mesmas contagens do painel de indicadores."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200",
                description = "Relatório gerado com sucesso",
                headers = @Header(name = "Content-Disposition",
                        description = "Arquivo PDF para download",
                        schema = @Schema(type = "string")),
                content = @Content(mediaType = "application/pdf",
                        schema = @Schema(type = "string", format = "binary"))),
        @ApiResponse(responseCode = "400",
                description = "REQUISICAO_INVALIDA: identificador do estudo inválido.",
                content = @Content(mediaType = "application/json",
                        schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "401",
                description = "AUTENTICACAO_NECESSARIA: sessão ausente ou inválida.",
                content = @Content(mediaType = "application/json",
                        schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "403",
                description = "ACESSO_NEGADO ou TROCA_SENHA_OBRIGATORIA: "
                        + "perfil sem permissão ou troca de senha obrigatória pendente.",
                content = @Content(mediaType = "application/json",
                        schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "404",
                description = "RECURSO_NAO_ENCONTRADO: estudo inexistente ou fora do vínculo autorizado.",
                content = @Content(mediaType = "application/json",
                        schema = @Schema(implementation = ErroApi.class))),
        @ApiResponse(responseCode = "500",
                description = "ERRO_INTERNO: erro na geração do PDF, sem expor detalhes internos.",
                content = @Content(mediaType = "application/json",
                        schema = @Schema(implementation = ErroApi.class)))
    })
    public ResponseEntity<byte[]> gerar(
            @PathVariable Long estudoId,
            @Parameter(hidden = true)
            @AuthenticationPrincipal UsuarioAutenticado autenticado) {

        byte[] pdf = relatorios.gerar(estudoId, autenticado);
        String nomeArquivo = "relatorio-estudo-" + estudoId + ".pdf";

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(nomeArquivo).build().toString())
                .cacheControl(CacheControl.noStore())
                .contentLength(pdf.length)
                .body(pdf);
    }
}
