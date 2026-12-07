import { ErroRequisicao } from '../../api/erros';

// <-------------------REGRAS DA TROCA DE SENHA------------------->
// Mesmas regras de SenhaAlteracaoEntrada e do UsuarioService no backend, que continua validando.

export type CampoSenha = 'senhaAtual' | 'novaSenha' | 'confirmacao';

export type DadosSenha = Record<CampoSenha, string>;

export type ErrosSenha = Partial<Record<CampoSenha, string>>;

/** Mínimo de caracteres da nova senha (@Size(min = 8) no backend). */
export const SENHA_MINIMA = 8;

/** Limite do BCrypt, contado em bytes UTF-8: letras acentuadas ocupam 2 bytes. */
export const SENHA_MAXIMA_BYTES = 72;

const codificador = new TextEncoder();

export function bytesUtf8(texto: string): number {
  return codificador.encode(texto).length;
}

/**
 * Confere os três campos. As senhas não são aparadas: espaços fazem parte delas,
 * mas uma senha só de espaços conta como vazia, como no @NotBlank do backend.
 */
export function validarSenha({ senhaAtual, novaSenha, confirmacao }: DadosSenha): ErrosSenha {
  const erros: ErrosSenha = {};

  if (!senhaAtual.trim()) erros.senhaAtual = 'Informe a senha atual.';

  if (!novaSenha.trim()) erros.novaSenha = 'Informe a nova senha.';
  else if (novaSenha.length < SENHA_MINIMA) {
    erros.novaSenha = `A nova senha deve ter pelo menos ${SENHA_MINIMA} caracteres.`;
  } else if (bytesUtf8(novaSenha) > SENHA_MAXIMA_BYTES) {
    erros.novaSenha = 'A nova senha é longa demais. Use até 72 bytes: letras acentuadas contam como 2.';
  } else if (novaSenha === senhaAtual) {
    erros.novaSenha = 'A nova senha deve ser diferente da senha atual.';
  }

  if (!confirmacao) erros.confirmacao = 'Confirme a nova senha.';
  else if (confirmacao !== novaSenha) erros.confirmacao = 'A confirmação não é igual à nova senha.';

  return erros;
}

// <-------------------ERROS DO BACKEND------------------->
/** Faixa do formulário quando há erro em algum campo. */
export const MENSAGEM_CAMPOS_DESTACADOS = 'Não foi possível alterar a senha. Confira os campos destacados.';

// Só estes campos vão para a API; a confirmação fica na tela
const CAMPOS_DA_API: CampoSenha[] = ['senhaAtual', 'novaSenha'];

const CAMPO_DO_CODIGO: Partial<Record<string, CampoSenha>> = {
  SENHA_ATUAL_INCORRETA: 'senhaAtual',
  SENHA_NOVA_IGUAL_ATUAL: 'novaSenha',
};

/**
 * Converte a falha de PUT /auth/senha em erros por campo e na mensagem da faixa.
 * A mensagem de cada regra é a do backend (erro.message).
 */
export function errosDoServidor(erro: unknown): { erros: ErrosSenha; erroGeral: string } {
  if (!(erro instanceof ErroRequisicao)) {
    return { erros: {}, erroGeral: 'Não foi possível alterar a senha.' };
  }

  if (erro.codigo === 'VALIDACAO_INVALIDA') {
    const erros = Object.fromEntries(
      Object.entries(erro.errosCampos).filter(([campo]) => (CAMPOS_DA_API as string[]).includes(campo)),
    ) as ErrosSenha;
    // Sem erro em campo da tela, a mensagem do backend evita uma recusa silenciosa
    const temCampo = Object.keys(erros).length > 0;
    return { erros, erroGeral: temCampo ? MENSAGEM_CAMPOS_DESTACADOS : erro.message };
  }

  const campo = CAMPO_DO_CODIGO[erro.codigo];
  if (campo) return { erros: { [campo]: erro.message }, erroGeral: MENSAGEM_CAMPOS_DESTACADOS };

  return { erros: {}, erroGeral: erro.message };
}
