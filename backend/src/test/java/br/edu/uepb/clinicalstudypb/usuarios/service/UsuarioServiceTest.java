package br.edu.uepb.clinicalstudypb.usuarios.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.edu.uepb.clinicalstudypb.compartilhado.erro.RegraNegocioException;
import br.edu.uepb.clinicalstudypb.estudos.repository.EstudoRepository;
import br.edu.uepb.clinicalstudypb.estudos.repository.ParticipacaoRepository;
import br.edu.uepb.clinicalstudypb.usuarios.PerfilUsuario;
import br.edu.uepb.clinicalstudypb.usuarios.Usuario;
import br.edu.uepb.clinicalstudypb.usuarios.api.UsuarioCadastroEntrada;
import br.edu.uepb.clinicalstudypb.usuarios.api.UsuarioEdicaoEntrada;
import br.edu.uepb.clinicalstudypb.usuarios.repository.UsuarioRepository;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Verifica a troca de senha e a preservação de e-mails de contas com participação.
 *
 * @author Luiz
 * @version 1.0
 * @since 05/12/2026
 */
@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    private static final Long ID = 2L;
    private static final String EMAIL = "pessoa@example.test";
    private static final String SENHA_ATUAL = "senha-inicial-123";
    private static final String NOVA_SENHA = "nova-senha-456";

    @Mock private UsuarioRepository usuarios;
    @Mock private EstudoRepository estudos;
    @Mock private ParticipacaoRepository participacoes;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private UsuarioService servico;

    @BeforeEach
    void preparar() {
        servico = new UsuarioService(usuarios, encoder, estudos, participacoes);
    }

    @ParameterizedTest
    @EnumSource(PerfilUsuario.class)
    void cadastroExigeTrocaDeSenha(PerfilUsuario perfil) {
        when(usuarios.save(any(Usuario.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        servico.cadastrar(new UsuarioCadastroEntrada("Pessoa fictícia", EMAIL, SENHA_ATUAL, perfil));

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(captor.capture());
        Usuario cadastrada = captor.getValue();
        assertThat(cadastrada.isDeveTrocarSenha()).isTrue();
        assertThat(cadastrada.getPerfil()).isEqualTo(perfil);
        assertThat(cadastrada.getSenhaHash()).isNotEqualTo(SENHA_ATUAL);
        assertThat(encoder.matches(SENHA_ATUAL, cadastrada.getSenhaHash())).isTrue();
    }

    @ParameterizedTest
    @EnumSource(PerfilUsuario.class)
    void trocaSenhaObrigatoriaEmTodosOsPerfis(PerfilUsuario perfil) {
        Usuario usuario = conta(perfil);
        usuario.exigirTrocaDeSenha();
        String hashAnterior = usuario.getSenhaHash();
        prepararBloqueio(usuario);

        assertThat(servico.alterarSenha(ID, SENHA_ATUAL, NOVA_SENHA)).isSameAs(usuario);

        assertThat(usuario.isDeveTrocarSenha()).isFalse();
        assertThat(usuario.getSenhaHash()).isNotEqualTo(hashAnterior).isNotEqualTo(NOVA_SENHA);
        assertThat(encoder.matches(NOVA_SENHA, usuario.getSenhaHash())).isTrue();
        assertThat(encoder.matches(SENHA_ATUAL, usuario.getSenhaHash())).isFalse();
    }

    @ParameterizedTest
    @MethodSource("senhasNoLimite")
    void aceitaTrocaVoluntariaComSenhaNoLimite(String novaSenha) {
        Usuario usuario = conta(PerfilUsuario.PARTICIPANTE);
        prepararBloqueio(usuario);
        assertThat(usuario.isDeveTrocarSenha()).isFalse();

        servico.alterarSenha(ID, SENHA_ATUAL, novaSenha);

        assertThat(usuario.isDeveTrocarSenha()).isFalse();
        assertThat(encoder.matches(novaSenha, usuario.getSenhaHash())).isTrue();
    }

    @Test
    void recusaSenhaAtualIncorretaSemAlterarConta() {
        Usuario usuario = conta(PerfilUsuario.PARTICIPANTE);
        usuario.exigirTrocaDeSenha();
        String hashAnterior = usuario.getSenhaHash();
        prepararBloqueio(usuario);

        assertThatThrownBy(() -> servico.alterarSenha(ID, "senha-incorreta", NOVA_SENHA))
                .isInstanceOfSatisfying(RegraNegocioException.class,
                        erro -> assertThat(erro.getCodigo()).isEqualTo("SENHA_ATUAL_INCORRETA"));
        assertThat(usuario.getSenhaHash()).isEqualTo(hashAnterior);
        assertThat(usuario.isDeveTrocarSenha()).isTrue();
    }

    @Test
    void recusaNovaSenhaIgualAAtualSemAlterarConta() {
        Usuario usuario = conta(PerfilUsuario.PARTICIPANTE);
        usuario.exigirTrocaDeSenha();
        String hashAnterior = usuario.getSenhaHash();
        prepararBloqueio(usuario);

        assertThatThrownBy(() -> servico.alterarSenha(ID, SENHA_ATUAL, SENHA_ATUAL))
                .isInstanceOfSatisfying(RegraNegocioException.class,
                        erro -> assertThat(erro.getCodigo()).isEqualTo("SENHA_NOVA_IGUAL_ATUAL"));
        assertThat(usuario.getSenhaHash()).isEqualTo(hashAnterior);
        assertThat(usuario.isDeveTrocarSenha()).isTrue();
    }

    @ParameterizedTest
    @MethodSource("novasSenhasInvalidas")
    void recusaNovaSenhaInvalidaAntesDaPersistencia(String novaSenha) {
        assertThatThrownBy(() -> servico.alterarSenha(ID, SENHA_ATUAL, novaSenha))
                .isInstanceOfSatisfying(RegraNegocioException.class,
                        erro -> assertThat(erro.getCodigo()).isEqualTo("VALIDACAO_INVALIDA"));
        verifyNoInteractions(usuarios, estudos, participacoes);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void recusaSenhaAtualVazia(String senhaAtual) {
        assertThatThrownBy(() -> servico.alterarSenha(ID, senhaAtual, NOVA_SENHA))
                .isInstanceOfSatisfying(RegraNegocioException.class,
                        erro -> assertThat(erro.getCodigo()).isEqualTo("VALIDACAO_INVALIDA"));
        verifyNoInteractions(usuarios, estudos, participacoes);
    }

    @Test
    void recusaSenhaAtualAcimaDoLimiteSemAlterarConta() {
        Usuario usuario = conta(PerfilUsuario.PARTICIPANTE);
        usuario.exigirTrocaDeSenha();
        String hashAnterior = usuario.getSenhaHash();
        prepararBloqueio(usuario);

        assertThatThrownBy(() -> servico.alterarSenha(ID, "a".repeat(73), NOVA_SENHA))
                .isInstanceOfSatisfying(RegraNegocioException.class,
                        erro -> assertThat(erro.getCodigo()).isEqualTo("SENHA_ATUAL_INCORRETA"));
        assertThat(usuario.getSenhaHash()).isEqualTo(hashAnterior);
        assertThat(usuario.isDeveTrocarSenha()).isTrue();
    }

    @Test
    void impedeAlterarEmailDeContaComParticipacao() {
        Usuario usuario = conta(PerfilUsuario.PARTICIPANTE);
        prepararBloqueio(usuario);
        when(participacoes.existsByParticipanteId(ID)).thenReturn(true);

        assertThatThrownBy(() -> servico.editar(ID,
                new UsuarioEdicaoEntrada("Nome alterado", "outro@example.test", usuario.getPerfil())))
                .isInstanceOfSatisfying(RegraNegocioException.class,
                        erro -> assertThat(erro.getCodigo()).isEqualTo("EMAIL_COM_VINCULOS"));
        assertThat(usuario.getEmail()).isEqualTo(EMAIL);
        assertThat(usuario.getNome()).isEqualTo("Pessoa fictícia");
        assertThat(usuario.getPerfil()).isEqualTo(PerfilUsuario.PARTICIPANTE);
    }

    @Test
    void aceitaEmailEquivalenteAposNormalizacao() {
        Usuario usuario = conta(PerfilUsuario.PARTICIPANTE);
        prepararBloqueio(usuario);
        when(usuarios.buscarPorEmail(EMAIL)).thenReturn(Optional.of(usuario));

        servico.editar(ID, new UsuarioEdicaoEntrada("Nome alterado", "  PESSOA@EXAMPLE.TEST  ",
                PerfilUsuario.PARTICIPANTE));

        assertThat(usuario.getEmail()).isEqualTo(EMAIL);
        assertThat(usuario.getNome()).isEqualTo("Nome alterado");
        // O e-mail normalizado não mudou: mesmo uma conta vinculada pode manter o endereço.
        verifyNoInteractions(participacoes);
    }

    @ParameterizedTest
    @EnumSource(value = PerfilUsuario.class, names = {"PESQUISADOR", "COORDENADOR", "PARTICIPANTE"})
    void permiteAlterarEmailDeContaSemParticipacao(PerfilUsuario perfil) {
        Usuario usuario = conta(perfil);
        prepararBloqueio(usuario);
        when(participacoes.existsByParticipanteId(ID)).thenReturn(false);

        var resposta = servico.editar(ID,
                new UsuarioEdicaoEntrada("Pessoa fictícia", "  OUTRO@EXAMPLE.TEST  ", perfil));

        assertThat(usuario.getEmail()).isEqualTo("outro@example.test");
        assertThat(resposta.email()).isEqualTo(usuario.getEmail());
        assertThat(usuario.getPerfil()).isEqualTo(perfil);
        verify(participacoes).existsByParticipanteId(ID);
    }

    private static Stream<String> senhasNoLimite() {
        return Stream.of("12345678", "a".repeat(72), "é".repeat(36));
    }

    private static Stream<String> novasSenhasInvalidas() {
        return Stream.of(null, "", "        ", "1234567", "a".repeat(73), "é".repeat(36) + "a");
    }

    private Usuario conta(PerfilUsuario perfil) {
        Usuario usuario = new Usuario("Pessoa fictícia", EMAIL, encoder.encode(SENHA_ATUAL), perfil);
        ReflectionTestUtils.setField(usuario, "id", ID);
        return usuario;
    }

    private void prepararBloqueio(Usuario usuario) {
        when(usuarios.bloquearPorIds(List.of(ID))).thenReturn(List.of(usuario));
    }
}
