import { useState, type FormEvent } from 'react';
import { Link, useLocation, useNavigate } from 'react-router';
import { alterarSenha, type UsuarioSessao } from '../../api/autenticacao';
import { useAutenticacao, useUsuarioLogado } from '../../autenticacao/contextoAutenticacao';
import BarraNavegacao from '../../components/BarraNavegacao';
import Icone from '../../components/icones';
import type { AvisoInicio } from '../Inicio';
import {
  errosDoServidor,
  MENSAGEM_CAMPOS_DESTACADOS,
  SENHA_MINIMA,
  validarSenha,
  type CampoSenha,
  type DadosSenha,
  type ErrosSenha,
} from './validacao';
import '../../estilos/comum.css';
import './conta.css';

type Props = {
  /** Chamada de troca; os testes passam uma simulação. */
  alterar?: (senhaAtual: string, novaSenha: string) => Promise<UsuarioSessao>;
  /** Quem está na sessão; quando omitido, vem do contexto de autenticação. */
  usuario?: UsuarioSessao;
};

type DefinicaoCampo = {
  campo: CampoSenha;
  rotulo: string;
  autoComplete: 'current-password' | 'new-password';
  ajuda?: string;
};

const CAMPOS: DefinicaoCampo[] = [
  { campo: 'senhaAtual', rotulo: 'Senha atual', autoComplete: 'current-password' },
  {
    campo: 'novaSenha',
    rotulo: 'Nova senha',
    autoComplete: 'new-password',
    ajuda: `Pelo menos ${SENHA_MINIMA} caracteres, diferente da senha atual.`,
  },
  { campo: 'confirmacao', rotulo: 'Confirmar nova senha', autoComplete: 'new-password' },
];

const AVISO_SUCESSO: AvisoInicio = { aviso: 'Senha alterada.' };

// <-------------------TROCA DA PRÓPRIA SENHA------------------->
// PUT /auth/senha, aberta aos quatro perfis. No primeiro acesso (deveTrocarSenha) é a única
// tela disponível: sem trilha nem cancelar, e a barra mostra só "Sair".
export default function AlterarSenha({ alterar = alterarSenha, usuario: usuarioProp }: Props) {
  const usuario = useUsuarioLogado(usuarioProp);
  const { atualizarUsuario } = useAutenticacao();
  const navigate = useNavigate();
  const location = useLocation();
  const obrigatoria = usuario.deveTrocarSenha;
  const [dados, setDados] = useState<DadosSenha>({ senhaAtual: '', novaSenha: '', confirmacao: '' });
  const [erros, setErros] = useState<ErrosSenha>({});
  const [erroGeral, setErroGeral] = useState<string>();
  const [enviando, setEnviando] = useState(false);

  const alterarCampo = (campo: CampoSenha, valor: string) => {
    setDados((atual) => ({ ...atual, [campo]: valor }));
    setErros((atual) => ({ ...atual, [campo]: undefined }));
  };

  // Volta para a página de onde veio; aberta direto pelo endereço, vai para o início
  const cancelar = () => {
    if (location.key !== 'default') navigate(-1);
    else navigate('/');
  };

  // <-------------------SALVAR------------------->
  const enviar = async (evento: FormEvent<HTMLFormElement>) => {
    evento.preventDefault();
    setErroGeral(undefined);

    const errosLocais = validarSenha(dados);
    setErros(errosLocais);
    if (Object.keys(errosLocais).length > 0) {
      setErroGeral(MENSAGEM_CAMPOS_DESTACADOS);
      return;
    }

    setEnviando(true);
    let sessao: UsuarioSessao;
    try {
      // Como digitadas, sem aparar; a confirmação não vai para a API
      sessao = await alterar(dados.senhaAtual, dados.novaSenha);
    } catch (erro) {
      setEnviando(false);
      const resultado = errosDoServidor(erro);
      setErros(resultado.erros);
      setErroGeral(resultado.erroGeral);
      return;
    }

    // A resposta já é a sessão sem a pendência: libera as rotas sem nova consulta.
    // replace: voltar no navegador não reabre o formulário já enviado
    atualizarUsuario(sessao);
    navigate('/', { replace: true, state: AVISO_SUCESSO });
  };

  const propsCampo = ({ campo, ajuda }: DefinicaoCampo) => ({
    id: `senha-${campo}`,
    'aria-required': true,
    'aria-invalid': Boolean(erros[campo]),
    'aria-describedby': erros[campo] ? `erro-${campo}` : ajuda ? `ajuda-${campo}` : undefined,
  });

  return (
    // No primeiro acesso a tela fica centralizada; na troca voluntária, alinhada às outras páginas
    <div className={`pagina-interna conta-pagina${obrigatoria ? ' conta-pagina--obrigatoria' : ''}`}>
      <BarraNavegacao usuario={usuario} />

      <main className="conta-conteudo">
        {!obrigatoria && (
          <nav className="trilha" aria-label="Trilha de navegação">
            <Link to="/">Início</Link>
            <Icone nome="setaDireita" tamanho={14} />
            <span aria-current="page">Alterar senha</span>
          </nav>
        )}

        <header className="conta-cabecalho">
          <h1>Alterar senha</h1>
          <p className="conta-subtitulo">
            {obrigatoria
              ? 'Defina uma senha pessoal para continuar.'
              : 'Informe a senha atual e escolha uma nova senha.'}
          </p>
        </header>

        {obrigatoria && (
          <p className="aviso aviso-informacao conta-aviso">
            <Icone nome="info" />
            Sua senha inicial foi criada pelo administrador. Para usar o sistema, troque-a por uma senha que só
            você conheça.
          </p>
        )}

        <form className="conta-cartao conta-formulario" onSubmit={enviar} noValidate>
          {erroGeral && (
            <p className="aviso aviso-erro" role="alert">
              <Icone nome="alerta" />
              {erroGeral}
            </p>
          )}

          {CAMPOS.map((definicao) => {
            const { campo, rotulo, autoComplete, ajuda } = definicao;
            return (
              <div className="campo" key={campo}>
                {/* O asterisco vem do CSS; "obrigatório" já é anunciado pelo aria-required do campo */}
                <label className="obrigatorio" htmlFor={`senha-${campo}`}>
                  {rotulo}
                </label>
                <div className="entrada-com-icone">
                  <Icone nome="cadeado" />
                  <input
                    {...propsCampo(definicao)}
                    type="password"
                    autoComplete={autoComplete}
                    value={dados[campo]}
                    onChange={(e) => alterarCampo(campo, e.target.value)}
                  />
                </div>
                {/* O erro ocupa o lugar da ajuda, como nos outros formulários */}
                {erros[campo] ? (
                  <span className="campo-rodape">
                    <span id={`erro-${campo}`} className="campo-erro">
                      {erros[campo]}
                    </span>
                  </span>
                ) : (
                  ajuda && (
                    <span className="campo-rodape">
                      <span id={`ajuda-${campo}`} className="campo-ajuda">
                        {ajuda}
                      </span>
                    </span>
                  )
                )}
              </div>
            );
          })}

          <div className="conta-acoes">
            {!obrigatoria && (
              <button type="button" className="botao botao-secundario" onClick={cancelar}>
                Cancelar
              </button>
            )}
            <button type="submit" className="botao botao-primario" disabled={enviando}>
              <Icone nome="sucesso" />
              {enviando ? 'Salvando…' : 'Salvar nova senha'}
            </button>
          </div>
        </form>
      </main>
    </div>
  );
}
