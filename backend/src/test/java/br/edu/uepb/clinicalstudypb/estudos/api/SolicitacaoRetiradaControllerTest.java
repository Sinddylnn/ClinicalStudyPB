package br.edu.uepb.clinicalstudypb.estudos.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.edu.uepb.clinicalstudypb.compartilhado.erro.RegraNegocioException;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.ConfiguracaoSeguranca;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.RespostaErroSeguranca;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.SituacaoSolicitacao;
import br.edu.uepb.clinicalstudypb.estudos.service.RetiradaParticipanteService;
import br.edu.uepb.clinicalstudypb.estudos.service.SolicitacaoRetiradaService;
import br.edu.uepb.clinicalstudypb.usuarios.PerfilUsuario;
import br.edu.uepb.clinicalstudypb.usuarios.Usuario;
import br.edu.uepb.clinicalstudypb.usuarios.repository.UsuarioRepository;
import br.edu.uepb.clinicalstudypb.usuarios.service.AutenticacaoService;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

// <-------------------CONTRATO HTTP DOS PEDIDOS DE RETIRADA DO COORDENADOR------------------->
/**
 * Testa as rotas do coordenador para consultar e concluir pedidos de retirada.
 *
 * @author Georis
 * @version 2.0
 * @since 28/11/2026
 */
@WebMvcTest(SolicitacaoRetiradaController.class)
@Import({
        ConfiguracaoSeguranca.class,
        RespostaErroSeguranca.class,
        AutenticacaoService.class
})
class SolicitacaoRetiradaControllerTest {

    private static final String ROTA =
            "/estudos/30/solicitacoes-retirada";

    @Autowired private MockMvc mvc;
    @MockitoBean private UsuarioRepository usuarios;
    @MockitoBean private SolicitacaoRetiradaService solicitacoes;
    @MockitoBean private RetiradaParticipanteService retiradas;
    private Usuario coordenador;
    private UsuarioAutenticado autenticado;

    /**
     * Verifica o cenário de preparar e o resultado esperado.
     *
     * @since 2.0
     */
    @BeforeEach
    void preparar() {
        coordenador = conta(5L, PerfilUsuario.COORDENADOR);
        autenticado = new UsuarioAutenticado(coordenador);
        when(usuarios.findById(5L)).thenReturn(Optional.of(coordenador));
    }

    /**
     * Verifica o cenário de coordenador Lista Com Esem Filtro e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void coordenadorListaComEsemFiltro() throws Exception {
        when(solicitacoes.listar(eq(30L), any(), any(UsuarioAutenticado.class)))
                .thenReturn(List.of(resposta(SituacaoSolicitacao.PENDENTE)));

        mvc.perform(get(ROTA).with(user(autenticado)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].participanteId").value(9))
                .andExpect(jsonPath("$[0].participanteNome").value("Participante Fictício"));
        mvc.perform(get(ROTA).param("situacao", "PENDENTE").with(user(autenticado)))
                .andExpect(status().isOk());

        verify(solicitacoes).listar(eq(30L), eq(null), any(UsuarioAutenticado.class));
        verify(solicitacoes).listar(eq(30L), eq(SituacaoSolicitacao.PENDENTE),
                any(UsuarioAutenticado.class));
    }

    /**
     * Verifica o cenário de coordenador Lista Pedidos Concluidos Com Dados Da Conclusao e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void coordenadorListaPedidosConcluidosComDadosDaConclusao() throws Exception {
        when(solicitacoes.listar(eq(30L), eq(SituacaoSolicitacao.CONCLUIDA),
                any(UsuarioAutenticado.class)))
                .thenReturn(List.of(new SolicitacaoRetiradaResposta(
                        701L, 120L, 9L, "Participante Fictício", "Mudança de cidade",
                        SituacaoSolicitacao.CONCLUIDA, Instant.parse("2026-11-28T13:30:00Z"),
                        5L, Instant.parse("2026-11-28T15:00:00Z"))));

        mvc.perform(get(ROTA).param("situacao", "CONCLUIDA").with(user(autenticado)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(701))
                .andExpect(jsonPath("$[0].participacaoId").value(120))
                .andExpect(jsonPath("$[0].situacao").value("CONCLUIDA"))
                .andExpect(jsonPath("$[0].respondidaPorId").value(5))
                .andExpect(jsonPath("$[0].encerradaEm").value("2026-11-28T15:00:00Z"));

        verify(solicitacoes).listar(eq(30L), eq(SituacaoSolicitacao.CONCLUIDA),
                any(UsuarioAutenticado.class));
    }

    /**
     * Verifica o cenário de filtro Aceita Situacao De Outro Fluxo e o resultado esperado.
     *
     * @param situacao situação usada na operação
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = SituacaoSolicitacao.class,
            names = {"APROVADA", "RECUSADA", "CANCELADA"})
    void filtroAceitaSituacaoDeOutroFluxo(
            SituacaoSolicitacao situacao) throws Exception {
        when(solicitacoes.listar(eq(30L), eq(situacao), any(UsuarioAutenticado.class)))
                .thenReturn(List.of());

        mvc.perform(get(ROTA).param("situacao", situacao.name()).with(user(autenticado)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));

        verify(solicitacoes).listar(eq(30L), eq(situacao), any(UsuarioAutenticado.class));
    }

    /**
     * Verifica o cenário de coordenador Conclui Pedido e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void coordenadorConcluiPedido() throws Exception {
        when(retiradas.concluirSolicitacao(eq(30L), eq(701L), any(UsuarioAutenticado.class)))
                .thenReturn(resposta(SituacaoSolicitacao.CONCLUIDA));

        mvc.perform(post(ROTA + "/701/conclusao")
                        .with(user(autenticado)).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("CONCLUIDA"));
    }

    /**
     * Verifica o cenário de outros Perfis Recebem403 Nas Rotas e o resultado esperado.
     *
     * @param perfil valor de perfil
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = PerfilUsuario.class,
            names = {"PARTICIPANTE", "PESQUISADOR", "ADMINISTRADOR"})
    void outrosPerfisRecebem403NasRotas(PerfilUsuario perfil) throws Exception {
        Usuario outro = conta(50L, perfil);
        when(usuarios.findById(50L)).thenReturn(Optional.of(outro));

        mvc.perform(get(ROTA).with(user(new UsuarioAutenticado(outro))))
                .andExpect(status().isForbidden());
        mvc.perform(post(ROTA + "/701/conclusao")
                        .with(user(new UsuarioAutenticado(outro))).with(csrf()))
                .andExpect(status().isForbidden());

        verify(solicitacoes, never()).listar(any(), any(), any());
        verify(retiradas, never()).concluirSolicitacao(any(), any(), any());
    }

    /**
     * Verifica o cenário de csrf Ausente Recebe403 e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void csrfAusenteRecebe403() throws Exception {
        mvc.perform(post(ROTA + "/701/conclusao").with(user(autenticado)))
                .andExpect(status().isForbidden());
        verify(retiradas, never()).concluirSolicitacao(any(), any(), any());
    }

    /**
     * Verifica o cenário de pedido Nao Pendente Retorna400 E Recurso Fora Do Vinculo Retorna404 e o resultado esperado.
     *
     * @throws RegraNegocioException quando uma regra de negócio da operação não for atendida
     * @throws ResponseStatusException quando o recurso solicitado não puder ser localizado ou acessado
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void pedidoNaoPendenteRetorna400ERecursoForaDoVinculoRetorna404() throws Exception {
        when(retiradas.concluirSolicitacao(eq(30L), eq(701L), any(UsuarioAutenticado.class)))
                .thenThrow(new RegraNegocioException(
                        "SOLICITACAO_NAO_PENDENTE", "O pedido já foi concluído."));
        mvc.perform(post(ROTA + "/701/conclusao")
                        .with(user(autenticado)).with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("SOLICITACAO_NAO_PENDENTE"));

        when(retiradas.concluirSolicitacao(eq(30L), eq(701L), any(UsuarioAutenticado.class)))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Pedido de retirada não encontrado."));
        mvc.perform(post(ROTA + "/701/conclusao")
                        .with(user(autenticado)).with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("RECURSO_NAO_ENCONTRADO"));
    }

    /**
     * Verifica o cenário de sem Sessao Recebe401 Nas Duas Rotas e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void semSessaoRecebe401NasDuasRotas() throws Exception {
        mvc.perform(get(ROTA)).andExpect(status().isUnauthorized());
        mvc.perform(post(ROTA + "/701/conclusao").with(csrf()))
                .andExpect(status().isUnauthorized());

        verify(solicitacoes, never()).listar(any(), any(), any());
        verify(retiradas, never()).concluirSolicitacao(any(), any(), any());
    }

    /**
     * Verifica o cenário de filtro De Situacao Invalido Retorna400 e o resultado esperado.
     *
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void filtroDeSituacaoInvalidoRetorna400() throws Exception {
        mvc.perform(get(ROTA).param("situacao", "INEXISTENTE").with(user(autenticado)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("REQUISICAO_INVALIDA"));

        verify(solicitacoes, never()).listar(any(), any(), any());
    }

    /**
     * Verifica o cenário de coordenador Sem Vinculo Na Listagem Recebe404 e o resultado esperado.
     *
     * @throws ResponseStatusException quando o recurso solicitado não puder ser localizado ou acessado
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @Test
    void coordenadorSemVinculoNaListagemRecebe404() throws Exception {
        when(solicitacoes.listar(eq(30L), any(), any(UsuarioAutenticado.class)))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Estudo não encontrado."));

        mvc.perform(get(ROTA).with(user(autenticado)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("RECURSO_NAO_ENCONTRADO"));
    }

    /**
     * Verifica o cenário de regras De Negocio Da Conclusao Retornam400 Com Codigo e o resultado esperado.
     *
     * @param codigo valor de codigo
     * @throws RegraNegocioException quando uma regra de negócio da operação não for atendida
     * @throws Exception quando ocorrer uma falha durante a execução do cenário
     * @since 2.0
     */
    @ParameterizedTest
    @ValueSource(strings = {"ESTADO_ESTUDO_INVALIDO", "PARTICIPACAO_JA_RETIRADA"})
    void regrasDeNegocioDaConclusaoRetornam400ComCodigo(String codigo) throws Exception {
        when(retiradas.concluirSolicitacao(eq(30L), eq(701L), any(UsuarioAutenticado.class)))
                .thenThrow(new RegraNegocioException(codigo, "Conclusão não permitida."));

        mvc.perform(post(ROTA + "/701/conclusao")
                        .with(user(autenticado)).with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value(codigo));
    }

    /**
     * Verifica o cenário de resposta e o resultado esperado.
     *
     * @param situacao situação usada na operação
     * @return resultado da operação
     * @since 2.0
     */
    private SolicitacaoRetiradaResposta resposta(SituacaoSolicitacao situacao) {
        return new SolicitacaoRetiradaResposta(
                701L, 120L, 9L, "Participante Fictício", "Mudança de cidade",
                situacao, Instant.now(), situacao == SituacaoSolicitacao.PENDENTE ? null : 5L,
                situacao == SituacaoSolicitacao.PENDENTE ? null : Instant.now());
    }

    /**
     * Verifica o cenário de conta e o resultado esperado.
     *
     * @param id identificador do registro
     * @param perfil valor de perfil
     * @return resultado da operação
     * @since 2.0
     */
    private Usuario conta(Long id, PerfilUsuario perfil) {
        Usuario usuario = new Usuario(
                perfil == PerfilUsuario.COORDENADOR ? "Coordenador" : "Participante Fictício",
                "usuario" + id + "@teste.com", "senha-ficticia", perfil);
        ReflectionTestUtils.setField(usuario, "id", id);
        return usuario;
    }
}
