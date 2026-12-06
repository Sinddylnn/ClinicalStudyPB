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
 * @version 2.0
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

    /**
     * Inicializa o serviço com repositórios simulados para cada cenário.
     *
     * @since 2.0
     */
    @BeforeEach
    void preparar() {
        servico = new UsuarioService(usuarios, encoder, estudos, participacoes);
    }

    /**
     * Confirma que o cadastro marca a troca obrigatória para todos os perfis.
     *
     * @param perfil perfil da conta cadastrada
     * @since 2.0
     */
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

    /**
     * Confirma que a troca obrigatória atualiza a senha e encerra a pendência.
     *
     * @param perfil perfil da conta autenticada
     * @since 2.0
     */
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

    /**
     * Aceita troca voluntária com senhas dentro do limite de bytes permitido.
     *
     * @param novaSenha senha nova válida
     * @since 2.0
     */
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

    /**
     * Mantém hash e pendência quando a senha atual não confere.
     *
     * @since 2.0
     */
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

    /**
     * Mantém a conta inalterada quando a senha nova repete a senha atual.
     *
     * @since 2.0
     */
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

    /**
     * Rejeita novas senhas inválidas antes de consultar ou persistir a conta.
     *
     * @param novaSenha senha nova inválida
     * @since 2.0
     */
    @ParameterizedTest
    @MethodSource("novasSenhasInvalidas")
    void recusaNovaSenhaInvalidaAntesDaPersistencia(String novaSenha) {
        assertThatThrownBy(() -> servico.alterarSenha(ID, SENHA_ATUAL, novaSenha))
                .isInstanceOfSatisfying(RegraNegocioException.class,
                        erro -> assertThat(erro.getCodigo()).isEqualTo("VALIDACAO_INVALIDA"));
        verifyNoInteractions(usuarios, estudos, participacoes);
    }

    /**
     * Rejeita senha atual nula, vazia ou composta apenas por espaços.
     *
     * @param senhaAtual valor recebido para a senha atual
     * @since 2.0
     */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void recusaSenhaAtualVazia(String senhaAtual) {
        assertThatThrownBy(() -> servico.alterarSenha(ID, senhaAtual, NOVA_SENHA))
                .isInstanceOfSatisfying(RegraNegocioException.class,
                        erro -> assertThat(erro.getCodigo()).isEqualTo("VALIDACAO_INVALIDA"));
        verifyNoInteractions(usuarios, estudos, participacoes);
    }

    /**
     * Mantém a conta sem alterações quando a senha atual excede 72 bytes.
     *
     * @since 2.0
     */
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

    /**
     * Impede alterar o e-mail de uma conta que possui participação.
     *
     * @since 2.0
     */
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

    /**
     * Permite manter o e-mail equivalente após a normalização, sem consultar vínculos.
     *
     * @since 2.0
     */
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

    /**
     * Permite atualizar o e-mail de contas sem participação.
     *
     * @param perfil perfil da conta editada
     * @since 2.0
     */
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

    /**
     * Fornece senhas com oito caracteres e com exatamente 72 bytes UTF-8.
     *
     * @return senhas válidas no limite testado
     * @since 2.0
     */
    private static Stream<String> senhasNoLimite() {
        return Stream.of("12345678", "a".repeat(72), "é".repeat(36));
    }

    /**
     * Fornece senhas nulas, vazias, curtas ou acima do limite de bytes.
     *
     * @return valores que devem ser rejeitados
     * @since 2.0
     */
    private static Stream<String> novasSenhasInvalidas() {
        return Stream.of(null, "", "        ", "1234567", "a".repeat(73), "é".repeat(36) + "a");
    }

    /**
     * Cria uma conta simulada com senha codificada e identificador conhecido.
     *
     * @param perfil perfil atribuído à conta
     * @return conta usada no cenário
     * @since 2.0
     */
    private Usuario conta(PerfilUsuario perfil) {
        Usuario usuario = new Usuario("Pessoa fictícia", EMAIL, encoder.encode(SENHA_ATUAL), perfil);
        ReflectionTestUtils.setField(usuario, "id", ID);
        return usuario;
    }

    /**
     * Configura o repositório para devolver a conta bloqueada durante a operação.
     *
     * @param usuario conta que será retornada pelo bloqueio
     * @since 2.0
     */
    private void prepararBloqueio(Usuario usuario) {
        when(usuarios.bloquearPorIds(List.of(ID))).thenReturn(List.of(usuario));
    }
}
