# Release 2: Acompanhamento e participante

**Data de entrega:** 10/12/2026
**Tag:** `release2`
**Sprints cobertas:** Sprint 3 (10/11 a 23/11) e Sprint 4 (24/11 a 10/12)

## 1. Objetivo da entrega

Acompanhar pela web os participantes incluídos nos estudos e levar o participante para o aplicativo. Pela web, a equipe agenda e registra visitas, registra os resultados fictícios, consulta o histórico, retira participantes, responde aos pedidos feitos no app e acompanha cada estudo pelo painel de indicadores e pelo relatório em PDF. Pelo aplicativo, o participante entra com a própria conta, consulta os seus estudos e visitas, confirma presença e pede reagendamento ou retirada.

Web, aplicativo e backend usam a mesma API e os mesmos dados persistidos: uma visita agendada na web aparece para o participante no app, e um pedido feito no app aparece para o coordenador na web.

## 2. Requisitos

| ID | Requisito | Sprint | Situação | Justificativa |
|----|-----------|--------|----------|---------------|
| RF02 e RF03 (app) | Login, logout e acesso restrito ao participante no aplicativo | 3 | Concluído | Login e logout integrados à API com a sessão do Spring Security por cookie e token CSRF. Outros perfis recebem um aviso e a sessão é encerrada. |
| RF12 | Agendar visitas | 3 | Concluído | O coordenador vinculado agenda e reagenda visitas de participantes ativos a partir das visitas previstas do protocolo, dentro do período do estudo e com um único agendamento pendente por visita prevista. |
| RF13 | Registrar realização, ausência e cancelamento | 3 | Concluído | Registro da situação da visita, cancelamento com motivo e correção com justificativa, guardando o registro anterior. O encerramento do estudo fica bloqueado enquanto houver visita agendada. |
| RF14 | Registrar resultados fictícios das avaliações | 3 | Concluído | Um resultado por atividade prevista, só em visita realizada, com edição posterior. Depois do primeiro resultado, a situação da visita não pode mais ser corrigida. |
| RF15 | Consultar o histórico do participante | 3 | Concluído | Visitas, resultados, correções e retirada em ordem cronológica, para o coordenador vinculado e para o pesquisador responsável (só leitura). |
| RF16 | Registrar a retirada do participante | 3 | Concluído | Retirada irreversível com motivo obrigatório. Cancela as visitas agendadas e preserva o histórico. Na Sprint 4, passou a cancelar também os pedidos de reagendamento pendentes. |
| RF17 | Consultar os estudos do participante no app | 3 e 4 | Concluído | O app lista as participações ativas e retiradas do próprio participante. Na Sprint 4, ganhou a tela de detalhe do estudo, com o período da participação. |
| RF18 | Consultar as próximas visitas e o histórico de comparecimento no app | 3 | Concluído | Abas de próximas visitas e de histórico, sem resultados, motivos nem quem registrou. |
| RF19 | Confirmar presença e pedir reagendamento | 4 | Concluído | O participante confirma presença ou pede uma nova data para uma visita futura agendada. O coordenador aprova o pedido com a nova data ou recusa com justificativa, pela web. Aprovar limpa a confirmação anterior. |
| RF20 | Pedir a retirada voluntária | 4 | Concluído | O participante pede a retirada pelo app, com motivo opcional. O coordenador conclui o pedido pela web, com os mesmos efeitos da retirada do RF16. |
| RF21 | Painel de indicadores por estudo | 4 | Concluído | O pesquisador responsável e o coordenador vinculado veem seis contagens do estudo: candidatos, incluídos, ativos, retirados, visitas realizadas e visitas pendentes. |
| RF22 | Relatório simplificado em PDF | 4 | Concluído | O mesmo público do painel baixa um PDF com a identificação e o estado do estudo, a data de geração em UTC e as mesmas seis contagens. |

Na Sprint 4, a equipe também complementou o RF01, o RF02 e o RF11 com a troca da própria senha, a troca obrigatória no primeiro acesso, o aviso de nome divergente na inclusão e o bloqueio da troca de e-mail de participante com participação, conforme a [modelagem da troca de senha](../../docs/modelagem/feat-mudanca-senha.md).

A auditoria das operações (D12) ficou fora do escopo da Release 2, por acordo com a professora na Sprint 3.

## 3. Funcionalidades entregues

### 3.1 Web
**Responsáveis:** Suelle Ferreira Maciel (Web 1) e Sinddy Lorranny Nobrega Nascimento (Web 2)

As telas novas usam o mesmo cliente HTTP da Release 1, com sessão por cookie e proteção CSRF. Cada serviço tem uma versão real e uma simulada, escolhidas por variáveis de ambiente (`VITE_ACOMPANHAMENTO_API` e `VITE_PAINEL_API`), o que permitiu construir as telas antes dos endpoints. Instruções de execução em [`guia-execucao-web.md`](../../docs/execucao/guia-execucao-web.md).

#### Visitas do participante (RF12 e RF13) • Sprint 3 • Suelle
O coordenador abre a lista de participantes incluídos pelo estudo (`/estudos/:id/participacoes`) e, em cada participante, a tela de visitas.

- **Lista de participantes:** data de inclusão, situação (Ativo ou Retirado) e as ações permitidas ao perfil. O pesquisador responsável vê a lista somente para consulta.
- **Agendamento e reagendamento (RF12):** escolha da visita prevista, data e hora, com validação no navegador e as mensagens do backend (visita já agendada, data fora do período).
- **Registro e correção (RF13):** realização e ausência a partir do dia da visita, cancelamento com motivo a qualquer momento e correção com justificativa. A correção fica bloqueada quando a visita já tem resultados.

| RF | Sucesso | Erro ou validação |
|---|---|---|
| RF12 | [Lista de participantes](evidencias/web/01-rf12-lista-participantes.png) • [Visita agendada](evidencias/web/04-rf12-agendamento-sucesso.png) • [Reagendamento](evidencias/web/06-rf12-reagendamento-sucesso.png) • [Pesquisador só consulta](evidencias/web/15-rf12-pesquisador-somente-consulta.png) | [Campos vazios](evidencias/web/02-rf12-agendamento-erro-campos-vazios.png) • [Data anterior a hoje](evidencias/web/03-rf12-agendamento-erro-data.png) • [Visita já agendada](evidencias/web/05-rf12-agendamento-erro-duplicado.png) |
| RF13 | [Ações por data](evidencias/web/07-rf13-acoes-por-data.png) • [Cancelamento](evidencias/web/09-rf13-cancelamento-sucesso.png) • [Correção para ausente](evidencias/web/10-rf13-correcao-cancelada-ausente.png) • [Correção para realizada](evidencias/web/12-rf13-correcao-sucesso.png) • [Correção no histórico](evidencias/web/13-rf13-historico-correcao.png) | [Cancelamento sem motivo](evidencias/web/08-rf13-cancelamento-erro-motivo.png) • [Correção sem justificativa](evidencias/web/11-rf13-correcao-erro-justificativa.png) |

#### Resultados, histórico e retirada (RF14 a RF16) • Sprint 3 • Sinddy
- **Resultados (RF14):** pelo histórico, uma visita realizada abre o formulário com um campo por atividade prevista (1 a 1.000 caracteres) e o aviso de dados fictícios. Só os campos alterados são enviados, e os resultados salvos podem ser editados.
- **Histórico (RF15):** visitas, resultados, correções e retirada em ordem cronológica, com quem registrou e quando. O pesquisador responsável consulta sem ações.
- **Retirada (RF16):** pela lista ou pelo histórico, um diálogo explica que a retirada é irreversível e o que será cancelado ou mantido, e exige o motivo (1 a 500 caracteres).

| RF | Sucesso | Erro ou validação |
|---|---|---|
| RF14 | [Ação no histórico](evidencias/web/24-rf14-historico-registrar-resultados.png) • [Formulário](evidencias/web/25-rf14-resultados-formulario.png) • [Resultados salvos](evidencias/web/27-rf14-resultados-sucesso.png) • [Edição](evidencias/web/28-rf14-resultados-edicao.png) | [Texto acima do limite](evidencias/web/26-rf14-resultados-erro-texto-longo.png) • [Visita não realizada](evidencias/web/29-rf14-resultados-visita-nao-realizada.png) |
| RF15 | [Histórico do pesquisador](evidencias/web/30-rf15-historico-pesquisador.png) | [Participante não encontrado](evidencias/web/31-rf15-historico-nao-encontrado.png) |
| RF16 | [Ação na lista](evidencias/web/18-rf16-retirada-lista-participantes.png) • [Diálogo](evidencias/web/19-rf16-retirada-dialogo-confirmacao.png) • [Motivo preenchido](evidencias/web/21-rf16-retirada-motivo-preenchido.png) • [Retirada registrada](evidencias/web/22-rf16-retirada-sucesso.png) • [Pelo histórico](evidencias/web/32-rf16-retirada-pelo-historico-dialogo.png) • [Retirada pelo histórico](evidencias/web/33-rf16-retirada-pelo-historico-sucesso.png) | [Motivo obrigatório](evidencias/web/20-rf16-retirada-erro-motivo-obrigatorio.png) • [Agendamento bloqueado](evidencias/web/23-rf16-retirada-agendamento-bloqueado.png) |

#### Pedidos do participante (RF19 e RF20) • Sprint 4 • Suelle
O coordenador abre os pedidos pelo estudo (`/estudos/:id/pedidos`). A tela mostra um cartão por pedido pendente, com o participante, a visita, a data pedida e o motivo.

- **Reagendamento (RF19):** aprovar abre um diálogo com a nova data e hora já preenchidas com a data pedida; recusar exige justificativa de até 500 caracteres. Quando o pedido mudou desde que a lista foi carregada, a mensagem do backend aparece no diálogo e a lista é recarregada ao fechá-lo.
- **Retirada voluntária (RF20):** concluir o pedido abre o mesmo diálogo da retirada do RF16, já com o motivo informado pelo participante.
- **Confirmação de presença:** a data em que o participante confirmou aparece na lista de visitas agendadas e no histórico.
- **Acesso aos pedidos:** a lista de participantes ganhou o botão "Pedidos", com o número de pedidos pendentes. O pesquisador recebe o acesso negado na tela de pedidos, porque só o coordenador responde.

| RF | Sucesso | Erro ou validação |
|---|---|---|
| RF19 | [Presença na lista](evidencias/web/34-rf19-presenca-confirmada-lista.png) • [Presença no histórico](evidencias/web/35-rf19-presenca-confirmada-historico.png) • [Botão Pedidos](evidencias/web/36-rf19-rf20-lista-botao-pedidos.png) • [Pedidos do estudo](evidencias/web/37-rf19-rf20-pedidos-do-estudo.png) • [Diálogo de aprovação](evidencias/web/39-rf19-aprovacao-dialogo.png) • [Aprovado](evidencias/web/41-rf19-aprovacao-sucesso.png) • [Visita reagendada](evidencias/web/42-rf19-visita-reagendada.png) • [Recusado](evidencias/web/46-rf19-recusa-sucesso.png) | [Recusa sem justificativa](evidencias/web/38-rf19-recusa-erro-justificativa.png) • [Data anterior a hoje](evidencias/web/40-rf19-aprovacao-erro-data-passada.png) • [Pesquisador sem acesso](evidencias/web/47-rf19-rf20-pesquisador-acesso-negado.png) |
| RF20 | [Diálogo de conclusão](evidencias/web/43-rf20-conclusao-dialogo.png) • [Retirada concluída](evidencias/web/44-rf20-conclusao-sucesso.png) • [Participante retirado](evidencias/web/45-rf20-participante-retirado.png) | |

As capturas dos pedidos (34 a 47) foram feitas com os serviços simulados da web e o login pelo backend local, como descrito no guia de execução.

#### Painel e relatório (RF21 e RF22) • Sprint 4 • Sinddy
O pesquisador e o coordenador abrem o **Painel** pelo menu (`/painel`). O administrador e o participante não veem o item e recebem o acesso negado na rota.

- **Painel (RF21):** a pessoa escolhe um dos estudos vinculados a ela, e o estudo escolhido fica no endereço (`?estudo={id}`). O painel mostra seis indicadores: candidatos cadastrados, participantes incluídos, ativos, retirados, visitas realizadas e visitas pendentes. O botão "Atualizar" refaz a consulta.
- **Relatório (RF22):** o botão "Baixar relatório (PDF)" gera e baixa `relatorio-estudo-{id}.pdf`. Enquanto o PDF é gerado, o botão mostra "Gerando relatório…". Estudo fora do vínculo e falha na geração mostram mensagens próprias, sem sair do painel.

| RF | Sucesso | Erro ou acesso negado |
|---|---|---|
| RF21 | [Painel do pesquisador](evidencias/web/66-rf21-painel-pesquisador.png) • [Painel do coordenador](evidencias/web/67-rf21-painel-coordenador.png) | [Estudo não encontrado](evidencias/web/70-rf21-estudo-nao-encontrado.png) • [Administrador sem acesso](evidencias/web/71-rf21-rf22-administrador-acesso-negado.png) • [Participante sem acesso](evidencias/web/72-rf21-rf22-participante-acesso-negado.png) |
| RF22 | [Relatório baixado](evidencias/web/68-rf22-relatorio-baixado.png) • [PDF aberto](evidencias/web/69-rf22-relatorio-pdf.png) | Os mesmos acessos negados do RF21 valem para o relatório. |

As capturas do painel e do relatório (66 a 72) usam a API real (`VITE_PAINEL_API=real`), com um estudo fictício preparado pela API: 5 candidatos, 3 incluídos, 2 ativos, 1 retirado, 2 visitas realizadas e 2 pendentes. O PDF traz as mesmas contagens do painel. A preparação dos dados está no guia de execução web.

#### Troca de senha e aviso de nome (RF01, RF02 e RF11) • Sprint 4 • Suelle
- **Primeiro acesso:** a conta criada pelo administrador entra direto na tela "Alterar senha", com a barra só com a marca e "Sair", até trocar a senha inicial.
- **Troca voluntária:** "Alterar senha" no menu da conta dos quatro perfis, com validação no navegador e os erros do backend no campo certo.
- **Vínculos da conta:** o administrador não consegue trocar o e-mail de um participante com participação em estudo, e a inclusão avisa, sem bloquear, quando o nome da conta é diferente do nome do candidato.

| Fluxo | Sucesso | Erro ou validação |
|---|---|---|
| Troca de senha (RF01 e RF02) | [Cadastro da conta](evidencias/web/50-rf01-cadastro-conta-nova.png) • [Conta criada](evidencias/web/51-rf01-conta-criada.png) • [Troca obrigatória](evidencias/web/52-rf02-primeiro-acesso-troca-obrigatoria.png) • [Menu restrito](evidencias/web/53-rf02-primeiro-acesso-menu-restrito.png) • [Troca concluída](evidencias/web/57-rf02-troca-sucesso.png) • [Login com a nova senha](evidencias/web/58-rf02-login-nova-senha.png) • [Menu com Alterar senha](evidencias/web/59-rf02-menu-alterar-senha.png) • [Troca voluntária](evidencias/web/60-rf02-troca-voluntaria.png) | [Senha curta e confirmação diferente](evidencias/web/54-rf02-troca-erros-validacao.png) • [Senha atual incorreta](evidencias/web/55-rf02-troca-senha-atual-incorreta.png) • [Nova igual à atual](evidencias/web/56-rf02-troca-nova-igual-atual.png) |
| Vínculos da conta (RF01 e RF11) | [Nome divergente com aviso](evidencias/web/64-rf11-inclusao-aviso-nome-divergente.png) • [Nome sem aviso](evidencias/web/65-rf11-inclusao-nome-sem-aviso.png) | [E-mail com participação](evidencias/web/61-rf01-email-com-vinculos.png) |

As capturas da troca de senha e do aviso de nome (50 a 65) usam a API real, com contas e candidatos fictícios.

#### Testes da web
Testes de componentes e de serviços com Vitest e Testing Library e E2E com Playwright.

- **Sprint 3:** 642 testes em 42 arquivos, com 99,4% das linhas cobertas, e 3 cenários E2E de agendamento e registro de visitas. [Execução](evidencias/web/16-rf12-13-testes.png) • [Cobertura](evidencias/web/17-rf12-13-cobertura.png) • [E2E](evidencias/web/e2e/02-rf12-e2e-agendamento-sucesso.png)
- **Sprint 4:** 822 testes em 53 arquivos, com 99,53% das linhas cobertas, incluindo as telas de pedidos, o painel, o relatório e a troca de senha. [Execução](evidencias/web/62-senha-testes.png) • [Cobertura](evidencias/web/63-senha-cobertura.png). O E2E com Playwright passou a ter 8 cenários: os 3 da Sprint 3 e 5 novos, de recusa e aprovação do reagendamento, conclusão da retirada e painel antes e depois da retirada. [Execução do E2E](evidencias/web/e2e/07-e2e-execucao.png) • [Pedidos](evidencias/web/e2e/08-rf19-e2e-pedidos-pendentes.png) • [Painel](evidencias/web/e2e/16-rf21-e2e-painel-apos-retirada.png) Antes da troca de senha, eram 757 testes em 51 arquivos, com 99,49%: [execução](evidencias/web/48-sprint4-testes.png) • [cobertura](evidencias/web/49-sprint4-cobertura.png).

### 3.2 Mobile
**Responsável:** Horlan Silva de Lacerda

Na Release 2, o aplicativo deixou de ser um protótipo e passou a consumir a API com a conta do participante.

- **Acesso (RF02 e RF03):** login e logout integrados, sessão recuperada ao abrir o app e verificada ao voltar do segundo plano, tempo limite nas requisições e bloqueio dos perfis que não são de participante.
- **Estudos (RF17):** participações ativas e retiradas, do estudo incluído mais recentemente para o mais antigo. Cada cartão mostra a data de inclusão e a próxima visita, ou a data de saída quando a participação foi retirada. A tela de detalhe do estudo reúne as visitas e o pedido de retirada.
- **Visitas (RF18):** abas de próximas visitas e de histórico de comparecimento.
- **Confirmação de presença e reagendamento (RF19):** na visita futura agendada, o participante confirma presença ou pede uma nova data com motivo opcional, e acompanha a resposta do coordenador.
- **Retirada voluntária (RF20):** no detalhe do estudo, "Solicitar retirada do estudo" abre a confirmação com motivo opcional, e o pedido fica pendente até o coordenador concluí-lo.
- **Troca de senha (complemento do RF02):** "Alterar senha" na aba Perfil, que passou a ter só essa opção e "Sair", com validação dos campos e o cartão "Senha alterada" ao salvar. Na troca obrigatória, as abas só são liberadas depois que a API confirma a alteração.

#### Evidências do mobile

| Fluxo | Sucesso | Erro ou validação |
|---|---|---|
| Login e acesso (RF02 e RF03) | [Login](evidencias/mobile/03-rf02-login-sucesso.jpeg) • [Sair](evidencias/mobile/04-rf02-login-aba-perfil-sair.jpeg) • [Sessão por cookie](evidencias/mobile/18-rf02-sessao-persistencia-cookie.jpeg) | [Credenciais inválidas](evidencias/mobile/02-rf02-login-erro-credenciais.jpeg) • [Pesquisador bloqueado](evidencias/mobile/05-rf02-acesso-pesquisador-bloqueado.jpeg) • [Coordenador bloqueado](evidencias/mobile/06-rf02-acesso-coordenador-bloqueado.jpeg) • [Sem conexão](evidencias/mobile/19-rf02-login-erro-conexao.jpeg) |
| Estudos (RF17) | [Participação ativa](evidencias/mobile/08-rf17-estudos-participacao-ativa.jpeg) • [Participação retirada](evidencias/mobile/09-rf17-estudos-participacao-retirada.jpeg) • [Cartão com inclusão e próxima visita](evidencias/mobile/42-rf17-card-estudo-inclusao-proxima-visita-sucesso.jpeg) • [Cartão com saída](evidencias/mobile/43-rf17-card-estudo-retirado-saida-sucesso.jpeg) • [Mais recente primeiro](evidencias/mobile/49-rf17-lista-estudos-mais-recente-primeiro-sucesso.jpeg) • [Lista vazia](evidencias/mobile/07-rf17-estudos-lista-vazia.jpeg) | [Falha ao carregar](evidencias/mobile/20-rf17-estudos-erro-carregamento.jpeg) |
| Visitas (RF18) | [Visita agendada](evidencias/mobile/11-rf18-visitas-visita-agendada.jpeg) • [Histórico](evidencias/mobile/12-rf18-visitas-historico-visitas-canceladas.jpeg) • [Lista vazia](evidencias/mobile/10-rf18-visitas-lista-vazia.jpeg) | [Falha nas próximas](evidencias/mobile/21-rf18-visitas-proximas-erro-carregamento.jpeg) • [Falha no histórico](evidencias/mobile/22-rf18-visitas-historico-erro-carregamento.jpeg) |
| Confirmação de presença (RF19) | [Visita agendada](evidencias/mobile/23-rf19-confirmar-presenca-visita-agendada-sucesso.jpeg) • [Presença confirmada](evidencias/mobile/24-rf19-confirmar-presenca-confirmada-sucesso.jpeg) | [Visita indisponível](evidencias/mobile/25-rf19-confirmar-presenca-visita-indisponivel-erro.jpeg) |
| Reagendamento (RF19) | [Formulário](evidencias/mobile/28-rf19-reagendamento-formulario-preenchido.jpeg) • [Pedido pendente](evidencias/mobile/29-rf19-reagendamento-pedido-pendente-sucesso.jpeg) • [Aprovado](evidencias/mobile/30-rf19-reagendamento-aprovado-sucesso.jpeg) • [Nova data](evidencias/mobile/31-rf19-reagendamento-confirmacao-nova-data-sucesso.jpeg) • [Recusado](evidencias/mobile/32-rf19-reagendamento-recusado-sucesso.jpeg) | [Data inválida](evidencias/mobile/33-rf19-reagendamento-data-invalida-erro.jpeg) • [Hora inválida](evidencias/mobile/34-rf19-reagendamento-hora-invalida-erro.jpeg) |
| Retirada voluntária (RF20) | [Estudo ativo](evidencias/mobile/36-rf20-retirada-estudo-ativo-visita-agendada-sucesso.jpeg) • [Confirmação com motivo](evidencias/mobile/38-rf20-retirada-confirmacao-motivo-opcional-sucesso.jpeg) • [Pedido pendente](evidencias/mobile/39-rf20-retirada-pedido-pendente-com-motivo-sucesso.jpeg) • [Retirada concluída](evidencias/mobile/40-rf20-retirada-concluida-estudo-retirado-sucesso.jpeg) • [Detalhe do estudo retirado](evidencias/mobile/44-rf20-detalhe-estudo-retirado-sucesso.jpeg) | |
| Troca de senha (RF02) | [Atalho no Perfil](evidencias/mobile/51-rf02-alterar-senha-atalho-perfil.jpeg) • [Perfil só com Alterar senha e Sair](evidencias/mobile/63-mobile-perfil-sem-minhas-solicitacoes.jpeg) • [Formulário preenchido](evidencias/mobile/55-rf02-alterar-senha-formulario-preenchido.jpeg) • [Senha alterada](evidencias/mobile/56-rf02-alterar-senha-sucesso.jpeg) | [Campos obrigatórios](evidencias/mobile/57-rf02-alterar-senha-erro-campos-obrigatorios.jpeg) • [Nova igual à atual](evidencias/mobile/59-rf02-alterar-senha-erro-nova-senha-igual-a-atual.jpeg) • [Senha atual incorreta](evidencias/mobile/60-rf02-alterar-senha-erro-senha-atual-incorreta.jpeg) • [Nova senha curta](evidencias/mobile/61-rf02-alterar-senha-erro-nova-senha-curta.jpeg) |
| E2E com Maestro (RF19 e RF20) | [Confirmação de presença](evidencias/mobile/45-rf19-maestro-confirmacao-presenca-sucesso.png) • [Reagendamento](evidencias/mobile/46-rf19-maestro-reagendamento-sucesso.png) • [Retirada](evidencias/mobile/47-rf20-maestro-retirada-sucesso.png) | |

Roteiro da sessão no Android: [roteiro-rf02-validacao-sessao.md](evidencias/mobile/roteiro-rf02-validacao-sessao.md).

### 3.3 Backend
**Responsáveis:** Georis Samuel e Luiz Inácio

A API ganhou as rotas de acompanhamento do coordenador (`/estudos/{estudoId}/...`) e as rotas do participante (`/participante/...`), que usam a conta da sessão em vez de receber o participante na URL. Toda operação de escrita bloqueia o estudo antes de reler os dados, para que operações simultâneas não se baseiem em um estado antigo.

#### Acompanhamento (RF12 a RF16) • Sprint 3 • Georis e Luiz
- **Modelo e migrações:** visitas agendadas, resultados por atividade, correções e retirada, com o modelo de domínio do acompanhamento.
- **Visitas (RF12 e RF13):** listagem das participações, agendamento, reagendamento, registro, correção e bloqueio do encerramento do estudo com visita agendada.
- **Resultados e histórico (RF14 e RF15):** registro, edição e consulta dos resultados e histórico completo da participação.
- **Retirada (RF16):** retirada irreversível, que cancela as visitas agendadas com o motivo "Retirada do participante".

#### Participante (RF17 a RF20) • Sprints 3 e 4 • Georis e Luiz
- **Sessão no app:** a sessão por cookie e o token CSRF foram validados no dispositivo antes da implementação do login mobile.
- **Consultas (RF17 e RF18):** `/participante/estudos`, `/participante/visitas/proximas` e `/participante/visitas/historico`, sem resultados, motivos nem quem registrou.
- **Pedidos (RF19 e RF20):** confirmação de presença, pedido de reagendamento e pedido de retirada, com no máximo um pedido pendente por visita ou por participação. O coordenador lista, aprova ou recusa os reagendamentos e conclui as retiradas.
- **Regras ajustadas:** aprovar um reagendamento limpa a confirmação de presença; a retirada cancela os pedidos de reagendamento pendentes; o encerramento do estudo fica bloqueado também com pedido pendente.
- **Dados de demonstração:** a migração V13 cria um estudo em execução com uma participação ativa para `participante@clinicalstudypb.test`.

#### Painel e relatório (RF21 e RF22) • Sprint 4 • Luiz
- **Painel (RF21):** `GET /estudos/{estudoId}/indicadores` faz as seis contagens numa mesma transação de leitura, para o pesquisador responsável e o coordenador vinculado.
- **Relatório (RF22):** `GET /estudos/{estudoId}/relatorio` gera o PDF com PDFBox a partir das mesmas contagens e permissões do painel.

Documentação: [contrato do acompanhamento (RF12 a RF22)](../../docs/api/acompanhamento-de-participantes.md) • [modelagem RF12 a RF18](../../docs/modelagem/RF12-RF18.md) • [modelagem RF19 e RF20](../../docs/modelagem/RF19-RF20.md) • [decisões e versões](../../docs/decisoes-e-versoes.md).

#### Evidências do backend

| Evidência | Comprovação |
|---|---|
| [Testes por requisito](evidencias/backend/spring/) (RF07 e RF12 a RF22) | Testes Spring de cada requisito executados sem falhas. |
| [Suíte padrão](evidencias/backend/spring/testes-spring-suite-completa-release2.png) e [integração](evidencias/backend/spring/testes-spring-integracao-release2.png) | 1.073 testes aprovados na Release 2 (950 da suíte padrão e 123 de integração). |
| [Cobertura JaCoCo](evidencias/backend/jacoco/cobertura-jacoco-release2.png) e [resumo](evidencias/backend/jacoco/resumo-cobertura-terminal-release2.png) | 98,58% das linhas e 98,42% das linhas dos services. |
| [Swagger](evidencias/backend/swagger/) | 41 cenários manuais das rotas novas. |
| [Postman](evidencias/backend/postman/relatorio-execucao.md) | Coleção das Releases 1 e 2 com 270 requisições e 499 testes, 0 falhas. |

### 3.4 Diagramas

Os diagramas de sequência mostram os fluxos principais da release, das telas até o banco, com os erros de cada etapa.

| Diagrama | Fluxos |
|---|---|
| [Visitas](../../docs/diagramas/13_sequencia_visitas.png) | Agendamento, reagendamento, registro e correção (RF12 e RF13). |
| [Resultados e retirada](../../docs/diagramas/14_sequencia_resultados_retirada.png) | Resultados, histórico e retirada (RF14 a RF16). |
| [Pedidos do participante](../../docs/diagramas/16_sequencia_pedidos_participante.png) | Confirmação, reagendamento e retirada no app, e respostas do coordenador na web (RF19 e RF20). |
| [Painel e relatório](../../docs/diagramas/17_sequencia_painel_relatorio.png) | Painel de indicadores e download do PDF (RF21 e RF22). |
| [Modelo de domínio do acompanhamento](../../docs/diagramas/15_modelo_dominio_acompanhamento.png) | Participação, visitas agendadas, resultados, correções, retirada e pedidos. |

## 4. Alterações na arquitetura e no stack

Não houve troca das tecnologias definidas no Kickoff. Dentro do mesmo stack, a release acrescentou:

- novas migrações Flyway para o acompanhamento (Sprint 3), para os pedidos do participante (Sprint 4) e para os dados de demonstração (V13);
- a biblioteca PDFBox no backend, para gerar o relatório do RF22;
- rotas do participante baseadas na sessão, sem identificador de participante na URL;
- na web, os seletores `VITE_ACOMPANHAMENTO_API` e `VITE_PAINEL_API`, e a leitura de erros JSON que chegam como arquivo no download do PDF;
- no mobile, o consumo da API com sessão por cookie e token CSRF, e a tela de detalhe do estudo;
- no GitHub Actions, o job do mobile, ao lado dos jobs de backend e web.

## 5. Resultados dos testes e cobertura

As execuções abaixo são distintas e não devem ser somadas. O detalhamento por teste está na [tabela de testes da Release 2](evidencias/tabela-de-testes.md).

- **Backend:** 1.073 testes aprovados na Release 2 (950 da suíte padrão e 123 de integração), sem falhas, erros nem ignorados. Cobertura JaCoCo de 98,58% das linhas e 98,42% das linhas dos services, acima do mínimo de 80%. Na Sprint 3, foram 586 testes, com 97,7% das linhas. [Suíte](evidencias/backend/spring/testes-spring-suite-completa-release2.png) • [JaCoCo](evidencias/backend/jacoco/cobertura-jacoco-release2.png)
- **API:** coleção Postman com 270 requisições e 499 testes, 0 falhas, e 41 cenários manuais no Swagger. [Relatório Postman](evidencias/backend/postman/relatorio-execucao.md)
- **Web:** 822 testes em 53 arquivos na Sprint 4, com 99,53% das linhas cobertas, e 8 cenários E2E com Playwright. Na Sprint 3, foram 642 testes, com 99,4% das linhas, e 3 cenários E2E. [Execução da Sprint 4](evidencias/web/62-senha-testes.png) • [Cobertura da Sprint 4](evidencias/web/63-senha-cobertura.png) • [E2E](evidencias/web/e2e/07-e2e-execucao.png)
- **Mobile:** 124 testes Jest aprovados em 11 suítes na Sprint 4 (39 na Sprint 3), com 88,21% das linhas cobertas, depois da unificação dos testes repetidos e da troca de senha, e 4 fluxos E2E com Maestro: login, navegação e logout, confirmação de presença, reagendamento e retirada. [Jest da Sprint 4](evidencias/mobile/62-mobile-jest-cobertura-geral-124-testes.png) • [Maestro: login](evidencias/mobile/15-rf02-e2e-maestro-login-navegacao-logout.png) • [Maestro: retirada](evidencias/mobile/47-rf20-maestro-retirada-sucesso.png)
- **Regressão em ambiente limpo:** Postman, web, mobile e E2E executados com o banco recriado, todos sem falhas. [Relatório](evidencias/regressao/regressao-ambiente-limpo.md)

_Testes, documentação e revisão de código são responsabilidades compartilhadas por toda a equipe._

## 6. Problemas conhecidos e pendências

- **Campos de data e hora da web (Task 4067):** as datas exibidas pelo sistema seguem o formato brasileiro, mas os campos de data e hora para preencher são nativos do navegador e seguem o idioma configurado nele. A equipe combinou manter os campos nativos e registrar a orientação no guia de execução web.
- **Auditoria (D12):** fora do escopo, por acordo com a professora.

## 7. Processo de desenvolvimento

### Sprint 3 (10/11 a 23/11)
A Sprint 3 entregou o acompanhamento dos participantes na web (RF12 a RF16) e o login e as consultas do participante no app (RF17 e RF18). A sprint foi organizada por um cronograma com prazo para cada task e com as dependências entre backend, web e mobile explícitas, o que deixou o burndown mais regular do que nas sprints anteriores. Foi encerrada em 23/11/2026 com 0 horas restantes no Azure.

- [Planning](sprints/sprint03/planning.md)
- [Review](sprints/sprint03/review.md)
- [Burndown](sprints/sprint03/burndown-chart-sprint3.png)

### Sprint 4 (24/11 a 10/12)
A Sprint 4 entregou as ações do participante no app (RF19 e RF20), as respostas do coordenador na web, o painel de indicadores e o relatório em PDF (RF21 e RF22), além dos ajustes recomendados na Review da Sprint 3: dados de demonstração, data de inclusão no app, testes do mobile no CI, formato brasileiro de data e hora e Javadoc do backend. A professora estendeu o prazo de 07/12 para 10/12/2026. O cronograma com prazo por task foi mantido, e o trabalho restante ficou abaixo da linha ideal do burndown a partir de 27/11. A sprint foi encerrada em 10/12/2026 com 0 horas restantes no Azure.

- [Planning](sprints/sprint04/planning.md)
- [Review](sprints/sprint04/review.md)
- [Burndown](sprints/sprint04/burndown-chart-sprint4.png)

### Organização da equipe

| Integrante | Papel | Contribuições na release |
|------------|-------|--------------------------|
| Georis Samuel | Tech Leader / Gerente | Modelagem e migrações do acompanhamento e dos pedidos; validação da sessão no app; retirada do participante (RF16); consultas do participante (RF17 e RF18); confirmação de presença, pedido de reagendamento e pedido de retirada (RF19 e RF20); ajuste das regras já entregues; revisão do contrato da API, do OpenAPI e do Javadoc. |
| Luiz Inácio | Desenvolvedor Backend | Agendamento e listagem das participações (RF12); registro de visitas e bloqueio do encerramento (RF13); resultados (RF14); histórico (RF15); resposta do coordenador aos reagendamentos; painel (RF21) e relatório em PDF (RF22); dados de demonstração; testes das regras do backend. |
| Suelle Maciel | Desenvolvedora Web (Web 1) | Lista de participantes, agendamento e registro de visitas (RF12 e RF13); telas de pedidos de reagendamento e de retirada (RF19 e RF20); confirmação de presença na lista e no histórico; troca de senha, primeiro acesso e aviso de nome divergente na web; formato brasileiro de data e hora; testes, evidências e guia de execução web; PO da Sprint 3. |
| Sinddy Lorranny Nobrega Nascimento | Desenvolvedora Web (Web 2) | Resultados (RF14), histórico (RF15) e retirada (RF16) na web; painel de indicadores (RF21) e download do relatório em PDF (RF22); testes das telas e dos serviços; diagramas de sequência; evidências com a API real; casos de uso atualizados; README da Release 2; PO da Sprint 4. |
| Horlan Silva de Lacerda | Desenvolvedor Mobile | Login, logout e acesso restrito no app; estudos (RF17) e visitas (RF18); confirmação de presença e reagendamento (RF19); detalhe do estudo e pedido de retirada (RF20); testes Jest e E2E com Maestro; evidências do mobile. |
| Gabriela Andrade | QA / DevOps | Testes de API no Postman e no Swagger do RF12 ao RF22; E2E web com Playwright; verificação da cobertura do backend; testes do mobile no GitHub Actions; regressão das Releases 1 e 2. |
