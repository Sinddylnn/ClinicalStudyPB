package br.edu.uepb.clinicalstudypb.estudos.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.ConfiguracaoSeguranca;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.RespostaErroSeguranca;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.service.RelatorioEstudoService;
import br.edu.uepb.clinicalstudypb.usuarios.PerfilUsuario;
import br.edu.uepb.clinicalstudypb.usuarios.Usuario;
import br.edu.uepb.clinicalstudypb.usuarios.repository.UsuarioRepository;
import br.edu.uepb.clinicalstudypb.usuarios.service.AutenticacaoService;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

/**
 * Verifica o contrato HTTP e as permissões do relatório de estudo.
 *
 * @author Luiz
 * @version 2.0
 * @since 30/11/2026
 */
@WebMvcTest(controllers = RelatorioEstudoController.class,
        properties = "app.seguranca.origens-permitidas=http://localhost:5173")
@Import({ConfiguracaoSeguranca.class, RespostaErroSeguranca.class, AutenticacaoService.class})
class RelatorioEstudoControllerTest {

    private static final String URL = "/estudos/10/relatorio";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private UsuarioRepository usuarios;

    @MockitoBean
    private RelatorioEstudoService relatorios;

    /**
     * Confere a entrega binária do relatório aos perfis autorizados.
     *
     * @param perfil perfil autorizado
     * @throws Exception se a chamada HTTP simulada falhar
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = PerfilUsuario.class, names = {"PESQUISADOR", "COORDENADOR"})
    void perfisPermitidosRecebemPdf(PerfilUsuario perfil) throws Exception {
        Usuario usuario = conta(1L, perfil);
        byte[] pdf = "%PDF-1.4\n".getBytes(StandardCharsets.US_ASCII);
        when(relatorios.gerar(eq(10L), any(UsuarioAutenticado.class))).thenReturn(pdf);

        mvc.perform(get(URL).accept(MediaType.APPLICATION_PDF, MediaType.APPLICATION_JSON)
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .with(user(new UsuarioAutenticado(usuario))))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS, "Content-Disposition"))
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"relatorio-estudo-10.pdf\""))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(header().string(HttpHeaders.CONTENT_LENGTH, String.valueOf(pdf.length)))
                .andExpect(content().bytes(pdf));

        verify(relatorios).gerar(eq(10L), any(UsuarioAutenticado.class));
    }

    /**
     * Confere o bloqueio dos perfis não autorizados.
     *
     * @param perfil perfil sem permissão
     * @throws Exception se a chamada HTTP simulada falhar
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = PerfilUsuario.class, names = {"ADMINISTRADOR", "PARTICIPANTE"})
    void perfisSemPermissaoRecebem403(PerfilUsuario perfil) throws Exception {
        Usuario usuario = conta(2L, perfil);
        mvc.perform(get(URL).accept(MediaType.APPLICATION_PDF, MediaType.APPLICATION_JSON)
                        .with(user(new UsuarioAutenticado(usuario))))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.codigo").value("ACESSO_NEGADO"));
        verifyNoInteractions(relatorios);
    }

    /**
     * Confere a exigência de autenticação.
     *
     * @throws Exception se a chamada HTTP simulada falhar
     * @since 2.0
     */
    @Test
    void semLoginRecebe401() throws Exception {
        mvc.perform(get(URL).accept(MediaType.APPLICATION_PDF, MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.codigo").value("AUTENTICACAO_NECESSARIA"));
        verifyNoInteractions(relatorios);
    }

    /**
     * Recusa uma sessão cuja conta foi desativada após a autenticação.
     *
     * @param perfil perfil anteriormente autorizado
     * @throws Exception se a chamada HTTP simulada falhar
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = PerfilUsuario.class, names = {"PESQUISADOR", "COORDENADOR"})
    void contaDesativadaRecebe401(PerfilUsuario perfil) throws Exception {
        Usuario usuario = conta(1L, perfil);
        UsuarioAutenticado autenticado = new UsuarioAutenticado(usuario);
        usuario.desativar();
        when(usuarios.findById(1L)).thenReturn(Optional.of(usuario));

        mvc.perform(get(URL).accept(MediaType.APPLICATION_PDF, MediaType.APPLICATION_JSON)
                        .with(user(autenticado)))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(header().doesNotExist(HttpHeaders.CONTENT_DISPOSITION))
                .andExpect(jsonPath("$.codigo").value("AUTENTICACAO_NECESSARIA"));
        verifyNoInteractions(relatorios);
    }

    /**
     * Recusa uma sessão cuja conta não está mais disponível.
     *
     * @param perfil perfil anteriormente autorizado
     * @throws Exception se a chamada HTTP simulada falhar
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = PerfilUsuario.class, names = {"PESQUISADOR", "COORDENADOR"})
    void contaIndisponivelRecebe401(PerfilUsuario perfil) throws Exception {
        Usuario usuario = conta(1L, perfil);
        when(usuarios.findById(1L)).thenReturn(Optional.empty());

        mvc.perform(get(URL).accept(MediaType.APPLICATION_PDF, MediaType.APPLICATION_JSON)
                        .with(user(new UsuarioAutenticado(usuario))))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(header().doesNotExist(HttpHeaders.CONTENT_DISPOSITION))
                .andExpect(jsonPath("$.codigo").value("AUTENTICACAO_NECESSARIA"));
        verifyNoInteractions(relatorios);
    }

    /**
     * Confere que o nome do arquivo corresponde ao estudo solicitado.
     *
     * @throws Exception se a chamada HTTP simulada falhar
     * @since 2.0
     */
    @Test
    void identificadorDoEstudoDefineNomeDoArquivo() throws Exception {
        Usuario usuario = conta(1L, PerfilUsuario.COORDENADOR);
        byte[] pdf = "%PDF-1.4\n".getBytes(StandardCharsets.US_ASCII);
        when(relatorios.gerar(eq(42L), any(UsuarioAutenticado.class))).thenReturn(pdf);

        mvc.perform(get("/estudos/42/relatorio").accept(MediaType.APPLICATION_PDF, MediaType.APPLICATION_JSON)
                        .with(user(new UsuarioAutenticado(usuario))))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"relatorio-estudo-42.pdf\""))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(header().string(HttpHeaders.CONTENT_LENGTH, String.valueOf(pdf.length)))
                .andExpect(content().bytes(pdf));
        verify(relatorios).gerar(eq(42L), any(UsuarioAutenticado.class));
    }

    /**
     * Preserva a resposta de estudo inexistente ou fora do vínculo autorizado.
     *
     * @param perfil perfil utilizado na consulta
     * @throws Exception se a chamada HTTP simulada falhar
     * @since 2.0
     */
    @ParameterizedTest
    @EnumSource(value = PerfilUsuario.class, names = {"PESQUISADOR", "COORDENADOR"})
    void estudoNaoEncontradoRecebe404(PerfilUsuario perfil) throws Exception {
        Usuario usuario = conta(3L, perfil);
        when(relatorios.gerar(eq(10L), any(UsuarioAutenticado.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Estudo não encontrado."));

        mvc.perform(get(URL).accept(MediaType.APPLICATION_PDF, MediaType.APPLICATION_JSON)
                        .with(user(new UsuarioAutenticado(usuario))))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(header().doesNotExist(HttpHeaders.CONTENT_DISPOSITION))
                .andExpect(jsonPath("$.codigo").value("RECURSO_NAO_ENCONTRADO"));
    }

    /**
     * Rejeita identificadores com formato inválido antes de gerar o PDF.
     *
     * @throws Exception se a chamada HTTP simulada falhar
     * @since 2.0
     */
    @Test
    void identificadorInvalidoRecebe400() throws Exception {
        Usuario usuario = conta(1L, PerfilUsuario.PESQUISADOR);
        mvc.perform(get("/estudos/abc/relatorio").accept(MediaType.APPLICATION_PDF, MediaType.APPLICATION_JSON)
                        .with(user(new UsuarioAutenticado(usuario))))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.codigo").value("REQUISICAO_INVALIDA"));
        verifyNoInteractions(relatorios);
    }

    /**
     * Confere que falhas de geração não expõem detalhes internos.
     *
     * @throws Exception se a chamada HTTP simulada falhar
     * @since 2.0
     */
    @Test
    void falhaNaGeracaoRecebe500() throws Exception {
        Usuario usuario = conta(1L, PerfilUsuario.PESQUISADOR);
        when(relatorios.gerar(eq(10L), any(UsuarioAutenticado.class)))
                .thenThrow(new UncheckedIOException(new IOException("Falha interna fictícia")));
        mvc.perform(get(URL).accept(MediaType.APPLICATION_PDF, MediaType.APPLICATION_JSON)
                        .with(user(new UsuarioAutenticado(usuario))))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(header().doesNotExist(HttpHeaders.CONTENT_DISPOSITION))
                .andExpect(jsonPath("$.codigo").value("ERRO_INTERNO"))
                .andExpect(jsonPath("$.mensagem").value("Ocorreu um erro interno. Tente novamente."));
    }

    /**
     * Cria um usuário e simula a consulta da conta pela segurança.
     *
     * @param id identificador do usuário
     * @param perfil perfil do usuário
     * @return usuário utilizado no teste
     * @since 2.0
     */
    private Usuario conta(Long id, PerfilUsuario perfil) {
        Usuario usuario = new Usuario("Usuario " + id, "usuario" + id + "@teste.com",
                "senha-ficticia", perfil);
        ReflectionTestUtils.setField(usuario, "id", id);
        when(usuarios.findById(id)).thenReturn(Optional.of(usuario));
        return usuario;
    }
}
