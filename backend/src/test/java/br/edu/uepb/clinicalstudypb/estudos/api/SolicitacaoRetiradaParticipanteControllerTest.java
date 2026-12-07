package br.edu.uepb.clinicalstudypb.estudos.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.edu.uepb.clinicalstudypb.compartilhado.erro.ConflitoException;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.ConfiguracaoSeguranca;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.RespostaErroSeguranca;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao;
import br.edu.uepb.clinicalstudypb.estudos.service.SolicitacaoRetiradaService;
import br.edu.uepb.clinicalstudypb.usuarios.PerfilUsuario;
import br.edu.uepb.clinicalstudypb.usuarios.Usuario;
import br.edu.uepb.clinicalstudypb.usuarios.repository.UsuarioRepository;
import br.edu.uepb.clinicalstudypb.usuarios.service.AutenticacaoService;
import br.edu.uepb.clinicalstudypb.compartilhado.erro.RegraNegocioException;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

// <-------------------CONTRATO HTTP DO PEDIDO DE RETIRADA DO PARTICIPANTE------------------->
/**
 * Testa sessão, CSRF, validação e resposta do endpoint de pedido voluntário.
 *
 * @author Georis
 * @version 2.0
 * @since 28/11/2026
 */
@WebMvcTest(SolicitacaoRetiradaParticipanteController.class)
@Import({
        ConfiguracaoSeguranca.class,
        RespostaErroSeguranca.class,
        AutenticacaoService.class
})
class SolicitacaoRetiradaParticipanteControllerTest {

    private static final String ROTA =
            "/participante/estudos/30/retirada-solicitacoes";

    @Autowired private MockMvc mvc;
    @MockitoBean private UsuarioRepository usuarios;
    @MockitoBean private SolicitacaoRetiradaService solicitacoes;
    private Usuario participante;

    /**
     * Prepara os dados, usuários e vínculos necessários ao cenário de teste.
     *
     * @since 2.0
     */
    @BeforeEach
    void preparar() {
        participante = conta(5L, PerfilUsuario.PARTICIPANTE);
        when(usuarios.findById(5L)).thenReturn(Optional.of(participante));
    }

    /**
     * Aceita pedido de retirada sem corpo.
     *
     * @since 2.0
     */
    @Test
    void participantePedeRetiradaSemCorpo() throws Exception {
        when(solicitacoes.pedir(eq(30L), isNull(), any(UsuarioAutenticado.class)))
                .thenReturn(resposta(null));

        mvc.perform(post(ROTA).with(user(new UsuarioAutenticado(participante))).with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.situacao").value("PENDENTE"))
                .andExpect(jsonPath("$.motivo").doesNotExist())
                .andExpect(jsonPath("$.encerradaEm").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.respondidaPor").doesNotExist())
                .andExpect(jsonPath("$.respondidaPorId").doesNotExist());
    }

    /**
     * Aceita objeto vazio e trim do motivo.
     *
     * @since 2.0
     */
    @Test
    void aceitaObjetoVazioETrimDoMotivo() throws Exception {
        when(solicitacoes.pedir(eq(30L), any(PedidoRetiradaEntrada.class),
                any(UsuarioAutenticado.class))).thenReturn(resposta("Motivo"));

        mvc.perform(post(ROTA).with(user(new UsuarioAutenticado(participante))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isCreated());

        mvc.perform(post(ROTA).with(user(new UsuarioAutenticado(participante))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"  Motivo  \"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.motivo").value("Motivo"));
        verify(solicitacoes).pedir(eq(30L),
                argThat(entrada ->
                        "Motivo".equals(entrada.motivo())),
                any(UsuarioAutenticado.class));
    }

    /**
     * Trata motivo formado apenas por espaços como ausente.
     *
     * @since 2.0
     */
    @Test
    void motivoSomenteComEspacosETratadoComoOpcional() throws Exception {
        when(solicitacoes.pedir(eq(30L), any(PedidoRetiradaEntrada.class),
                any(UsuarioAutenticado.class))).thenReturn(resposta(null));

        mvc.perform(post(ROTA).with(user(new UsuarioAutenticado(participante))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"   \"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.situacao").value("PENDENTE"))
                .andExpect(jsonPath("$.motivo").doesNotExist());

        verify(solicitacoes).pedir(eq(30L),
                argThat(entrada ->
                        entrada != null && "".equals(entrada.motivo())),
                any(UsuarioAutenticado.class));
    }

    /**
     * Retorna HTTP 400 quando o motivo excede 500 caracteres.
     *
     * @since 2.0
     */
    @Test
    void motivoAcimaDe500CaracteresRetornaErroDeValidacao() throws Exception {
        mvc.perform(post(ROTA).with(user(new UsuarioAutenticado(participante))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"" + "x".repeat(501) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACAO_INVALIDA"))
                .andExpect(jsonPath("$.errosCampos.motivo").exists());

        verify(solicitacoes, never()).pedir(any(), any(), any());
    }

    /**
     * Outros perfis recebem HTTP 403.
     *
     * @param perfil perfil atribuído à conta usada no cenário
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = PerfilUsuario.class,
            names = {"COORDENADOR", "PESQUISADOR", "ADMINISTRADOR"})
    void outrosPerfisRecebem403(PerfilUsuario perfil) throws Exception {
        Usuario outro = conta(50L, perfil);
        when(usuarios.findById(50L)).thenReturn(Optional.of(outro));

        mvc.perform(post(ROTA).with(user(new UsuarioAutenticado(outro))).with(csrf()))
                .andExpect(status().isForbidden());

        verify(solicitacoes, never()).pedir(any(), any(), any());
    }

    /**
     * Rejeita a requisição sem token CSRF com HTTP 403.
     *
     * @since 2.0
     */
    @Test
    void csrfAusenteRecebe403() throws Exception {
        mvc.perform(post(ROTA).with(user(new UsuarioAutenticado(participante))))
                .andExpect(status().isForbidden());
        verify(solicitacoes, never()).pedir(any(), any(), any());
    }

    /**
     * Sessão ausente recebe HTTP 401.
     *
     * @since 2.0
     */
    @Test
    void sessaoAusenteRecebe401() throws Exception {
        mvc.perform(post(ROTA).with(csrf()))
                .andExpect(status().isUnauthorized());
        verify(solicitacoes, never()).pedir(any(), any(), any());
    }

    /**
     * Encaminha HTTP 404 e HTTP 409 do serviço.
     *
     * @since 2.0
     */
    @Test
    void encaminha404E409DoServico() throws Exception {
        when(solicitacoes.pedir(eq(30L), isNull(), any(UsuarioAutenticado.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Estudo não encontrado."));
        mvc.perform(post(ROTA).with(user(new UsuarioAutenticado(participante))).with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("RECURSO_NAO_ENCONTRADO"));

        when(solicitacoes.pedir(eq(30L), isNull(), any(UsuarioAutenticado.class)))
                .thenThrow(new ConflitoException(
                        "SOLICITACAO_JA_PENDENTE", "Já existe pedido pendente."));
        mvc.perform(post(ROTA).with(user(new UsuarioAutenticado(participante))).with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("SOLICITACAO_JA_PENDENTE"));
    }

    /**
     * Regras de negócio do pedido retornam HTTP 400 com código.
     *
     * @param codigo código de erro esperado na resposta
     * @since 2.0
     */
    @ParameterizedTest
    @ValueSource(strings = {"PARTICIPACAO_INVALIDA", "ESTADO_ESTUDO_INVALIDO"})
    void regrasDeNegocioDoPedidoRetornam400ComCodigo(String codigo) throws Exception {
        when(solicitacoes.pedir(eq(30L), isNull(), any(UsuarioAutenticado.class)))
                .thenThrow(new RegraNegocioException(codigo, "Pedido não permitido."));

        mvc.perform(post(ROTA).with(user(new UsuarioAutenticado(participante))).with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value(codigo));
    }

    /**
     * Aceita motivos com um e com 500 caracteres.
     *
     * @param tamanho comprimento do motivo submetido para validação
     * @since 2.0
     */
    @ParameterizedTest
    @ValueSource(ints = {1, 500})
    void aceitaMotivoNosLimitesDeUmE500Caracteres(int tamanho) throws Exception {
        String motivo = "x".repeat(tamanho);
        when(solicitacoes.pedir(eq(30L), any(PedidoRetiradaEntrada.class),
                any(UsuarioAutenticado.class))).thenReturn(resposta(motivo));

        mvc.perform(post(ROTA).with(user(new UsuarioAutenticado(participante))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"" + motivo + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.motivo").value(motivo));
    }

    /**
     * Ignora os espaços externos ao validar o limite de 500 caracteres do motivo.
     *
     * @since 2.0
     */
    @Test
    void espacosDasPontasNaoContamNoLimiteDe500Caracteres() throws Exception {
        String motivo = "x".repeat(500);
        when(solicitacoes.pedir(eq(30L), any(PedidoRetiradaEntrada.class),
                any(UsuarioAutenticado.class))).thenReturn(resposta(motivo));

        mvc.perform(post(ROTA).with(user(new UsuarioAutenticado(participante))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"   " + motivo + "   \"}"))
                .andExpect(status().isCreated());

        verify(solicitacoes).pedir(eq(30L),
                argThat(entrada ->
                        entrada != null && motivo.equals(entrada.motivo())),
                any(UsuarioAutenticado.class));
    }

    /**
     * Monta a resposta do pedido de retirada com a situação informada.
     *
     * @param motivo motivo informado no pedido de retirada
     * @return resposta de retirada pendente com o motivo informado
     * @since 2.0
     */
    private SolicitacaoRetiradaParticipanteResposta resposta(String motivo) {
        return new SolicitacaoRetiradaParticipanteResposta(
                701L, SituacaoSolicitacao.PENDENTE, motivo, Instant.now(), null);
    }

    /**
     * Cria uma conta de teste com o perfil informado.
     *
     * @param id identificador atribuído à conta de teste
     * @param perfil perfil atribuído à conta usada no cenário
     * @return conta persistida com o perfil informado para o teste
     * @since 2.0
     */
    private Usuario conta(Long id, PerfilUsuario perfil) {
        Usuario usuario = new Usuario(
                "Usuario " + id, "usuario" + id + "@teste.com", "senha-ficticia", perfil);
        ReflectionTestUtils.setField(usuario, "id", id);
        return usuario;
    }
}
