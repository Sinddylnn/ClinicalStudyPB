import { useCallback, useEffect, useRef, useState } from 'react';
import { Link, useParams } from 'react-router';
import type { UsuarioSessao } from '../../api/autenticacao';
import { ErroRequisicao } from '../../api/erros';
import { servicoEstudos, type Estudo, type ServicoEstudos } from '../../api/estudos';
import {
  servicoPedidos,
  type ServicoPedidos,
  type SolicitacaoReagendamento,
  type SolicitacaoRetirada,
} from '../../api/pedidos';
import { useUsuarioLogado } from '../../autenticacao/contextoAutenticacao';
import BarraNavegacao from '../../components/BarraNavegacao';
import Icone from '../../components/icones';
import { NOMES_ESTADO } from '../estudos/formatacao';
import { formatarDataHora } from '../recrutamento/formatacao';
import { estadoPermiteAgendamento } from './agendamento';
import DialogoAprovacaoReagendamento from './DialogoAprovacaoReagendamento';
import DialogoRecusaReagendamento from './DialogoRecusaReagendamento';
import DialogoRetirada from './DialogoRetirada';
import { textoPendentes } from './pedidos';
import '../../estilos/comum.css';
import '../estudos/estudos.css';
import './acompanhamento.css';

type Props = {
  servicoEstudos?: ServicoEstudos;
  servicoPedidos?: ServicoPedidos;
  /** Quem está na sessão; quando omitido, vem do contexto de autenticação. */
  usuario?: UsuarioSessao;
};

type Pedidos = { reagendamentos: SolicitacaoReagendamento[]; retiradas: SolicitacaoRetirada[] };

type EstadoTela =
  | { tipo: 'carregando' }
  | { tipo: 'erro'; mensagem: string }
  | { tipo: 'nao-encontrado' }
  | ({ tipo: 'pronto'; estudo: Estudo } & Pedidos);

type Acao =
  | { tipo: 'aprovar'; pedido: SolicitacaoReagendamento }
  | { tipo: 'recusar'; pedido: SolicitacaoReagendamento }
  | { tipo: 'concluir'; pedido: SolicitacaoRetirada };

const DURACAO_NOTIFICACAO_MS = 6000;

/**
 * Erros que indicam que a lista mudou desde que foi carregada (outra resposta, retirada do participante,
 * visita alterada): a mensagem aparece no diálogo e, ao fechá-lo, a lista é recarregada.
 */
const CODIGOS_DESATUALIZADA = [
  'SOLICITACAO_NAO_PENDENTE',
  'TRANSICAO_VISITA_INVALIDA',
  'PARTICIPACAO_INVALIDA',
  'PARTICIPACAO_JA_RETIRADA',
  'RECURSO_NAO_ENCONTRADO',
];

const semMotivo = <span className="pedidos-sem-motivo">Sem motivo informado</span>;

// <-------------------PEDIDOS DO ESTUDO------------------->
// RF19 e RF20: o coordenador vinculado responde aos pedidos de reagendamento (aprovar ou recusar) e
// conclui os pedidos de retirada voluntária feitos pelo aplicativo. Só mostra os pendentes
export default function PedidosEstudo({
  servicoEstudos: estudosProp = servicoEstudos,
  servicoPedidos: pedidosProp = servicoPedidos,
  usuario: usuarioProp,
}: Props) {
  const usuario = useUsuarioLogado(usuarioProp);
  const { id } = useParams();
  const estudoId = Number(id);
  const [tela, setTela] = useState<EstadoTela>({ tipo: 'carregando' });
  const [tentativa, setTentativa] = useState(0);
  const [acao, setAcao] = useState<Acao>();
  const [notificacao, setNotificacao] = useState<string>();
  const desatualizada = useRef(false);

  const buscarPedidos = useCallback(
    async (): Promise<Pedidos> => {
      const [reagendamentos, retiradas] = await Promise.all([
        pedidosProp.listarReagendamentosPendentes(estudoId),
        pedidosProp.listarRetiradasPendentes(estudoId),
      ]);
      return { reagendamentos, retiradas };
    },
    [pedidosProp, estudoId],
  );

  useEffect(() => {
    let ativo = true;
    (async () => {
      // Fora da lista da sessão é "não encontrado", sem nem pedir os pedidos
      const estudo = (await estudosProp.listar()).find((e) => e.id === estudoId);
      if (!estudo) return { tipo: 'nao-encontrado' } as const;
      return { tipo: 'pronto', estudo, ...(await buscarPedidos()) } as const;
    })()
      .then((novo) => {
        if (ativo) setTela(novo);
      })
      .catch((erro: unknown) => {
        if (!ativo) return;
        if (erro instanceof ErroRequisicao && erro.status === 404) {
          setTela({ tipo: 'nao-encontrado' });
          return;
        }
        const mensagem = erro instanceof ErroRequisicao ? erro.message : 'Não foi possível carregar os pedidos.';
        setTela({ tipo: 'erro', mensagem });
      });
    return () => {
      ativo = false;
    };
  }, [estudosProp, buscarPedidos, estudoId, tentativa]);

  useEffect(() => {
    if (!notificacao) return;
    const temporizador = setTimeout(() => setNotificacao(undefined), DURACAO_NOTIFICACAO_MS);
    return () => clearTimeout(temporizador);
  }, [notificacao]);

  // Atualiza as listas sem voltar ao "Carregando"; se falhar, a lista anterior continua na tela
  const recarregar = async () => {
    const pedidos = await buscarPedidos().catch(() => undefined);
    if (pedidos) setTela((atual) => (atual.tipo === 'pronto' ? { ...atual, ...pedidos } : atual));
  };

  /** Executa a ação; em caso de erro, marca a lista para recarregar ao fechar e devolve o erro ao diálogo. */
  const executar = async (enviar: () => Promise<unknown>, mensagem: () => string) => {
    try {
      await enviar();
    } catch (erro) {
      if (erro instanceof ErroRequisicao && CODIGOS_DESATUALIZADA.includes(erro.codigo)) desatualizada.current = true;
      throw erro;
    }
    desatualizada.current = false;
    setAcao(undefined);
    setNotificacao(mensagem());
    await recarregar();
  };

  const fecharDialogo = () => {
    setAcao(undefined);
    if (desatualizada.current) {
      desatualizada.current = false;
      void recarregar();
    }
  };

  const aprovar = (pedido: SolicitacaoReagendamento, dataHoraAprovada: string) => {
    let aprovada = dataHoraAprovada;
    return executar(
      async () => {
        const resposta = await pedidosProp.aprovarReagendamento(estudoId, pedido.id, { dataHoraAprovada });
        aprovada = resposta.dataHoraAprovada ?? dataHoraAprovada;
      },
      () => `Reagendamento de ${pedido.participanteNome} aprovado: ${pedido.visitaNome} em ${formatarDataHora(aprovada)}.`,
    );
  };

  const recusar = (pedido: SolicitacaoReagendamento, justificativaRecusa: string) =>
    executar(
      () => pedidosProp.recusarReagendamento(estudoId, pedido.id, { justificativaRecusa }),
      () => `Pedido de reagendamento de ${pedido.participanteNome} recusado.`,
    );

  const concluir = (pedido: SolicitacaoRetirada) =>
    executar(
      () => pedidosProp.concluirRetirada(estudoId, pedido.id),
      () => `Retirada de ${pedido.participanteNome} concluída.`,
    );

  const estudo = tela.tipo === 'pronto' ? tela.estudo : undefined;
  const responde = estudo !== undefined && estadoPermiteAgendamento(estudo);
  const caminhoParticipantes = `/estudos/${estudoId}/participacoes`;

  return (
    <div className="pagina-interna estudos-pagina">
      <BarraNavegacao usuario={usuario} />

      {notificacao && (
        <p className="notificacao" role="status">
          <Icone nome="sucesso" />
          {notificacao}
        </p>
      )}

      {acao?.tipo === 'aprovar' && estudo && (
        <DialogoAprovacaoReagendamento
          pedido={acao.pedido}
          estudo={estudo}
          aoAprovar={(dataHora) => aprovar(acao.pedido, dataHora)}
          aoCancelar={fecharDialogo}
        />
      )}
      {acao?.tipo === 'recusar' && (
        <DialogoRecusaReagendamento
          pedido={acao.pedido}
          aoRecusar={(justificativa) => recusar(acao.pedido, justificativa)}
          aoCancelar={fecharDialogo}
        />
      )}
      {acao?.tipo === 'concluir' && (
        <DialogoRetirada
          participanteNome={acao.pedido.participanteNome}
          motivoPedido={acao.pedido.motivo}
          aoRetirar={() => concluir(acao.pedido)}
          aoCancelar={fecharDialogo}
        />
      )}

      <main className="estudos-conteudo">
        <nav className="estudos-trilha" aria-label="Trilha de navegação">
          <Link to="/">Início</Link>
          <Icone nome="setaDireita" tamanho={14} />
          <Link to="/estudos">Estudos</Link>
          <Icone nome="setaDireita" tamanho={14} />
          <Link to={`/estudos/${estudoId}/recrutamento`}>{estudo?.titulo ?? 'Estudo'}</Link>
          <Icone nome="setaDireita" tamanho={14} />
          <Link to={caminhoParticipantes}>Participantes</Link>
          <Icone nome="setaDireita" tamanho={14} />
          <span aria-current="page">Pedidos</span>
        </nav>

        <header className="estudos-cabecalho">
          <div>
            <h1>Pedidos do estudo</h1>
            {estudo && (
              <p className="estudos-subtitulo historico-subtitulo">
                <span>{estudo.titulo}</span>
                <span className={`etiqueta etiqueta-${estudo.estado.toLowerCase()}`}>{NOMES_ESTADO[estudo.estado]}</span>
              </p>
            )}
          </div>
        </header>

        {tela.tipo === 'carregando' && <p className="estudos-cartao estudos-carregando">Carregando pedidos…</p>}

        {tela.tipo === 'erro' && (
          <div className="aviso aviso-erro" role="alert">
            <Icone nome="alerta" />
            <span className="aviso-texto">{tela.mensagem}</span>
            <button
              type="button"
              className="botao botao-secundario"
              onClick={() => {
                setTela({ tipo: 'carregando' });
                setTentativa((n) => n + 1);
              }}
            >
              Tentar novamente
            </button>
          </div>
        )}

        {tela.tipo === 'nao-encontrado' && (
          <section className="estudos-cartao estudos-vazio">
            <span className="estudos-vazio-icone">
              <Icone nome="usuarios" tamanho={30} />
            </span>
            <h2>Estudo não encontrado</h2>
            <p>O estudo não existe ou não está vinculado a você.</p>
            <Link className="botao botao-secundario" to="/estudos">
              Voltar para os estudos
            </Link>
          </section>
        )}

        {tela.tipo === 'pronto' && (
          <>
            <p className="aviso aviso-informacao">
              <Icone nome="info" />
              {responde
                ? 'Pedidos feitos pelos participantes no aplicativo. Datas e horas no horário de Recife.'
                : 'Os pedidos só podem ser respondidos com o estudo em Recrutamento ou Execução.'}
            </p>

            <section className="estudos-cartao pedidos-secao" aria-labelledby="titulo-reagendamento">
              <header className="pedidos-secao-cabecalho">
                <h2 id="titulo-reagendamento">
                  <Icone nome="calendario" />
                  Reagendamento
                </h2>
                {tela.reagendamentos.length > 0 && (
                  <span className="pedidos-secao-contagem">{textoPendentes(tela.reagendamentos.length)}</span>
                )}
              </header>
              {tela.reagendamentos.length === 0 ? (
                <p className="pedidos-vazio">Nenhum pedido pendente</p>
              ) : (
                <ul className="pedidos-lista">
                  {tela.reagendamentos.map((p) => (
                    <li key={p.id} className="pedido-cartao">
                      <div className="pedido-dados">
                        <div className="pedido-identificacao">
                          <span className="pedido-nome">{p.participanteNome}</span>
                          <span className="pedido-visita">
                            Visita: <span>{p.visitaNome}</span>
                          </span>
                        </div>
                        <div className="pedido-datas">
                          <div className="pedido-campo">
                            <span className="pedido-rotulo">Data atual</span>
                            <span className="pedido-data">{formatarDataHora(p.dataHoraOriginal)}</span>
                          </div>
                          <Icone nome="seta" tamanho={16} className="pedido-seta" />
                          <div className="pedido-campo">
                            <span className="pedido-rotulo">Data desejada</span>
                            <span className="pedido-data pedido-data-desejada">
                              {formatarDataHora(p.dataHoraDesejada)}
                            </span>
                          </div>
                        </div>
                        <div className="pedido-campo">
                          <span className="pedido-rotulo">Motivo</span>
                          <span className="pedido-motivo-texto">{p.motivo || semMotivo}</span>
                        </div>
                        <span className="pedido-solicitado">
                          <Icone nome="relogio" tamanho={14} />
                          Pedido em <span>{formatarDataHora(p.solicitadaEm)}</span>
                        </span>
                      </div>
                      {responde && (
                        <div className="pedido-acoes">
                          <button
                            type="button"
                            className="botao botao-primario"
                            onClick={() => setAcao({ tipo: 'aprovar', pedido: p })}
                            aria-label={`Aprovar o reagendamento de ${p.participanteNome}`}
                          >
                            <Icone nome="sucesso" />
                            Aprovar
                          </button>
                          <button
                            type="button"
                            className="botao botao-secundario"
                            onClick={() => setAcao({ tipo: 'recusar', pedido: p })}
                            aria-label={`Recusar o reagendamento de ${p.participanteNome}`}
                          >
                            Recusar
                          </button>
                        </div>
                      )}
                    </li>
                  ))}
                </ul>
              )}
            </section>

            <section className="estudos-cartao pedidos-secao" aria-labelledby="titulo-retirada">
              <header className="pedidos-secao-cabecalho">
                <h2 id="titulo-retirada">
                  <Icone nome="usuarioX" />
                  Retirada
                </h2>
                {tela.retiradas.length > 0 && (
                  <span className="pedidos-secao-contagem">{textoPendentes(tela.retiradas.length)}</span>
                )}
              </header>
              {tela.retiradas.length === 0 ? (
                <p className="pedidos-vazio">Nenhum pedido pendente</p>
              ) : (
                <ul className="pedidos-lista">
                  {tela.retiradas.map((p) => (
                    <li key={p.id} className="pedido-cartao">
                      <div className="pedido-dados">
                        <span className="pedido-nome">{p.participanteNome}</span>
                        <div className="pedido-campo">
                          <span className="pedido-rotulo">Motivo</span>
                          <span className="pedido-motivo-texto">{p.motivo || semMotivo}</span>
                        </div>
                        <span className="pedido-solicitado">
                          <Icone nome="relogio" tamanho={14} />
                          Pedido em <span>{formatarDataHora(p.solicitadaEm)}</span>
                        </span>
                      </div>
                      {responde && (
                        <div className="pedido-acoes">
                          <button
                            type="button"
                            className="botao botao-retirar"
                            onClick={() => setAcao({ tipo: 'concluir', pedido: p })}
                            aria-label={`Concluir a retirada de ${p.participanteNome}`}
                          >
                            <Icone nome="usuarioX" />
                            Concluir retirada
                          </button>
                        </div>
                      )}
                    </li>
                  ))}
                </ul>
              )}
            </section>
          </>
        )}

        <div className="estudos-acoes">
          <Link className="botao botao-secundario" to={caminhoParticipantes}>
            Voltar
          </Link>
        </div>
      </main>
    </div>
  );
}
