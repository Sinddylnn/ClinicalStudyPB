package br.edu.uepb.clinicalstudypb.estudos.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.edu.uepb.clinicalstudypb.compartilhado.erro.ConflitoException;
import br.edu.uepb.clinicalstudypb.compartilhado.erro.RegraNegocioException;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.ConfiguracaoSeguranca;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.RespostaErroSeguranca;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoVisita;
import br.edu.uepb.clinicalstudypb.estudos.service.VisitaParticipanteService;
import br.edu.uepb.clinicalstudypb.usuarios.PerfilUsuario;
import br.edu.uepb.clinicalstudypb.usuarios.Usuario;
import br.edu.uepb.clinicalstudypb.usuarios.repository.UsuarioRepository;
import br.edu.uepb.clinicalstudypb.usuarios.service.AutenticacaoService;
import java.time.Instant;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.server.ResponseStatusException;

// <-------------------CONTRATO HTTP DAS VISITAS DO PARTICIPANTE------------------->
/**
 * Testa permissões, CSRF, validação e respostas das ações do participante.
 *
 * @author Georis
 * @version 2.0
 * @since 28/11/2026
 */
@WebMvcTest(VisitaParticipanteController.class)
@Import({
        ConfiguracaoSeguranca.class,
        RespostaErroSeguranca.class,
        AutenticacaoService.class
})
class VisitaParticipanteControllerTest {

    private static final String CONFIRMACAO = "/participante/visitas/40/confirmacao";
    private static final String REAGENDAMENTO = "/participante/visitas/40/reagendamentos";

    @Autowired private MockMvc mvc;
    @MockitoBean private UsuarioRepository usuarios;
    @MockitoBean private VisitaParticipanteService visitas;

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
     * Retorna a confirmação de presença registrada para a visita do participante.
     *
     * @since 2.0
     */
    @Test
    void participanteConfirmaPresenca() throws Exception {
        Instant confirmada = Instant.parse("2026-11-28T13:30:00Z");
        when(visitas.confirmarPresenca(eq(40L), any(UsuarioAutenticado.class)))
                .thenReturn(new ConfirmacaoPresencaResposta(
                        40L, 10L, "Estudo", "Visita inicial",
                        Instant.parse("2026-11-29T13:30:00Z"),
                        SituacaoVisita.AGENDADA, confirmada));

        mvc.perform(post(CONFIRMACAO)
                        .with(user(new UsuarioAutenticado(participante)))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("AGENDADA"))
                .andExpect(jsonPath("$.presencaConfirmadaEm").value(
                        "2026-11-28T13:30:00Z"));

        verify(visitas).confirmarPresenca(eq(40L), any(UsuarioAutenticado.class));
    }

    /**
     * Converte para UTC a data de reagendamento informada com fuso UTC-03:00.
     *
     * @since 2.0
     */
    @Test
    void participantePedeReagendamentoComOffsetMenosTres() throws Exception {
        Instant solicitada = Instant.parse("2026-11-28T13:30:00Z");
        when(visitas.pedirReagendamento(eq(40L), any(PedidoReagendamentoEntrada.class),
                any(UsuarioAutenticado.class)))
                .thenReturn(new SolicitacaoReagendamentoParticipanteResposta(
                        60L, SituacaoSolicitacao.PENDENTE,
                        Instant.parse("2026-11-29T17:00:00Z"),
                        Instant.parse("2026-12-03T17:00:00Z"),
                        "Consulta médica no mesmo horário",
                        solicitada, null, null, null));

        mvc.perform(post(REAGENDAMENTO)
                        .with(user(new UsuarioAutenticado(participante)))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dataHoraDesejada\":\"2026-12-03T14:00:00-03:00\","
                                + "\"motivo\":\"Consulta médica no mesmo horário\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.situacao").value("PENDENTE"))
                .andExpect(jsonPath("$.dataHoraDesejada").value("2026-12-03T17:00:00Z"))
                .andExpect(jsonPath("$.respondidaPor").doesNotExist())
                .andExpect(jsonPath("$.respondidaPorId").doesNotExist());
    }

    /**
     * Participante pede reagendamento com motivo opcional ou no limite.
     *
     * @param corpo corpo JSON enviado na requisição
     * @param motivoEsperado motivo esperado após a normalização da entrada
     * @since 2.0
     */
    @ParameterizedTest
    @MethodSource("motivosOpcionaisEValidos")
    void participantePedeReagendamentoComMotivoOpcionalOuNoLimite(
            String corpo, String motivoEsperado) throws Exception {
        Instant desejada = Instant.parse("2026-12-03T17:00:00Z");
        PedidoReagendamentoEntrada entrada =
                new PedidoReagendamentoEntrada(desejada, motivoEsperado);

        when(visitas.pedirReagendamento(eq(40L), eq(entrada),
                any(UsuarioAutenticado.class)))
                .thenReturn(new SolicitacaoReagendamentoParticipanteResposta(
                        60L, SituacaoSolicitacao.PENDENTE,
                        Instant.parse("2026-11-29T17:00:00Z"), desejada,
                        motivoEsperado, Instant.parse("2026-11-28T13:30:00Z"),
                        null, null, null));

        mvc.perform(post(REAGENDAMENTO)
                        .with(user(new UsuarioAutenticado(participante))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(60))
                .andExpect(jsonPath("$.situacao").value("PENDENTE"))
                .andExpect(jsonPath("$.dataHoraDesejada").value("2026-12-03T17:00:00Z"));

        verify(visitas).pedirReagendamento(eq(40L), eq(entrada),
                any(UsuarioAutenticado.class));
    }

    /**
     * Fornece motivos ausentes, válidos e no limite de caracteres aceito pela requisição.
     *
     * @return casos parametrizados de motivos opcionais válidos
     * @since 2.0
     */
    private static Stream<Arguments> motivosOpcionaisEValidos() {
        String data = "{\"dataHoraDesejada\":\"2026-12-03T14:00:00-03:00\"";
        String motivoLimite = "x".repeat(500);
        return Stream.of(
                Arguments.of(data + "}", null),
                Arguments.of(data + ",\"motivo\":\"  " + motivoLimite + "  \"}",
                        motivoLimite));
    }

    /**
     * Sem sessão recebe HTTP 401.
     *
     * @since 2.0
     */
    @Test
    void semSessaoRecebe401() throws Exception {
        mvc.perform(post(CONFIRMACAO).with(csrf()))
                .andExpect(status().isUnauthorized());
        mvc.perform(post(REAGENDAMENTO).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dataHoraDesejada\":\"2026-12-03T14:00:00-03:00\"}"))
                .andExpect(status().isUnauthorized());
        verify(visitas, never()).confirmarPresenca(any(), any());
        verify(visitas, never()).pedirReagendamento(any(), any(), any());
    }

    /**
     * Outros perfis recebem HTTP 403.
     *
     * @param perfil perfil atribuído à conta usada no cenário
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = PerfilUsuario.class,
            names = {"ADMINISTRADOR", "PESQUISADOR", "COORDENADOR"})
    void outrosPerfisRecebem403(PerfilUsuario perfil) throws Exception {
        Usuario outro = conta(50L, perfil);
        when(usuarios.findById(50L)).thenReturn(Optional.of(outro));

        mvc.perform(post(CONFIRMACAO)
                        .with(user(new UsuarioAutenticado(outro))).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(post(REAGENDAMENTO)
                        .with(user(new UsuarioAutenticado(outro))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dataHoraDesejada\":\"2026-12-03T14:00:00-03:00\"}"))
                .andExpect(status().isForbidden());

        verify(visitas, never()).confirmarPresenca(any(), any());
        verify(visitas, never()).pedirReagendamento(any(), any(), any());
    }

    /**
     * Csrf ausente recebe HTTP 403.
     *
     * @param rota caminho HTTP da rota a chamar
     * @param reagendamento indica se a requisição é de reagendamento, em vez de confirmação de presença
     * @since 2.0
     */
    @ParameterizedTest
    @MethodSource("rotasPost")
    void csrfAusenteRecebe403(String rota, boolean reagendamento) throws Exception {
        MockHttpServletRequestBuilder requisicao = requisicao(rota, reagendamento)
                .with(user(new UsuarioAutenticado(participante)));

        mvc.perform(requisicao)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("CSRF_INVALIDO"));

        verificarOperacaoNaoExecutada(reagendamento);
    }

    /**
     * Csrf inválido recebe HTTP 403.
     *
     * @param rota caminho HTTP da rota a chamar
     * @param reagendamento indica se a requisição é de reagendamento, em vez de confirmação de presença
     * @since 2.0
     */
    @ParameterizedTest
    @MethodSource("rotasPost")
    void csrfInvalidoRecebe403(String rota, boolean reagendamento) throws Exception {
        MockHttpServletRequestBuilder requisicao = requisicao(rota, reagendamento)
                .with(user(new UsuarioAutenticado(participante)))
                .with(csrf().useInvalidToken());

        mvc.perform(requisicao)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("CSRF_INVALIDO"));

        verificarOperacaoNaoExecutada(reagendamento);
    }

    /**
     * Rejeita uma requisição sem data desejada com HTTP 400.
     *
     * @since 2.0
     */
    @Test
    void dataAusenteRecebe400() throws Exception {
        mvc.perform(post(REAGENDAMENTO)
                        .with(user(new UsuarioAutenticado(participante))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"Consulta\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACAO_INVALIDA"))
                .andExpect(jsonPath("$.errosCampos.dataHoraDesejada").exists());
    }

    /**
     * Motivo acima de HTTP 500 recebe HTTP 400.
     *
     * @since 2.0
     */
    @Test
    void motivoAcimaDe500Recebe400() throws Exception {
        mvc.perform(post(REAGENDAMENTO)
                        .with(user(new UsuarioAutenticado(participante))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dataHoraDesejada\":\"2026-12-03T14:00:00-03:00\","
                                + "\"motivo\":\"" + "x".repeat(501) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errosCampos.motivo").exists());
    }

    /**
     * Rejeita um corpo JSON malformado com HTTP 400.
     *
     * @since 2.0
     */
    @Test
    void jsonMalformadoRecebe400() throws Exception {
        mvc.perform(post(REAGENDAMENTO)
                        .with(user(new UsuarioAutenticado(participante))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("REQUISICAO_INVALIDA"));
    }

    /**
     * Visita não numérica recebe HTTP 400.
     *
     * @since 2.0
     */
    @Test
    void visitaNaoNumericaRecebe400() throws Exception {
        mvc.perform(post("/participante/visitas/abc/confirmacao")
                        .with(user(new UsuarioAutenticado(participante))).with(csrf()))
                .andExpect(status().isBadRequest());
    }

    /**
     * Preserva nas respostas HTTP os códigos de negócio lançados pelo serviço.
     *
     * @since 2.0
     */
    @Test
    void errosDoServicoMantemCodigos() throws Exception {
        when(visitas.confirmarPresenca(eq(40L), any(UsuarioAutenticado.class)))
                .thenThrow(new ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND,
                        "Visita agendada não encontrada."));
        mvc.perform(post(CONFIRMACAO)
                        .with(user(new UsuarioAutenticado(participante))).with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("RECURSO_NAO_ENCONTRADO"));

        when(visitas.pedirReagendamento(eq(40L),
                any(PedidoReagendamentoEntrada.class), any(UsuarioAutenticado.class)))
                .thenThrow(new ConflitoException(
                        "SOLICITACAO_JA_PENDENTE",
                        "Já existe um pedido de reagendamento pendente para esta visita."));
        mvc.perform(post(REAGENDAMENTO)
                        .with(user(new UsuarioAutenticado(participante))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dataHoraDesejada\":\"2026-12-03T14:00:00-03:00\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("SOLICITACAO_JA_PENDENTE"));

        when(visitas.confirmarPresenca(eq(40L), any(UsuarioAutenticado.class)))
                .thenThrow(new RegraNegocioException(
                        "TRANSICAO_VISITA_INVALIDA",
                        "A visita precisa estar agendada e ser futura."));
        mvc.perform(post(CONFIRMACAO)
                        .with(user(new UsuarioAutenticado(participante))).with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("TRANSICAO_VISITA_INVALIDA"));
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
                "Usuario " + id, "usuario" + id + "@teste.com",
                "senha-ficticia", perfil);
        ReflectionTestUtils.setField(usuario, "id", id);
        return usuario;
    }

    /**
     * Fornece as rotas POST do teste e informa se cada uma exige CSRF.
     *
     * @return casos parametrizados das rotas que aceitam requisições POST
     * @since 2.0
     */
    private static Stream<Arguments> rotasPost() {
        return Stream.of(
                Arguments.of(CONFIRMACAO, false),
                Arguments.of(REAGENDAMENTO, true));
    }

    /**
     * Monta uma requisição HTTP com a rota e o corpo de entrada selecionados.
     *
     * @param rota caminho HTTP da rota a chamar
     * @param reagendamento indica se a requisição é de reagendamento, em vez de confirmação de presença
     * @return requisição HTTP configurada para a rota indicada
     * @since 2.0
     */
    private MockHttpServletRequestBuilder requisicao(String rota, boolean reagendamento) {
        MockHttpServletRequestBuilder requisicao = post(rota);
        if (reagendamento) {
            requisicao.contentType(MediaType.APPLICATION_JSON)
                    .content("{\"dataHoraDesejada\":\"2026-12-03T14:00:00-03:00\","
                            + "\"motivo\":\"Consulta médica\"}");
        }
        return requisicao;
    }

    /**
     * Verifica que o serviço não executou a operação após a requisição ser recusada.
     *
     * @param reagendamento indica se a requisição é de reagendamento, em vez de confirmação de presença
     * @since 2.0
     */
    private void verificarOperacaoNaoExecutada(boolean reagendamento) {
        if (reagendamento) {
            verify(visitas, never()).pedirReagendamento(any(), any(), any());
        } else {
            verify(visitas, never()).confirmarPresenca(any(), any());
        }
    }
}
