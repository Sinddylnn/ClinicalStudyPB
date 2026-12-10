# Guia de execução da aplicação web

Este guia mostra como instalar, executar e testar a aplicação web do ClinicalStudyPB. Ele cobre a Release 1 (Sprints 1 e 2) e a Sprint 3 da Release 2. No fim, reúne as evidências da Release 1 e da Sprint 3.

## Visão geral

Na Release 1, a web entrega os requisitos RF01 a RF11. Na Sprint 3 da Release 2, entrega os requisitos RF12 a RF16:

| Requisito | Sprint | O que a web faz                                                                                       |
| --------- | ------ | ----------------------------------------------------------------------------------------------------- |
| RF01      | 1      | O administrador lista, cadastra, edita, desativa e reativa contas dos quatro perfis.                  |
| RF02      | 1      | Qualquer conta ativa entra com e-mail e senha e sai encerrando a sessão no servidor.                  |
| RF03      | 1      | Cada perfil vê apenas o que pode usar. Rotas de outro perfil levam ao acesso negado.                  |
| RF04      | 1      | O pesquisador cadastra estudos e vê a lista dos seus estudos.                                         |
| RF05      | 2      | O pesquisador define os critérios de inclusão e exclusão do estudo.                                   |
| RF06      | 2      | O pesquisador define as visitas previstas e as atividades de cada visita.                             |
| RF07      | 2      | O pesquisador altera o estado do estudo, respeitando as transições e os requisitos de cada uma.        |
| RF08      | 2      | O coordenador cadastra candidatos nos estudos vinculados a ele.                                       |
| RF09      | 2      | O coordenador avalia os critérios de elegibilidade de cada candidato.                                 |
| RF10      | 2      | O coordenador registra o consentimento simulado do candidato.                                         |
| RF11      | 2      | O coordenador inclui candidatos elegíveis com consentimento, respeitando o limite de participantes.    |
| RF12      | 3      | O coordenador vê os participantes incluídos e agenda ou reagenda as visitas previstas.                |
| RF13      | 3      | O coordenador registra a visita como realizada, ausente ou cancelada e corrige um registro com justificativa. |
| RF14      | 3      | O coordenador lança os resultados fictícios das atividades de uma visita realizada.                   |
| RF15      | 3      | O coordenador e o pesquisador consultam o histórico de visitas e avaliações do participante.          |
| RF16      | 3      | O coordenador registra a retirada do participante, com motivo.                                        |

Quem usa a web:

- **Administrador:** gerencia as contas.
- **Pesquisador:** cadastra estudos e configura critérios, visitas e o estado de cada estudo. Também consulta a lista de participantes e o histórico de cada um, só para leitura.
- **Coordenador:** consulta os estudos vinculados a ele, conduz o recrutamento e acompanha os participantes incluídos.

A segurança é garantida pelo backend. A web organiza a navegação e mostra as respostas da API.

## Pré-requisitos

| Ferramenta            | Versão                         | Uso                                  |
| --------------------- | ------------------------------ | ------------------------------------ |
| Node.js               | 24.22.0 (ver `web/.nvmrc`)     | Aplicação web                        |
| Docker com Compose v2 | —                              | Banco PostgreSQL e backend (opcional) |
| JDK                   | 21 completo (`java` e `javac`) | Backend fora do Docker               |

No Windows e no macOS, o Docker Desktop precisa estar aberto antes de subir o banco.

## Subir o banco e o backend

Todas as telas pedem login. Por isso, a web só funciona com o banco e o backend ligados. Há duas formas de subir os dois.

### Opção A: banco e backend no Docker (mais simples)

A partir da raiz do repositório:

```bash
docker compose up -d --build --wait
docker compose ps
```

O comando sobe o banco e o backend e espera os dois ficarem `healthy`. O backend fica em `http://localhost:8080`. Use `--build` sempre que o código do backend mudar. Os detalhes estão em [`execucao-docker.md`](execucao-docker.md).

Para subir também a web no Docker, use `docker compose --profile web up -d --build --wait`. Nesse modo, a web usa os estudos do backend (`VITE_ESTUDOS_API=real`). Para desenvolver ou testar os dados simulados, prefira rodar a web com `npm run dev`, como na seção "Rodar a web".

### Opção B: banco no Docker e backend pelo Maven

#### 1. Banco

A partir da raiz do repositório:

```bash
docker compose up -d db
docker compose ps
```

Espere o estado `healthy`. Sem o arquivo `.env` na raiz, a senha do banco é `clinicalstudypb_dev`. Os detalhes estão na seção "Banco de dados" do [README](../../README.md#banco-de-dados-postgresql-com-docker-compose).

Se `SPRING_DATASOURCE_USERNAME` e `SPRING_DATASOURCE_PASSWORD` já estiverem definidas no terminal, o Compose usa esses valores na criação do banco.

#### 2. Backend

O backend precisa destas variáveis, no mesmo terminal em que ele será iniciado:

| Variável                     | Valor local                                         |
| ---------------------------- | --------------------------------------------------- |
| `SPRING_DATASOURCE_URL`      | `jdbc:postgresql://localhost:5432/clinicalstudypb`  |
| `SPRING_DATASOURCE_USERNAME` | `clinicalstudypb`                                   |
| `SPRING_DATASOURCE_PASSWORD` | a senha do banco (`clinicalstudypb_dev` sem `.env`) |
| `WEB_ORIGINS`                | `http://localhost:5173`                             |

`WEB_ORIGINS` define a origem aceita para a web. Esse já é o valor padrão do backend, mas vale declarar.

Linux/macOS:

```bash
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/clinicalstudypb
export SPRING_DATASOURCE_USERNAME=clinicalstudypb
export SPRING_DATASOURCE_PASSWORD='SUBSTITUA_PELA_SENHA_DO_BANCO'
export WEB_ORIGINS=http://localhost:5173
cd backend
./mvnw spring-boot:run
```

Windows (PowerShell):

```powershell
$env:SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:5432/clinicalstudypb"
$env:SPRING_DATASOURCE_USERNAME="clinicalstudypb"
$env:SPRING_DATASOURCE_PASSWORD="SUBSTITUA_PELA_SENHA_DO_BANCO"
$env:WEB_ORIGINS="http://localhost:5173"
cd backend
.\mvnw.cmd spring-boot:run
```

As variáveis valem só para o terminal aberto. Ao abrir um terminal novo, defina-as de novo.

O backend está pronto quando aparece `Started ClinicalStudyPbApplication`. Deixe esse terminal aberto. Os detalhes estão na seção "Backend" do [README](../../README.md#backend) e no [guia de autenticação](../api/autenticacao.md).

## Credenciais fictícias

> **Dados fictícios.** As contas, os e-mails e as senhas abaixo servem só para testes locais. Não use dados reais.

A migração de dados fictícios do backend cria uma conta de cada perfil e dois estudos de exemplo, já com o coordenador vinculado:

| Conta                               | Senha      | Perfil        | Para testar                                        |
| ----------------------------------- | ---------- | ------------- | -------------------------------------------------- |
| `admin@clinicalstudypb.test`        | `Demo@123` | ADMINISTRADOR | Gestão de usuários                                 |
| `pesquisador@clinicalstudypb.test`  | `Demo@123` | PESQUISADOR   | Estudos, critérios, visitas e estados              |
| `coordenador@clinicalstudypb.test`  | `Demo@123` | COORDENADOR   | Recrutamento nos estudos vinculados                |
| `participante@clinicalstudypb.test` | `Demo@123` | PARTICIPANTE  | Conta usada na inclusão (o perfil usa o app mobile) |

Outras contas podem ser criadas pela tela de usuários, com a conta de administrador.

Para voltar o banco ao estado inicial, com só os dados fictícios, rode `docker compose down -v` e suba de novo. **Isso apaga todos os dados do banco local.**

## Rodar a web

Em outro terminal:

```bash
cd web
npm ci
npm run dev
```

Abra **http://localhost:5173**.

- `npm ci` instala as versões exatas do `package-lock.json`. Só é preciso na primeira vez ou quando as dependências mudarem.
- As chamadas para `/api` vão ao backend em `http://localhost:8080` pelo proxy do Vite, sem o prefixo. Por exemplo, `/api/usuarios` chega ao backend como `/usuarios`. O proxy fica em `web/vite.config.ts`.
- Os campos de data e hora (agendar visita, aprovar reagendamento e cadastrar estudo) são nativos do navegador e aparecem no idioma configurado nele. Se aparecerem como mm/dd/aaaa ou com AM/PM, confira o idioma do navegador (no Chrome: `chrome://settings/languages`). As datas exibidas pelo sistema já são sempre dd/mm/aaaa.

### Dados reais ou simulados

O login e os usuários sempre usam o backend. Estudos, protocolo, recrutamento e acompanhamento podem usar dados simulados ou a API, conforme quatro variáveis do `web/.env`:

| Variável                  | Telas                                                                                                         |
| ------------------------- | ------------------------------------------------------------------------------------------------------------- |
| `VITE_ESTUDOS_API`        | Lista e cadastro de estudos e mudança de estado                                                               |
| `VITE_PROTOCOLO_API`      | Critérios de inclusão e exclusão e visitas previstas com atividades                                           |
| `VITE_CANDIDATOS_API`     | Candidatos, elegibilidade, consentimento e inclusão                                                           |
| `VITE_ACOMPANHAMENTO_API` | Lista de participantes, agendamento, registro e correção de visitas, resultados, histórico e retirada         |

Cada uma aceita dois valores:

| Valor               | Comportamento                                                                      |
| ------------------- | ---------------------------------------------------------------------------------- |
| `simulado` (padrão) | Dados fictícios em memória, que voltam ao estado inicial ao recarregar a página.  |
| `real`              | Dados vindos do backend e gravados no banco.                                       |

Para trocar, copie `web/.env.example` para `web/.env`, ajuste os valores e **reinicie o `npm run dev`**: o Vite só lê o `.env` ao iniciar.

No modo `real`, a web só chama as rotas de acompanhamento que o backend já oferece. Uma parte que ainda não existe no backend fica oculta, e a tela mostra um aviso no lugar dela. Isso evita que a web chame uma rota inexistente e caia no acesso negado. O que fica disponível em cada modo é definido por `recursosAcompanhamento`, em `web/src/api/acompanhamento.ts`. Quando o backend entregar uma rota nova, basta ligar a chave correspondente nesse arquivo.

Combinações mais usadas:

- **Tudo `simulado`:** mostra os exemplos fictícios de cada tela, inclusive um estudo em Recrutamento com candidatos em todas as etapas. O mesmo estudo tem dois participantes incluídos, com visitas em várias situações e um pedido de reagendamento e um de retirada feitos pelo aplicativo.
- **Tudo `real`:** usa só o backend; o que for cadastrado continua lá depois de recarregar.
- **`VITE_ESTUDOS_API=real` com os outros `simulado`:** o protocolo, os candidatos e o acompanhamento simulados começam vazios, para não misturar dados fictícios com estudos reais de mesmo id.

## Testar o acompanhamento (Sprint 3)

O roteiro abaixo usa o modo simulado: deixe as quatro variáveis como `simulado` (ou sem o `web/.env`). O login usa as contas fictícias do backend. Os dados simulados voltam ao estado inicial ao recarregar a página.

O estudo "Acompanhamento de hábitos" (id 3) está em Recrutamento e tem dois participantes incluídos, Maria Souza e João Pereira. As visitas deles estão em várias situações:

| Participante | Visita                     | Data e hora          | Situação  | Observação                                                                   |
| ------------ | -------------------------- | -------------------- | --------- | ---------------------------------------------------------------------------- |
| Maria Souza  | Visita inicial             | 30/10/2026 às 09:00  | Realizada | Já tem resultado registrado.                                                 |
| Maria Souza  | Visita de acompanhamento   | 06/11/2026 às 09:00  | Ausente   | Motivo: "Participante não compareceu."                                       |
| Maria Souza  | Visita de acompanhamento   | 11/11/2026 às 09:00  | Realizada | Ainda sem resultados.                                                        |
| Maria Souza  | Visita de acompanhamento   | 16/11/2026 às 09:00  | Agendada  | Data já passada: aceita Realizada e Ausente.                                 |
| Maria Souza  | Visita final               | 10/12/2026 às 09:00  | Agendada  | Data futura: entre os registros, aceita só o cancelamento. Tem pedido de reagendamento pendente. |
| João Pereira | Visita inicial             | 05/11/2026 às 09:00  | Realizada | Sem resultados.                                                              |
| João Pereira | Visita de acompanhamento   | 08/12/2026 às 09:00  | Agendada  | É cancelada quando a retirada pedida por ele for concluída.                  |

Os dois participantes também fizeram pedidos pelo aplicativo, que o coordenador responde na tela "Pedidos" (Sprint 4):

| Pedido        | Participante | Detalhes                                                                                     | Pedido em            |
| ------------- | ------------ | -------------------------------------------------------------------------------------------- | -------------------- |
| Reagendamento | Maria Souza  | "Visita final" de 10/12/2026 às 09:00 para 12/12/2026 às 14:00. Motivo: "Consulta médica no mesmo horário (fictício)." | 28/11/2026 às 10:30  |
| Retirada      | João Pereira | Motivo: "Mudança de cidade (fictício)."                                                      | 29/11/2026 às 11:00  |

As visitas realizadas e as ausentes só podem ser registradas a partir do dia agendado, no fuso de Recife. Por isso, os botões de cada visita dependem da data do dia do teste.

### Coordenador

Entre com `coordenador@clinicalstudypb.test` e a senha `Demo@123`.

1. No menu "Estudos", clique em "Acompanhamento de hábitos". A tela de recrutamento do estudo abre.
2. Clique em "Participantes incluídos". Confira a lista: Maria Souza e João Pereira aparecem com a situação "Ativo" e as ações "Ver histórico", "Gerenciar visitas" e "Retirar". No topo, o botão "Pedidos" mostra 2, a quantidade de pedidos pendentes.
3. Clique em "Gerenciar visitas". Na tela "Agendamento de visitas", escolha a "Visita inicial", uma data entre hoje e 20/12/2026 e uma hora. Clique em "Salvar visita". A notificação confirma o agendamento, e a visita aparece em "Visitas agendadas" como "Agendada". Na mesma lista, a "Visita final" mostra "Presença confirmada em 05/12/2026 às 14:30", porque a participante confirmou presença pelo aplicativo (dado fictício). A confirmação só aparece enquanto a visita está agendada e some quando a visita é reagendada para outra data.
4. Agende de novo a "Visita inicial". O campo da visita mostra "Já existe um agendamento pendente para essa visita.", porque só pode haver uma visita agendada para cada visita prevista.
5. Na "Visita de acompanhamento" de 16/11/2026, clique em "Ausente" e confirme em "Registrar ausência". O motivo é opcional. A visita passa a "Ausente".
6. Na "Visita final", clique em "Cancelar visita" e confirme sem preencher o motivo. O diálogo mostra "Informe o motivo do cancelamento.". Preencha o motivo e confirme de novo. A visita passa a "Cancelada".
7. Na visita de 16/11/2026, agora "Ausente", clique em "Corrigir". Escolha "Realizada", preencha a "Justificativa da correção (obrigatória)" e clique em "Salvar correção". A notificação informa a correção, e a visita passa a "Realizada".
8. Volte à lista e clique em "Ver histórico". A tela "Histórico do participante" mostra as visitas em ordem cronológica, com a situação, quem registrou, os resultados e as correções. A correção do passo 7 aparece em "Correções". As visitas em que a participante confirmou presença mostram também "Presença confirmada", com a data e a hora da confirmação, qualquer que seja a situação da visita.
9. Na visita de 16/11/2026, clique em "Registrar resultados". Na tela "Resultados da visita", preencha a avaliação e clique em "Salvar resultados". A web volta ao histórico, já com o resultado.
10. Pela trilha, volte a "Participantes" e clique em "Gerenciar visitas". Na visita de 16/11/2026, o botão "Corrigir" sumiu e aparece "Correção bloqueada: a visita já tem resultados registrados.".
11. Volte à lista e clique em "Retirar" na linha de Maria Souza. No diálogo "Retirar do estudo?", preencha o "Motivo da retirada (obrigatório)" e clique em "Retirar participante". Maria Souza passa a "Retirado", sem as ações "Gerenciar visitas" e "Retirar". A visita ainda agendada é cancelada com o motivo "Retirada do participante", e a retirada aparece no histórico. O pedido de reagendamento dela, se ainda estiver pendente, é cancelado, e o número do botão "Pedidos" diminui.

A retirada também pode ser feita pelo botão "Retirar do estudo", na tela do histórico.

### Pedidos do estudo (Sprint 4)

Para responder ao pedido de reagendamento, faça este roteiro antes do passo 11 ou recarregue a página para voltar aos dados iniciais. Ele usa a mesma conta de coordenador.

1. Na lista de participantes incluídos, clique em "Pedidos". A tela "Pedidos do estudo" abre com duas seções, "Reagendamento" e "Retirada", e cada uma mostra o pedido da tabela acima. As datas aparecem no formato dd/mm/aaaa, em 24 horas, no horário de Recife.
2. Em "Reagendamento", clique em "Recusar" e depois em "Recusar" no diálogo, sem preencher a justificativa. O diálogo mostra "Informe a justificativa da recusa.". O contador vai até 500 caracteres. Clique em "Cancelar" para fechar sem recusar.
3. Clique em "Aprovar". O diálogo abre com a data e a hora desejadas pelo participante (12/12/2026 às 14:00), que podem ser alteradas. Troque a data para um dia anterior a hoje e clique em "Aprovar": o campo mostra "A data da visita não pode ser anterior a hoje.". Uma data depois de 20/12/2026 mostra o aviso do período do estudo.
4. Volte para uma data válida, entre hoje e 20/12/2026, e clique em "Aprovar". A notificação confirma a nova data, e a seção "Reagendamento" mostra "Nenhum pedido pendente". Em "Gerenciar visitas" de Maria Souza, a "Visita final" continua uma só, já com a nova data.
5. Em "Retirada", clique em "Concluir retirada". O diálogo mostra as mesmas consequências da retirada direta e o motivo informado por João Pereira. Clique em "Concluir retirada". A notificação confirma a conclusão, e a seção mostra "Nenhum pedido pendente".
6. Pela trilha, volte a "Participantes". João Pereira aparece como "Retirado", a visita de 08/12/2026 foi cancelada com o motivo "Retirada do participante", e o botão "Pedidos" fica sem número.

Se o pedido já tiver sido respondido em outra aba (ou, no modo real, por outra pessoa), o diálogo mostra "O pedido já foi respondido ou cancelado." e, ao fechar, a lista é recarregada sem ele.

### Pesquisador

Entre com `pesquisador@clinicalstudypb.test` e a senha `Demo@123`.

1. Em "Meus estudos", clique em "Acompanhamento de hábitos". Na tela do estudo, clique em "Participantes incluídos", abaixo do título.
2. A lista mostra o aviso "Somente consulta. O agendamento de visitas é feito pelo coordenador do estudo.". A única ação é "Ver histórico", e o histórico também é só para consulta.
3. Abra o endereço `http://localhost:5173/estudos/3/participacoes/1/visitas`. A web mostra a tela "Acesso negado", porque o agendamento é exclusivo do coordenador.
4. Na lista de participantes, o botão "Pedidos" não aparece. O endereço `http://localhost:5173/estudos/3/pedidos` também mostra "Acesso negado", porque só o coordenador responde aos pedidos.

## Testes e cobertura

Dentro de `web/`:

```bash
npm test                # testes com Vitest
npm run lint            # ESLint
npm run build           # verificação de tipos e build de produção
npm run test:coverage   # testes com cobertura (Istanbul)
```

O `npm run test:coverage` mostra a tabela no terminal e gera o relatório em **`web/coverage/index.html`**. Abra esse arquivo no navegador para ver as linhas cobertas de cada arquivo. A pasta `coverage/` não vai para o Git.

Os testes não precisam do backend nem do banco: as chamadas à API são simuladas, e os testes usam sempre os serviços simulados, seja qual for o `web/.env`.

## Problemas comuns

| Sintoma                                                                   | Causa                                                           | Solução                                                                                                                                                                                     |
| ------------------------------------------------------------------------- | --------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| A web mostra só "Não foi possível verificar sua sessão. Tente novamente." | O backend está parado ou não conecta ao banco.                  | Suba o banco e o backend. Confira: `curl -i -H "Accept: application/json" http://localhost:5173/api/auth/sessao` deve responder **401** (ninguém logado). Um **502** indica backend parado. |
| O que foi cadastrado some ao recarregar a página                          | A tela está usando dados simulados.                             | Coloque a variável correspondente como `real` no `web/.env` e reinicie o `npm run dev`.                                                                                                     |
| No modo real, alguma parte do acompanhamento aparece oculta, com aviso    | O backend ainda não oferece essa rota.                          | Teste o fluxo completo com `VITE_ACOMPANHAMENTO_API=simulado` e reinicie o `npm run dev`.                                                                                                   |
| Mudei o `web/.env` e nada mudou                                           | O Vite só lê o `.env` ao iniciar.                               | Pare o `npm run dev` (`Ctrl+C`) e rode de novo.                                                                                                                                             |
| O backend não sobe: "url attribute is not specified"                      | As variáveis `SPRING_DATASOURCE_*` não foram definidas no terminal. | Defina as variáveis da seção "Backend" no mesmo terminal, ou use a opção A (Docker).                                                                                                        |
| A porta 5173 está ocupada                                                 | A web do Docker (perfil `web`) está rodando.                    | Rode `docker compose --profile web stop web` antes do `npm run dev`.                                                                                                                        |
| `Cannot find module` ao rodar a web ou os testes                          | Dependências não instaladas, ou comando fora de `web/`.         | Entre em `web/` e rode `npm ci`.                                                                                                                                                            |
| `npm ci` falha com `EPERM` no Windows                                     | O `npm run dev` está aberto e trava arquivos de `node_modules`. | Pare o `npm run dev` (`Ctrl+C`) e rode `npm ci` de novo.                                                                                                                                    |

No PowerShell, use `curl.exe` no lugar de `curl`.

## Evidências da Release 1

As capturas foram feitas com o banco PostgreSQL e o backend locais, usando contas e dados fictícios. Os arquivos estão em [`releases/release1/evidencias/web/`](../../releases/release1/evidencias/web/), e o resumo da entrega fica em [`releases/release1/README.md`](../../releases/release1/README.md).

## Sprint 1: acesso e usuários (RF01 a RF03)

As capturas da Sprint 1 foram feitas antes da migração de dados fictícios, com contas criadas manualmente (Ana Administradora e Paula Pesquisadora).

### Sucesso

#### 1. Login do administrador

![Início do administrador após o login](../../releases/release1/evidencias/web/01-login-sucesso-admin.png)

**Mostra:** a tela inicial da Ana Administradora logo após o login, com "Olá, Ana", o menu "Usuários" e os atalhos "Cadastrar usuário" e "Gerenciar usuários".
**Comprova:** RF02 (login com e-mail e senha) e RF03 (o administrador vê o menu de usuários).

#### 2. Início do pesquisador

![Início da pesquisadora](../../releases/release1/evidencias/web/02-inicio-pesquisador.png)

**Mostra:** a tela inicial da Paula Pesquisadora, com o menu "Meus estudos" e sem o menu "Usuários".
**Comprova:** RF03. O menu e os atalhos mudam conforme o perfil.

#### 3. Lista de usuários

![Lista de usuários](../../releases/release1/evidencias/web/03-usuarios-lista.png)

**Mostra:** a lista com nome, e-mail, perfil e situação; a busca; as abas Todos, Ativos e Inativos com contagem; e o filtro por perfil.
**Comprova:** RF01 (listagem). Contas ativas e inativas aparecem juntas, porque não há exclusão física (D01).

#### 4. Usuário cadastrado

![Usuário cadastrado com sucesso](../../releases/release1/evidencias/web/04-usuario-cadastrado.png)

**Mostra:** a notificação "Usuário cadastrado com sucesso." e a nova conta destacada na lista, já como "Ativo".
**Comprova:** RF01. O cadastro gera uma conta que começa ativa.

#### 5. Edição de usuário

![Edição de usuário](../../releases/release1/evidencias/web/05-usuario-edicao.png)

**Mostra:** o formulário com nome, e-mail e perfil. A senha não aparece, e a situação indica "Para desativar, use a ação na lista."
**Comprova:** RF01 (edição). A senha não é alterada nesta tela.

#### 6. Confirmação para desativar

![Confirmação para desativar uma conta](../../releases/release1/evidencias/web/06-usuario-desativar.png)

**Mostra:** o diálogo "Desativar …?", que explica que novos logins são bloqueados, as sessões abertas são encerradas, os registros são preservados e a conta pode ser reativada.
**Comprova:** D01 e a regra 5.3. Desativar não exclui a conta e bloqueia o acesso.

#### 7. Confirmação para reativar

![Confirmação para reativar uma conta](../../releases/release1/evidencias/web/07-usuario-reativar.png)

**Mostra:** o diálogo "Reativar …?" de uma conta inativa: a pessoa entra com o mesmo e-mail e senha, o perfil e os vínculos continuam iguais e nenhuma conta nova é criada.
**Comprova:** D01 e a regra 5.3. Reativar não duplica o e-mail.

#### 8. Menu da conta

![Menu da conta com a opção Sair](../../releases/release1/evidencias/web/08-logout-menu-conta.png)

**Mostra:** o menu da conta aberto na barra, com nome, e-mail e a opção "Sair".
**Comprova:** RF02. O logout está disponível em todas as telas internas.

#### 9. Logout com sessão encerrada no servidor

![Login após o logout, com as requisições no DevTools](../../releases/release1/evidencias/web/09-logout-sessao-encerrada.png)

**Mostra:** a tela de login depois do Sair. No DevTools aparecem `GET /auth/csrf`, `POST /auth/login` (200), as consultas `GET /auth/sessao` (200), um novo `GET /auth/csrf` e **`POST /auth/logout` com 204**.
**Comprova:** RF02. O logout encerra a sessão no servidor, e não só na tela. Também mostra a proteção CSRF: o token é buscado antes do login e do logout, que são alterações.

### Erro e proteção

#### 10. Credenciais inválidas

![Login com credenciais inválidas](../../releases/release1/evidencias/web/10-credenciais-invalidas.png)

**Mostra:** a mensagem "E-mail ou senha inválidos. Confira os dados e tente novamente." O campo de senha é limpo.
**Comprova:** RF02. A mensagem é genérica e não revela se o e-mail existe.

#### 11. Cadastro com campos vazios

![Cadastro com campos vazios](../../releases/release1/evidencias/web/11-cadastro-campos-vazios.png)

**Mostra:** a faixa "Não foi possível salvar. Confira os campos destacados." e o erro de cada campo: nome, e-mail, senha com pelo menos 8 caracteres e perfil.
**Comprova:** RF01. Nome, e-mail, senha inicial e perfil são obrigatórios: a web valida antes de enviar, e o backend valida de novo. A exceção é o mínimo de 8 caracteres da senha, que por enquanto só a web confere (pendência registrada para o backend).

#### 12. E-mail já cadastrado

![Cadastro com e-mail duplicado](../../releases/release1/evidencias/web/12-email-duplicado.png)

**Mostra:** a mensagem "Já existe um usuário cadastrado com este e-mail." no campo e-mail. O e-mail usado é o de uma conta **inativa**.
**Comprova:** RF01. O e-mail é único, inclusive entre contas desativadas (resposta 409 `EMAIL_JA_CADASTRADO`).

#### 13. Último administrador ativo

![Último administrador ativo protegido](../../releases/release1/evidencias/web/13-ultimo-administrador.png)

**Mostra:** o botão de desativar da única administradora ativa está desabilitado, com a dica "O último administrador ativo não pode ser desativado." A mesma nota aparece no rodapé da lista.
**Comprova:** a regra 5.3. O sistema nunca fica sem um administrador ativo. O backend também recusa a operação (`ULTIMO_ADMINISTRADOR`).

#### 14. Acesso negado por perfil

![Acesso negado](../../releases/release1/evidencias/web/14-acesso-negado.png)

**Mostra:** a tela "Acesso negado" (Erro 403) para a administradora, ao abrir uma página de outro perfil, com o botão "Voltar ao início".
**Comprova:** RF03. Cada rota exige um perfil. O backend também responde 403 (`ACESSO_NEGADO`) quando o perfil não tem permissão.

#### 15. Sessão expirada

![Sessão expirada](../../releases/release1/evidencias/web/15-sessao-expirada.png)

**Mostra:** a tela de login com o aviso "Sua sessão expirou. Entre novamente."
**Comprova:** RF02. Quando o backend responde 401 com alguém logado (sessão expirada, cookie apagado ou conta desativada), a web encerra a sessão na tela, avisa e, depois do novo login, volta à página de origem.

#### 16. Página não encontrada

![Página não encontrada](../../releases/release1/evidencias/web/16-pagina-nao-encontrada.png)

**Mostra:** a tela "Página não encontrada" (Erro 404) com a barra da pesquisadora e o botão "Voltar ao início".
**Comprova:** endereços inexistentes têm uma resposta clara, sem perder a sessão.

### Testes e cobertura da Sprint 1

#### 17. Testes

![Resultado do npm test](../../releases/release1/evidencias/web/17-testes.png)

**Mostra:** o fim da execução do `npm test`: **12 arquivos e 146 testes passando**. Aparecem os grupos de sessão, revalidação, sair, estudos e usuários.
**Comprova:** os componentes de login e de usuários têm testes automatizados (Vitest e Testing Library).

#### 18. Cobertura

![Relatório de cobertura com Istanbul](../../releases/release1/evidencias/web/18-cobertura.png)

**Mostra:** a tabela do `npm run test:coverage`, gerada pelo Istanbul, ao fim da Sprint 1.
**Comprova:** a cobertura da web, prevista no kickoff:

| Escopo                                      | Linhas cobertas |
| ------------------------------------------- | --------------- |
| Toda a web (`src`)                          | **98,23%**      |
| Login (`src/pages/login`)                   | 100%            |
| Usuários (`src/pages/usuarios`)             | 99,6%           |
| Serviço de usuários (`src/api/usuarios.ts`) | 100%            |
| Autenticação (`src/autenticacao`)           | 94,73%          |

Dois arquivos aparecem em vermelho, e isso é esperado:

- **`App.tsx` (0%):** só junta o provedor de autenticação e as rotas. Os testes usam essas duas partes diretamente, cada uma com o seu cenário. Assim, este arquivo não é carregado nos testes.
- **`api/estudos.ts` (33%, na Sprint 1):** o serviço real de estudos ainda não era exercitado. Na Sprint 2, ele passou a ter testes próprios.

## Sprint 2: configuração do estudo (RF05 a RF07)

As capturas usam o pesquisador `pesquisador@clinicalstudypb.test`, com `VITE_ESTUDOS_API` e `VITE_PROTOCOLO_API` em `real`. O estudo é aberto pelo título em "Meus estudos" (`/estudos/:id`), em uma tela com as abas Resumo, Critérios e Visitas.

### Sucesso

#### 19. Critérios cadastrados

![Critérios de inclusão e exclusão cadastrados](../../releases/release1/evidencias/web/19-rf05-criterios-sucesso.png)

**Mostra:** a aba Critérios com três critérios de inclusão e dois de exclusão, cada um com as ações de editar e remover. A opção "Este estudo não possui critérios de exclusão" fica desativada, com a explicação "Para marcar esta opção, remova os critérios de exclusão cadastrados."
**Comprova:** RF05. Os critérios pertencem ao estudo, e a declaração de ausência de exclusões não convive com exclusões cadastradas.

#### 21. Visitas previstas e atividades

![Visitas previstas com atividades](../../releases/release1/evidencias/web/21-rf06-visitas-sucesso.png)

**Mostra:** a aba Visitas com três visitas em ordem ("1 · Visita Inicial", "2 · Acompanhamento da semana 6" e "3 · Visita final"), cada uma com as suas atividades e as ações de editar, remover e adicionar atividade.
**Comprova:** RF06. Cada visita prevista tem ordem própria e atividades vinculadas.

#### 24. Confirmação para iniciar o recrutamento

![Confirmação para iniciar o recrutamento](../../releases/release1/evidencias/web/24-rf07-estado-confirmacao.png)

**Mostra:** o diálogo "Iniciar o recrutamento?", que explica que o protocolo fica somente para consulta, que não é possível voltar ao planejamento e que o coordenador passa a cadastrar, avaliar e incluir candidatos.
**Comprova:** RF07. A mudança de estado é confirmada e explica a consequência antes de acontecer.

#### 25. Recrutamento iniciado

![Estudo em Recrutamento](../../releases/release1/evidencias/web/25-rf07-estado-sucesso.png)

**Mostra:** a notificação "Recrutamento iniciado.", a etiqueta "Recrutamento" e as ações seguintes ("Iniciar execução" e "Encerrar estudo"). Na aba Visitas, o aviso informa que o protocolo ficou só para consulta, sem os botões de alteração.
**Comprova:** RF07. A transição Planejamento → Recrutamento foi gravada no backend, e o protocolo deixa de ser alterável.

### Erro e validação

#### 20. Critério sem descrição

![Critério sem descrição](../../releases/release1/evidencias/web/20-rf05-criterios-erro.png)

**Mostra:** o formulário "Novo critério de inclusão" com o campo destacado e a mensagem "Descreva o critério."
**Comprova:** RF05. A descrição é obrigatória: a web valida antes de enviar, e o backend valida de novo.

#### 22. Ordem de visita duplicada

![Ordem de visita duplicada](../../releases/release1/evidencias/web/22-rf06-visitas-erro.png)

**Mostra:** o formulário "Nova visita" com a ordem 1, já usada pela "Visita Inicial", e a mensagem "Já existe uma visita prevista com essa ordem." no campo da ordem.
**Comprova:** RF06. A ordem é única no protocolo. A mensagem vem do backend (`ORDEM_VISITA_DUPLICADA`) e aparece no campo correspondente.

#### 23. Recrutamento bloqueado por pendências

![Iniciar recrutamento bloqueado](../../releases/release1/evidencias/web/23-rf07-estado-erro.png)

**Mostra:** o botão "Iniciar recrutamento" desativado, com a explicação do que falta, e o quadro "Para iniciar o recrutamento" na aba Resumo, com duas pendências: visitas com pelo menos uma atividade cada e coordenador atribuído.
**Comprova:** RF07. A web orienta e bloqueia a transição enquanto os requisitos não são cumpridos; o backend confere as mesmas condições.

### Testes e cobertura da Release 1

#### 26. Testes

![Resultado do npm test](../../releases/release1/evidencias/web/26-rf05-07-testes.png)

**Mostra:** o fim da execução do `npm test`: **28 arquivos e 414 testes passando**.
**Comprova:** as telas de critérios, visitas e estado do estudo, além das telas da Sprint 1 e do recrutamento, têm testes automatizados (Vitest e Testing Library).

#### 27. Cobertura

![Relatório de cobertura em HTML](../../releases/release1/evidencias/web/27-rf05-07-cobertura.png)

**Mostra:** o relatório em HTML do Istanbul (`web/coverage/index.html`), com o total e a cobertura de cada pasta.
**Comprova:** a cobertura da web ao fim da Release 1:

| Escopo                                        | Linhas cobertas |
| --------------------------------------------- | --------------- |
| Toda a web                                    | **99,23%**      |
| Configuração do estudo (`src/pages/protocolo`) | 99,19%          |
| Estudos (`src/pages/estudos`)                 | 100%            |
| Recrutamento (`src/pages/recrutamento`)       | 99,5%           |
| Serviços da API (`src/api`)                   | 99,76%          |

A única pasta em vermelho é `src`, por causa do `App.tsx`, explicado na evidência 18.

Para reproduzir, rode `npm test` e `npm run test:coverage` dentro de `web/`.

## Evidências da Sprint 3

As capturas do RF12, do RF13 e do pesquisador foram feitas com o serviço de acompanhamento simulado (`VITE_ACOMPANHAMENTO_API=simulado`), com o login pelo backend local e só dados fictícios. As do RF14, do RF15 e do RF16 usam a API real, como explicado na seção de cada um. Os arquivos estão em [`releases/release2/evidencias/web/`](../../releases/release2/evidencias/web/).

A barra superior mostra a conta do backend ("Coordenador Demo"). Já o histórico mostra "Carlos Coordenador" como responsável pelos registros, porque esse é o nome fixo do serviço simulado.

## RF12: lista e agendamento

### Sucesso

#### 1. Lista de participantes

![Lista de participantes do coordenador](../../releases/release2/evidencias/web/01-rf12-lista-participantes.png)

**Mostra:** a tela "Participantes incluídos" do coordenador, no estudo "Acompanhamento de hábitos". Maria Souza aparece com a data de inclusão, a situação "Ativo" e as ações "Ver histórico", "Agendar visitas" e "Retirar". O aviso informa que participantes retirados continuam na lista.
**Comprova:** RF12. O coordenador vinculado vê os participantes incluídos e chega ao agendamento a partir da lista.

#### 4. Visita agendada

![Visita agendada com sucesso](../../releases/release2/evidencias/web/04-rf12-agendamento-sucesso.png)

**Mostra:** a notificação "Visita de acompanhamento agendada para 23/11/2026 às 10:00." Na lista, as visitas anteriores da mesma visita prevista já estão como "Ausente", "Realizada" e "Cancelada".
**Comprova:** RF12. Depois de uma situação final, a mesma visita prevista pode ser agendada de novo. A visita nova aparece na lista da evidência 7.

#### 6. Visita reagendada

![Visita reagendada](../../releases/release2/evidencias/web/06-rf12-reagendamento-sucesso.png)

**Mostra:** a notificação "Visita final reagendada para 11/12/2026 às 09:00."
**Comprova:** RF12. Reagendar altera a data de uma visita agendada, sem criar outra visita. A nova data aparece na lista da evidência 7.

### Erro e validação

#### 2. Agendamento com campos vazios

![Agendamento com campos vazios](../../releases/release2/evidencias/web/02-rf12-agendamento-erro-campos-vazios.png)

**Mostra:** o formulário "Agendar visita" enviado vazio, com os erros "Selecione a visita prevista.", "Informe a data da visita." e "Informe a hora da visita.".
**Comprova:** RF12. Visita prevista, data e hora são obrigatórias, e a web valida antes de enviar.

#### 3. Data anterior a hoje

![Agendamento com data anterior a hoje](../../releases/release2/evidencias/web/03-rf12-agendamento-erro-data.png)

**Mostra:** a data 07/11/2026 no campo destacado, com a mensagem "A data da visita não pode ser anterior a hoje.".
**Comprova:** RF12. A data não pode ser anterior a hoje, no fuso de Recife.

#### 5. Visita prevista já agendada

![Agendamento duplicado](../../releases/release2/evidencias/web/05-rf12-agendamento-erro-duplicado.png)

**Mostra:** a "Visita final" escolhida de novo, com a mensagem "Já existe um agendamento pendente para essa visita." no campo da visita.
**Comprova:** RF12. Só pode haver uma visita agendada para cada visita prevista da participação (`VISITA_JA_AGENDADA`).

## RF13: registro e correção

### Sucesso

#### 7. Ações conforme a situação e a data

![Ações de cada visita agendada](../../releases/release2/evidencias/web/07-rf13-acoes-por-data.png)

**Mostra:** a lista "Visitas agendadas" completa. As visitas futuras (23/11/2026 e 11/12/2026), ainda agendadas, têm só "Reagendar" e "Cancelar visita". As visitas já registradas têm só "Corrigir". A "Visita inicial", que tem resultado, mostra "Correção bloqueada: a visita já tem resultados registrados.".
**Comprova:** RF13. "Realizada" e "Ausente" só aparecem a partir do dia agendado, e uma visita registrada não volta a ficar agendada. Também mostra a correção bloqueada quando a visita tem resultados (RF14), no lugar do botão "Corrigir". A visita de 16/11/2026, ainda agendada e com data passada, aparece no rodapé da evidência 2 com "Realizada", "Ausente" e "Cancelar visita".

#### 9. Visita cancelada

![Visita cancelada com motivo](../../releases/release2/evidencias/web/09-rf13-cancelamento-sucesso.png)

**Mostra:** a notificação "Visita de acompanhamento registrada como cancelada." e a visita de 23/11/2026 como "Cancelada", com o motivo "Unidade de atendimento indisponível".
**Comprova:** RF13. O cancelamento é aceito a qualquer momento, com motivo, e o motivo aparece na lista. A visita fica sem ações, porque uma visita cancelada antes do dia agendado ainda não tem para onde ser corrigida.

#### 10. Correção de cancelada para ausente

![Correção de cancelada para ausente](../../releases/release2/evidencias/web/10-rf13-correcao-cancelada-ausente.png)

**Mostra:** a notificação "Correção registrada: Visita de acompanhamento passou de cancelada para ausente." A visita de 16/11/2026 aparece como "Ausente".
**Comprova:** RF13. Uma situação final pode ser trocada por outra. O motivo do cancelamento sai da visita, mas fica guardado na correção, como mostra a evidência 13.

#### 12. Correção de ausente para realizada

![Correção registrada](../../releases/release2/evidencias/web/12-rf13-correcao-sucesso.png)

**Mostra:** a notificação "Correção registrada: Visita de acompanhamento passou de ausente para realizada." e a visita de 16/11/2026 como "Realizada".
**Comprova:** RF13. A correção troca a situação sem mudar a data agendada.

#### 13. Histórico com correções

![Histórico com as correções da visita](../../releases/release2/evidencias/web/13-rf13-historico-correcao.png)

**Mostra:** a tela "Histórico do participante", rolada até as últimas visitas. A visita de 16/11/2026 aparece como "Realizada", com quem registrou e quando, e a seção "Correções" lista as duas trocas (de Cancelada para Ausente e de Ausente para Realizada), cada uma com autor, data e justificativa. Abaixo aparecem a visita cancelada, com o motivo, e a "Visita final", agendada.
**Comprova:** RF13 e RF15. As correções não apagam o registro anterior, e o histórico mostra as visitas em ordem cronológica.

### Erro e validação

#### 8. Cancelamento sem motivo

![Cancelamento sem motivo](../../releases/release2/evidencias/web/08-rf13-cancelamento-erro-motivo.png)

**Mostra:** o diálogo "Cancelar a visita?" da visita de 23/11/2026, com as consequências do cancelamento e a mensagem "Informe o motivo do cancelamento." abaixo do campo vazio.
**Comprova:** RF13. O motivo é obrigatório no cancelamento.

#### 11. Correção sem justificativa

![Correção sem justificativa](../../releases/release2/evidencias/web/11-rf13-correcao-erro-justificativa.png)

**Mostra:** o diálogo "Corrigir a situação da visita?" da visita de 16/11/2026, registrada como ausente, com a nova situação "Realizada" e a mensagem "Informe a justificativa da correção.".
**Comprova:** RF13. Toda correção exige justificativa.

## Pesquisador

#### 15. Lista somente para consulta

![Lista de participantes do pesquisador](../../releases/release2/evidencias/web/15-rf12-pesquisador-somente-consulta.png)

**Mostra:** a tela "Participantes incluídos" do pesquisador, no estudo "Acompanhamento de hábitos", com o aviso "Somente consulta. O agendamento de visitas é feito pelo coordenador do estudo.". A única ação é "Ver histórico".
**Comprova:** RF12 e RF15. O pesquisador responsável consulta a lista e o histórico, mas não agenda, não registra visitas e não retira participantes.

## RF14: resultados das avaliações

Estas capturas usam a **API real**, como as do RF16, mais abaixo: as rotas `GET /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}` e `GET`, `POST` e `PUT` de `.../resultados` vieram nos PRs #52 e #59, e o histórico no PR #54. O estudo é o mesmo "Atividade física (teste 3390)". A participante fictícia "Carla Dias" foi incluída pelo fluxo real (elegibilidade, consentimento e inclusão) em 21/11/2026. A "Visita inicial" dela foi registrada como ausente e corrigida para realizada, e a segunda visita ficou agendada para 03/12/2026.

### Sucesso

#### 24. Histórico com a ação Registrar resultados

![Histórico com o botão Registrar resultados](../../releases/release2/evidencias/web/24-rf14-historico-registrar-resultados.png)

**Mostra:** o histórico de Carla Dias visto pelo coordenador. A "Visita inicial" aparece como "Realizada", com a correção de Ausente para Realizada, o texto "Nenhum resultado registrado" e o botão "Registrar resultados". A segunda visita aparece como "Agendada" para 03/12/2026.
**Comprova:** RF14. O coordenador chega aos resultados a partir da visita realizada, no histórico.

#### 25. Formulário de resultados

![Formulário de resultados da visita](../../releases/release2/evidencias/web/25-rf14-resultados-formulario.png)

**Mostra:** a tela "Resultados da visita", com o aviso "Dados fictícios: não registre informações reais de saúde dos participantes." e um campo para a atividade "Aplicar questionário.", com o contador em 0/1000.
**Comprova:** RF14. A web monta um campo para cada atividade prevista da visita, a partir do protocolo, e lembra que os dados são fictícios.

#### 27. Resultados salvos

![Resultados salvos](../../releases/release2/evidencias/web/27-rf14-resultados-sucesso.png)

**Mostra:** a volta ao histórico com a notificação "Resultados da Visita inicial salvos.". A visita realizada passa a mostrar o resultado registrado e o botão "Editar resultados".
**Comprova:** RF14. O backend grava o resultado (`POST`, 201), e o histórico mostra o resultado junto da visita.

#### 28. Edição do resultado

![Edição do resultado salvo](../../releases/release2/evidencias/web/28-rf14-resultados-edicao.png)

**Mostra:** o formulário reaberto com o texto salvo, alterado para "4 caminhadas", e a linha "Registrado por Usuário nº 3 em 21/11/2026 às 09:13.".
**Comprova:** RF14. O resultado salvo pode ser editado (`PUT`), e a tela mostra quem registrou e quando.
**Nota:** a resposta dos resultados traz só o id de quem registrou (`registradoPorId`), sem o nome. Por isso a tela mostra "Usuário nº 3" no lugar do nome do coordenador.

### Erro e bloqueio

#### 26. Texto acima de 1.000 caracteres

![Resultado com texto longo](../../releases/release2/evidencias/web/26-rf14-resultados-erro-texto-longo.png)

**Mostra:** o campo com 1019/1000 caracteres, destacado, e a mensagem "O resultado pode ter até 1000 caracteres.".
**Comprova:** RF14. O texto do resultado tem de 1 a 1.000 caracteres, e a web valida antes de enviar.

#### 29. Visita não realizada

![Resultados bloqueados em visita não realizada](../../releases/release2/evidencias/web/29-rf14-resultados-visita-nao-realizada.png)

**Mostra:** a tela de resultados aberta para a visita de 03/12/2026, ainda agendada, com o aviso "Visita não realizada", a explicação "Só é possível registrar resultados em visita realizada. Esta visita está como agendada." e o botão "Voltar ao histórico".
**Comprova:** RF14. Só a visita realizada recebe resultados (`RESULTADO_INVALIDO` no backend), e a web não mostra o formulário nos outros casos.

## RF15: histórico

Estas capturas usam a **API real**, com a conta do pesquisador (`pesquisador@clinicalstudypb.test`) e a mesma participante "Carla Dias", depois da retirada pelo histórico (evidência 33, na seção RF16).

#### 30. Histórico visto pelo pesquisador

![Histórico do participante visto pelo pesquisador](../../releases/release2/evidencias/web/30-rf15-historico-pesquisador.png)

**Mostra:** o histórico de Carla Dias com o aviso "Somente consulta. Os resultados das avaliações são fictícios.". Aparecem a visita realizada, com o resultado e a correção, a visita cancelada com o motivo "Retirada do participante" e o item "Retirada do estudo". Não há botões de registro, de resultados nem de retirada.
**Comprova:** RF15. O pesquisador responsável consulta o histórico completo, em ordem cronológica, sem poder alterar nada.

#### 31. Participante não encontrado

![Histórico de participante inexistente](../../releases/release2/evidencias/web/31-rf15-historico-nao-encontrado.png)

**Mostra:** o endereço `/estudos/5/participacoes/999/historico` aberto pelo pesquisador, com a mensagem "Participante não encontrado".
**Comprova:** RF15. Uma participação que não existe ou não é do estudo volta 404 (`RECURSO_NAO_ENCONTRADO`), e a web mostra o erro sem expor dados.

## RF16: retirada do participante

Estas capturas usam a **API real**: banco e backend no Docker ([guia Docker](execucao-docker.md)) e as quatro variáveis do `web/.env` como `real`. A rota `POST /estudos/{estudoId}/participacoes/{participacaoId}/retirada` veio no PR #48. O estudo é "Atividade física (teste 3390)", em Recrutamento, com o "Participante Demo" incluído pelo recrutamento.

A retirada não pode ser desfeita: depois da evidência 22, o "Participante Demo" fica retirado no banco local. Para repetir, recrie o banco do Docker ou inclua outro participante pelo recrutamento.

### Sucesso

#### 18. Lista com a ação Retirar

![Lista de participantes com a ação Retirar](../../releases/release2/evidencias/web/18-rf16-retirada-lista-participantes.png)

**Mostra:** a tela "Participantes incluídos" do coordenador, com o "Participante Demo" na situação "Ativo" e as ações "Agendar visitas" e "Retirar".
**Comprova:** RF16. O coordenador vinculado chega à retirada a partir da lista, no modo real.

#### 19. Diálogo de confirmação

![Diálogo de confirmação da retirada](../../releases/release2/evidencias/web/19-rf16-retirada-dialogo-confirmacao.png)

**Mostra:** o diálogo "Retirar do estudo?". Ele avisa que a retirada não pode ser desfeita, que as visitas ainda agendadas serão canceladas e que não será mais possível agendar visitas nem lançar resultados. Também informa que as visitas realizadas, os resultados e o histórico continuam disponíveis, e que a conta do participante e os outros estudos dele não são afetados.
**Comprova:** RF16. O coordenador vê as consequências antes de confirmar.

#### 21. Motivo preenchido

![Motivo da retirada preenchido](../../releases/release2/evidencias/web/21-rf16-retirada-motivo-preenchido.png)

**Mostra:** o campo "Motivo da retirada (obrigatório)" preenchido, com o contador de caracteres (até 500).
**Comprova:** RF16. O motivo fica registrado no histórico, no limite de 500 caracteres do backend.

#### 22. Retirada registrada

![Retirada registrada](../../releases/release2/evidencias/web/22-rf16-retirada-sucesso.png)

**Mostra:** a notificação "Retirada de Participante Demo registrada." e o participante na situação "Retirado", sem ações. O aviso informa que participantes retirados continuam na lista, mas não recebem novos agendamentos.
**Comprova:** RF16. O backend registra a retirada, e o participante continua na lista.

### Erro e bloqueio

#### 20. Retirada sem motivo

![Retirada sem motivo](../../releases/release2/evidencias/web/20-rf16-retirada-erro-motivo-obrigatorio.png)

**Mostra:** o diálogo confirmado com o motivo vazio. O campo fica destacado com a mensagem "Informe o motivo da retirada." e nada é enviado ao backend.
**Comprova:** RF16. O motivo é obrigatório.

#### 23. Agendamento bloqueado para o retirado

![Agendamento bloqueado para participante retirado](../../releases/release2/evidencias/web/23-rf16-retirada-agendamento-bloqueado.png)

**Mostra:** a tela "Agendamento de visitas" do "Participante Demo", já "Retirado", com o aviso "O participante foi retirado do estudo: não é possível agendar, reagendar nem registrar visitas." e sem o formulário de agendamento. O segundo aviso indica que a lista de visitas agendadas depende do histórico, que a web ainda não usa no modo real.
**Nota:** a captura é anterior ao PR #54. Desde então, o backend oferece o histórico, a web liga a chave `historico` no modo real, e a tela mostra a lista de visitas agendadas no lugar desse segundo aviso.
**Comprova:** RF16. Um participante retirado não recebe novos agendamentos nem registros de visita.

### Retirada pela tela do histórico

As evidências 32 e 33 usam a participante "Carla Dias", a mesma das seções RF14 e RF15. A evidência 30 foi capturada depois da 33.

#### 32. Diálogo aberto pelo histórico

![Diálogo de retirada aberto pelo histórico](../../releases/release2/evidencias/web/32-rf16-retirada-pelo-historico-dialogo.png)

**Mostra:** o diálogo "Retirar do estudo?" aberto pelo botão "Retirar do estudo" do histórico de Carla Dias, com o motivo preenchido e o aviso de que a visita agendada será cancelada.
**Comprova:** RF16. A retirada também é feita a partir do histórico, com as mesmas consequências e o mesmo motivo obrigatório.

#### 33. Retirada registrada pelo histórico

![Retirada registrada pelo histórico](../../releases/release2/evidencias/web/33-rf16-retirada-pelo-historico-sucesso.png)

**Mostra:** a notificação "Retirada de Carla Dias registrada.", a participante como "Retirado" e a visita de 03/12/2026 como "Cancelada", com o motivo "Retirada do participante". O histórico ganha o item da retirada, com o motivo, e mantém a visita realizada e os resultados.
**Comprova:** RF16. A retirada cancela só as visitas agendadas e preserva as visitas realizadas, os resultados e o histórico.

A retirada repetida (`PARTICIPACAO_JA_RETIRADA`) fica sem captura, porque a tela não mostra o botão para quem já foi retirado. O caso está nos testes automatizados.

## Testes e cobertura da Sprint 3

#### 16. Testes

![Resultado do npm run test](../../releases/release2/evidencias/web/16-rf12-13-testes.png)

**Mostra:** o fim da execução do `npm run test`: **42 arquivos e 642 testes passando**. Aparecem os testes do acompanhamento, como `agendamento`, `registroVisita`, `historico`, `resultados`, `retirada` e o serviço simulado.
**Comprova:** as regras e as telas do acompanhamento têm testes automatizados (Vitest e Testing Library).

#### 17. Cobertura

![Relatório de cobertura em HTML](../../releases/release2/evidencias/web/17-rf12-13-cobertura.png)

**Mostra:** o relatório em HTML do Istanbul (`web/coverage/index.html`), com o total e a cobertura de cada pasta.
**Comprova:** a cobertura da web ao fim da Sprint 3:

| Escopo                                          | Linhas cobertas |
| ----------------------------------------------- | --------------- |
| Toda a web                                      | **99,4%**       |
| Acompanhamento (`src/pages/acompanhamento`)     | 99,64%          |
| Configuração do estudo (`src/pages/protocolo`)  | 99,26%          |
| Estudos (`src/pages/estudos`)                   | 100%            |
| Recrutamento (`src/pages/recrutamento`)         | 99,5%           |
| Serviços da API (`src/api`)                     | 99,85%          |

A única pasta em vermelho é `src`, com 0%, por causa do `App.tsx`, explicado na evidência 18 da Release 1.

## Evidências da Sprint 4

As capturas foram feitas no modo simulado, com as quatro variáveis `VITE_*_API=simulado`, o login pelo backend local e só dados fictícios. Elas seguem os roteiros "Coordenador", "Pedidos do estudo (Sprint 4)" e "Pesquisador" da seção [Testar o acompanhamento (Sprint 3)](#testar-o-acompanhamento-sprint-3), no estudo "Acompanhamento de hábitos", com Maria Souza e João Pereira. Os arquivos estão em [`releases/release2/evidencias/web/`](../../releases/release2/evidencias/web/).

Como na Sprint 3, a barra superior mostra a conta do backend ("Coordenador Demo"), e o histórico mostra "Carlos Coordenador", o nome fixo do serviço simulado. Os dados voltam ao estado inicial ao recarregar a página, por isso a recusa (evidência 46) foi capturada com os dados iniciais, e não depois da aprovação.

## RF19: confirmação de presença e reagendamento

### Sucesso

#### 34. Presença confirmada na lista de visitas

![Presença confirmada na lista de visitas agendadas](../../releases/release2/evidencias/web/34-rf19-presenca-confirmada-lista.png)

**Mostra:** a tela "Agendamento de visitas" de Maria Souza. Em "Visitas agendadas", a "Visita final" de 10/12/2026 às 09:00, ainda "Agendada", mostra abaixo da data "Presença confirmada em 05/12/2026 às 14:30". As outras visitas, sem confirmação, não mostram a linha.
**Comprova:** RF19. A confirmação de presença feita pelo participante no aplicativo aparece para o coordenador junto da visita agendada, no horário de Recife.

#### 35. Presença confirmada no histórico

![Presença confirmada no histórico do participante](../../releases/release2/evidencias/web/35-rf19-presenca-confirmada-historico.png)

**Mostra:** a tela "Histórico do participante" de Maria Souza, rolada até as visitas. A "Visita inicial", "Realizada", mostra "Presença confirmada" em 29/10/2026 às 15:00, ao lado do registro e dos resultados. A "Visita final", "Agendada", mostra "Presença confirmada" em 05/12/2026 às 14:30. As visitas sem confirmação não mostram o campo.
**Comprova:** RF19. O histórico mostra a confirmação de presença qualquer que seja a situação da visita, e só quando o participante confirmou.

#### 36. Lista com o botão Pedidos

![Lista de participantes com o botão Pedidos](../../releases/release2/evidencias/web/36-rf19-rf20-lista-botao-pedidos.png)

**Mostra:** a tela "Participantes incluídos" do coordenador, com Maria Souza e João Pereira "Ativo" e as ações "Ver histórico", "Gerenciar visitas" e "Retirar". No topo, o botão "Pedidos" mostra o número 2.
**Comprova:** RF19 e RF20. O coordenador vê na lista quantos pedidos dos participantes estão pendentes e chega à tela de pedidos a partir dela.

#### 37. Pedidos do estudo

![Tela Pedidos do estudo](../../releases/release2/evidencias/web/37-rf19-rf20-pedidos-do-estudo.png)

**Mostra:** a tela "Pedidos do estudo", com o aviso "Pedidos feitos pelos participantes no aplicativo. Datas e horas no horário de Recife.". A seção "Reagendamento" traz o pedido de Maria Souza para a "Visita final", com a data atual (10/12/2026 às 09:00), a data desejada (12/12/2026 às 14:00), o motivo, a data do pedido e os botões "Aprovar" e "Recusar". A seção "Retirada" traz o pedido de João Pereira, com o motivo "Mudança de cidade (fictício).", a data do pedido e o botão "Concluir retirada". Cada seção indica "1 pedido pendente".
**Comprova:** RF19 e RF20. O coordenador vê os pedidos pendentes separados por tipo, com os dados de que precisa para responder.

#### 39. Diálogo de aprovação

![Diálogo de aprovação do reagendamento](../../releases/release2/evidencias/web/39-rf19-aprovacao-dialogo.png)

**Mostra:** o diálogo "Aprovar o reagendamento?" da "Visita final" de Maria Souza. Ele avisa que a visita muda para a data aprovada sem criar outra visita, que o participante precisa confirmar a presença de novo e que o pedido é encerrado. Os campos "Data" e "Hora" já vêm com a data desejada pelo participante, 12/12/2026 às 14:00.
**Comprova:** RF19. O coordenador vê as consequências antes de aprovar e pode manter ou alterar a data pedida.

#### 41. Reagendamento aprovado

![Reagendamento aprovado](../../releases/release2/evidencias/web/41-rf19-aprovacao-sucesso.png)

**Mostra:** a notificação "Reagendamento de Maria Souza aprovado: Visita final em 12/12/2026 às 14:00.". A seção "Reagendamento" passa a mostrar "Nenhum pedido pendente", e o pedido de retirada continua na sua seção.
**Comprova:** RF19. A aprovação encerra o pedido, que sai da lista de pendentes.

#### 42. Visita reagendada

![Visita final com a nova data](../../releases/release2/evidencias/web/42-rf19-visita-reagendada.png)

**Mostra:** a tela "Agendamento de visitas" de Maria Souza depois da aprovação. A "Visita final" continua uma só, "Agendada", agora em 12/12/2026 às 14:00, e sem a linha "Presença confirmada" que aparecia na evidência 34.
**Comprova:** RF19. A aprovação muda a data da mesma visita, sem criar outra, e a confirmação de presença anterior deixa de valer para o novo horário.

#### 46. Reagendamento recusado

![Reagendamento recusado](../../releases/release2/evidencias/web/46-rf19-recusa-sucesso.png)

**Mostra:** a notificação "Pedido de reagendamento de Maria Souza recusado.". A seção "Reagendamento" mostra "Nenhum pedido pendente", e o pedido de retirada de João Pereira continua pendente.
**Comprova:** RF19. A recusa com justificativa encerra o pedido sem mudar a data da visita.

### Erro e validação

#### 38. Recusa sem justificativa

![Recusa sem justificativa](../../releases/release2/evidencias/web/38-rf19-recusa-erro-justificativa.png)

**Mostra:** o diálogo "Recusar o reagendamento?", com o resumo do pedido ("Maria Souza pediu para mudar a Visita final para 12/12/2026 às 14:00.") e as consequências: a visita continua na data atual, o participante vê a justificativa no aplicativo e pode fazer um novo pedido, e o pedido é encerrado. O campo "Justificativa da recusa (obrigatória)" está vazio e destacado, com a mensagem "Informe a justificativa da recusa." e o contador em 0/500.
**Comprova:** RF19. A justificativa é obrigatória na recusa, com até 500 caracteres, e a web valida antes de enviar.

#### 40. Aprovação com data anterior a hoje

![Aprovação com data anterior a hoje](../../releases/release2/evidencias/web/40-rf19-aprovacao-erro-data-passada.png)

**Mostra:** o diálogo de aprovação com a data trocada para 01/12/2026. O campo fica destacado com a mensagem "A data da visita não pode ser anterior a hoje.".
**Comprova:** RF19. A data aprovada segue as mesmas regras do agendamento (RF12): não pode ser anterior a hoje, no fuso de Recife.

## RF20: retirada pedida pelo participante

#### 43. Diálogo de conclusão da retirada

![Diálogo de conclusão da retirada](../../releases/release2/evidencias/web/43-rf20-conclusao-dialogo.png)

**Mostra:** o diálogo "Concluir a retirada?", com "João Pereira pediu para deixar o estudo e deixa de participar dele.". Ele lista as mesmas consequências da retirada direta (RF16): a retirada não pode ser desfeita, as visitas ainda agendadas serão canceladas, não será mais possível agendar visitas nem lançar resultados, e as visitas realizadas, os resultados, o histórico, a conta e os outros estudos do participante são preservados. Abaixo aparece o "Motivo informado pelo participante": "Mudança de cidade (fictício).".
**Comprova:** RF20. O coordenador vê as consequências e o motivo do participante antes de concluir a retirada.

#### 44. Retirada concluída

![Retirada concluída](../../releases/release2/evidencias/web/44-rf20-conclusao-sucesso.png)

**Mostra:** a notificação "Retirada de João Pereira concluída.". As seções "Reagendamento" e "Retirada" mostram "Nenhum pedido pendente".
**Comprova:** RF20. A conclusão encerra o pedido de retirada, que sai da lista de pendentes.

#### 45. Participante retirado na lista

![Participante retirado na lista](../../releases/release2/evidencias/web/45-rf20-participante-retirado.png)

**Mostra:** a tela "Participantes incluídos" depois da conclusão. João Pereira aparece como "Retirado", só com a ação "Ver histórico". Maria Souza continua "Ativo", e o botão "Pedidos" fica sem número.
**Comprova:** RF20. A conclusão do pedido faz a mesma retirada do RF16: o participante continua na lista, mas sem agendamento nem nova retirada.

## Pesquisador

#### 47. Pedidos negados ao pesquisador

![Acesso negado ao pesquisador](../../releases/release2/evidencias/web/47-rf19-rf20-pesquisador-acesso-negado.png)

**Mostra:** a tela "Acesso negado" (Erro 403) com a conta "Pesquisador Demo", com a mensagem "Seu perfil não tem permissão para acessar esta página." e o botão "Voltar ao início". A captura segue o passo 4 do roteiro do pesquisador, com o endereço `/estudos/3/pedidos`, que não aparece na imagem.
**Comprova:** RF19 e RF20. Só o coordenador responde aos pedidos dos participantes. O pesquisador não vê o botão "Pedidos" e não abre a tela pelo endereço.

## Evidências do painel e do relatório (Sprint 4)

Diferente das evidências 34 a 47, estas capturas usam a **API real**. O banco e o backend rodaram no Docker (`docker compose up -d --build`), e a web com `npm run dev` e as cinco variáveis `VITE_*_API=real`, incluindo `VITE_PAINEL_API=real`. Entramos com as contas de demonstração do [guia do Docker](execucao-docker.md).

O estudo fictício "Qualidade do sono em idosos" (id 9 no banco local) foi preparado pela API, no mesmo caminho do E2E:

- o pesquisador cadastrou o estudo com o "Coordenador Demo", um critério de inclusão e duas visitas previstas, e abriu o recrutamento;
- o coordenador cadastrou cinco candidatos e incluiu três deles (Maria Souza, João Pereira e Lúcia Ramos). Os outros dois ficaram sem inclusão: Pedro Nunes, inelegível, e Rita Gomes, sem avaliação;
- Maria e João tiveram a visita inicial registrada como realizada e a visita de acompanhamento agendada;
- Lúcia foi retirada do estudo.

Os valores esperados no painel são **5 candidatos, 3 incluídos, 2 ativos, 1 retirado, 2 visitas realizadas e 2 pendentes**.

## RF21 e RF22: painel de indicadores e relatório

### Sucesso

#### 66. Painel do pesquisador

![Painel de indicadores do pesquisador](../../releases/release2/evidencias/web/66-rf21-painel-pesquisador.png)

**Mostra:** a tela "Painel de indicadores" com a conta "Pesquisador Demo" e o estudo "Qualidade do sono em idosos" escolhido, em Recrutamento, de 07/12/2026 a 05/06/2027. Em "Recrutamento": 5 candidatos cadastrados, 3 participantes incluídos ("3 de 20 vagas preenchidas"), 2 ativos e 1 retirado. Em "Visitas": 2 realizadas e 2 pendentes. No topo, os botões "Atualizar" e "Baixar relatório (PDF)".
**Comprova:** RF21. O pesquisador responsável vê as contagens do estudo vindas do backend (`GET /estudos/9/indicadores`). "Participantes incluídos" mantém Lúcia Ramos, retirada depois da inclusão, como explica o aviso no fim da tela.

#### 67. Painel do coordenador

![Painel de indicadores do coordenador](../../releases/release2/evidencias/web/67-rf21-painel-coordenador.png)

**Mostra:** o mesmo painel com a conta "Coordenador Demo", com o menu do coordenador ("Estudos" em vez de "Meus estudos") e as mesmas seis contagens.
**Comprova:** RF21. O coordenador vinculado ao estudo também consulta o painel e vê os mesmos números do pesquisador.

#### 68. Relatório baixado

![Notificação de relatório baixado](../../releases/release2/evidencias/web/68-rf22-relatorio-baixado.png)

**Mostra:** o painel do pesquisador depois do clique em "Baixar relatório (PDF)", com a notificação "Relatório baixado: relatorio-estudo-9.pdf." no canto superior direito.
**Comprova:** RF22. A web pede o PDF ao backend (`GET /estudos/9/relatorio`), salva o arquivo com o nome enviado pelo servidor e avisa o usuário.

#### 69. PDF do relatório

![Relatório em PDF aberto no navegador](../../releases/release2/evidencias/web/69-rf22-relatorio-pdf.png)

**Mostra:** o arquivo `relatorio-estudo-9.pdf` aberto no Edge. O título é "ClinicalStudyPB - Relatório do estudo", seguido do identificador 9, do título do estudo, do estado "Recrutamento" e da data de geração em UTC. Abaixo vêm as seções "Recrutamento e participantes" (5, 3, 2 e 1) e "Situação das visitas" (2 realizadas e 2 pendentes).
**Comprova:** RF22. O relatório traz as mesmas contagens do painel, só com dados agregados, sem nomes nem e-mails dos participantes.

### Erro e acesso negado

#### 70. Estudo não encontrado

![Painel com estudo não encontrado](../../releases/release2/evidencias/web/70-rf21-estudo-nao-encontrado.png)

**Mostra:** o painel do pesquisador aberto pelo endereço `/painel?estudo=999`, que não aparece na imagem. A lista mostra "Escolha um estudo", e o cartão diz "Estudo não encontrado" e "O estudo não existe ou não está vinculado a você. Escolha outro estudo na lista." Não aparecem contagens nem o botão do relatório.
**Comprova:** RF21. Um estudo inexistente ou fora do vínculo do usuário não mostra dados. O backend responde 404, e a web orienta a escolher outro estudo.

#### 71. Administrador sem acesso ao painel

![Acesso negado ao administrador](../../releases/release2/evidencias/web/71-rf21-rf22-administrador-acesso-negado.png)

**Mostra:** a tela "Acesso negado" (Erro 403) com a conta "Administrador Demo", depois de abrir `/painel` pelo endereço. O menu do administrador tem só "Início" e "Usuários", sem o item Painel.
**Comprova:** RF21 e RF22. O painel e o relatório são só do pesquisador e do coordenador. O administrador não vê o item no menu e não abre a tela pelo endereço.

#### 72. Participante sem acesso ao painel

![Acesso negado ao participante](../../releases/release2/evidencias/web/72-rf21-rf22-participante-acesso-negado.png)

**Mostra:** a mesma tela "Acesso negado" (Erro 403) com a conta "Participante Demo", depois de abrir `/painel`. O menu do participante tem só "Início".
**Comprova:** RF21 e RF22. O participante também não consulta o painel nem o relatório pela web.

## Testes e cobertura da Sprint 4

#### 48. Testes

![Resultado do npm test](../../releases/release2/evidencias/web/48-sprint4-testes.png)

**Mostra:** o fim da execução do `npm test -- --run`: **51 arquivos e 757 testes passando**. Aparecem os testes novos da Sprint 4, como a tela de pedidos (`PedidosEstudo`: recusa e conclusão da retirada), `pedidos`, `pedidosSimulado`, `salvarArquivo` e `pdfSimples`.
**Comprova:** as telas e as regras dos pedidos, da confirmação de presença, do painel e do relatório têm testes automatizados (Vitest e Testing Library).

#### 49. Cobertura

![Relatório de cobertura em HTML](../../releases/release2/evidencias/web/49-sprint4-cobertura.png)

**Mostra:** o relatório em HTML do Istanbul (`web/coverage/index.html`), com o total e a cobertura de cada pasta, incluindo a nova pasta `src/pages/painel`.
**Comprova:** a cobertura da web ao fim da Sprint 4:

| Escopo                                          | Linhas cobertas |
| ----------------------------------------------- | --------------- |
| Toda a web                                      | **99,49%**      |
| Acompanhamento (`src/pages/acompanhamento`)     | 99,72%          |
| Painel e relatório (`src/pages/painel`)         | 100%            |
| Configuração do estudo (`src/pages/protocolo`)  | 99,26%          |
| Estudos (`src/pages/estudos`)                   | 100%            |
| Recrutamento (`src/pages/recrutamento`)         | 99,5%           |
| Serviços da API (`src/api`)                     | 99,88%          |

A única pasta em vermelho continua sendo `src`, com 0%, por causa do `App.tsx`, explicado na evidência 18 da Release 1.

## Evidências da troca de senha e do aviso de nome

Estas capturas usam a **API real**: o banco e o backend rodaram no Docker (`docker compose up -d --build`), e a web com `npm run dev` e as cinco variáveis `VITE_*_API=real`. Só há dados fictícios. A conta "Coordenador Fictício" foi criada pelo administrador na tela de usuários. Para o aviso de nome, os candidatos e as contas de participante, também fictícios, foram cadastrados no "Estudo de teste de inclusão", em Recrutamento. A feature complementa o RF01, o RF02 e o RF11, conforme as seções 9.2 e 9.3 da [modelagem da troca de senha e dos vínculos da conta](../modelagem/feat-mudanca-senha.md).

### Primeiro acesso com troca obrigatória (RF01 e RF02)

#### 50. Cadastro da conta nova

![Cadastro da conta Coordenador Fictício](../../releases/release2/evidencias/web/50-rf01-cadastro-conta-nova.png)

**Mostra:** a tela "Novo usuário" com a conta "Administrador Demo". O formulário está preenchido com o nome "Coordenador Fictício", o e-mail `ficticio@clinicalstudypb.test`, a senha inicial oculta e o perfil "Coordenador", antes do clique em "Salvar usuário".
**Comprova:** RF01. O administrador cria a conta com uma senha inicial, que deve ser passada à pessoa por um canal seguro.

#### 51. Conta criada

![Conta Coordenador Fictício na lista de usuários](../../releases/release2/evidencias/web/51-rf01-conta-criada.png)

**Mostra:** a lista "Usuários" com a notificação "Usuário cadastrado com sucesso." e a linha de "Coordenador Fictício" destacada, com o perfil Coordenador e a situação "Ativo". As abas mostram 5 contas, todas ativas.
**Comprova:** RF01. A conta nova já fica ativa. No backend, ela nasce com a troca de senha pendente (`deveTrocarSenha = true`).

#### 52. Troca obrigatória no primeiro acesso

![Tela de troca obrigatória da senha](../../releases/release2/evidencias/web/52-rf02-primeiro-acesso-troca-obrigatoria.png)

**Mostra:** a tela "Alterar senha" centralizada, logo depois do primeiro login de "Coordenador Fictício", com o subtítulo "Defina uma senha pessoal para continuar." e o aviso "Sua senha inicial foi criada pelo administrador. Para usar o sistema, troque-a por uma senha que só você conheça.". Os campos são "Senha atual", "Nova senha" (com a dica "Pelo menos 8 caracteres, diferente da senha atual.") e "Confirmar nova senha", e o único botão é "Salvar nova senha". A barra superior tem só a marca e a conta, sem o menu principal.
**Comprova:** RF02. Enquanto a troca estiver pendente, a web leva qualquer rota para `/conta/senha`. O bloqueio de verdade fica no backend, que responde 403 `TROCA_SENHA_OBRIGATORIA` às outras rotas.

#### 53. Menu restrito no primeiro acesso

![Menu da conta só com Sair](../../releases/release2/evidencias/web/53-rf02-primeiro-acesso-menu-restrito.png)

**Mostra:** a mesma tela com o menu da conta aberto: o nome "Coordenador Fictício", o e-mail `ficticio@clinicalstudypb.test` e só a opção "Sair".
**Comprova:** RF02. Com a troca pendente, a pessoa só pode trocar a senha ou sair. Não há "Alterar senha" no menu nem links para outras telas.

#### 54. Erros de validação

![Troca com nova senha curta e confirmação diferente](../../releases/release2/evidencias/web/54-rf02-troca-erros-validacao.png)

**Mostra:** o alerta "Não foi possível alterar a senha. Confira os campos destacados.", com "Nova senha" destacada e a mensagem "A nova senha deve ter pelo menos 8 caracteres." e "Confirmar nova senha" destacada com "A confirmação não é igual à nova senha.".
**Comprova:** RF02. A web valida o tamanho mínimo e a confirmação antes de enviar. A confirmação é conferida só na tela e não vai para a API.

#### 55. Senha atual incorreta

![Troca com senha atual incorreta](../../releases/release2/evidencias/web/55-rf02-troca-senha-atual-incorreta.png)

**Mostra:** o mesmo alerta da tela, agora com o campo "Senha atual" destacado e a mensagem "A senha atual está incorreta.". Os campos da nova senha e da confirmação não têm erro.
**Comprova:** RF02. O backend responde 400 `SENHA_ATUAL_INCORRETA`, e a web mostra o erro no campo certo, sem encerrar a sessão.

#### 56. Nova senha igual à atual

![Troca com nova senha igual à atual](../../releases/release2/evidencias/web/56-rf02-troca-nova-igual-atual.png)

**Mostra:** o alerta da tela e o campo "Nova senha" destacado com a mensagem "A nova senha deve ser diferente da senha atual.".
**Comprova:** RF02. A nova senha precisa ser diferente da atual. A web confere antes de enviar, e o backend também recusa com `SENHA_NOVA_IGUAL_ATUAL`.

#### 57. Troca concluída

![Página inicial depois da troca](../../releases/release2/evidencias/web/57-rf02-troca-sucesso.png)

**Mostra:** a página inicial "Olá, Coordenador" com a notificação "Senha alterada.". A barra passa a mostrar o menu do coordenador ("Início", "Estudos" e "Painel") e as "Ações rápidas" "Ver estudos" e "Ver painel de indicadores".
**Comprova:** RF02. A troca grava a nova senha, encerra a pendência e libera as telas na mesma sessão, sem novo login.

#### 58. Login com a nova senha

![Página inicial depois de entrar com a nova senha](../../releases/release2/evidencias/web/58-rf02-login-nova-senha.png)

**Mostra:** a mesma página inicial de "Coordenador Fictício", sem notificação, depois de sair e entrar de novo com a nova senha. O menu completo aparece direto.
**Comprova:** RF02. Depois da troca, a conta entra normalmente, sem pedir a troca de novo.

### Troca voluntária (RF02)

#### 59. Menu com Alterar senha

![Menu da conta com Alterar senha](../../releases/release2/evidencias/web/59-rf02-menu-alterar-senha.png)

**Mostra:** a página inicial com a conta "Coordenador Demo", que não tem troca pendente, e o menu da conta aberto com o e-mail `coordenador@clinicalstudypb.test` e as opções "Alterar senha" e "Sair".
**Comprova:** RF02. Sem pendência, qualquer perfil pode trocar a própria senha pelo menu da conta.

#### 60. Tela de troca voluntária

![Tela de troca voluntária da senha](../../releases/release2/evidencias/web/60-rf02-troca-voluntaria.png)

**Mostra:** a tela "Alterar senha" no modo voluntário, alinhada às outras telas internas: trilha "Início > Alterar senha", o menu principal do coordenador, o subtítulo "Informe a senha atual e escolha uma nova senha." e os mesmos três campos, com os botões "Cancelar" e "Salvar nova senha". Não aparece o aviso do primeiro acesso.
**Comprova:** RF02. A troca voluntária usa as mesmas regras da obrigatória, mas a pessoa pode desistir e continuar navegando.

### E-mail de conta com participação (RF01)

#### 61. Troca de e-mail recusada

![Edição de usuário com EMAIL_COM_VINCULOS](../../releases/release2/evidencias/web/61-rf01-email-com-vinculos.png)

**Mostra:** a tela "Editar usuário" com a conta "Administrador Demo". O e-mail do "Participante Demo" foi trocado para `participantedemo@clinicalstudypb.test`, e, depois de "Salvar alterações", o formulário mostra "Não é possível alterar o e-mail de uma conta com participação em estudo.". Os dados digitados continuam no formulário.
**Comprova:** RF01. O backend recusa com 400 `EMAIL_COM_VINCULOS` a troca de e-mail de um participante que já tem participação em estudo, porque o e-mail liga a conta ao candidato na inclusão. Nome e perfil continuam editáveis.

### Aviso de nome divergente na inclusão (RF11)

#### 64. Nome da conta diferente do candidato

![Inclusão com aviso de nome divergente](../../releases/release2/evidencias/web/64-rf11-inclusao-aviso-nome-divergente.png)

**Mostra:** a tela "Incluir participante" da candidata "Ana Teste" (`ana.teste@exemplo.com`) no "Estudo de teste de inclusão", com a conta "Coordenador Demo". A conta escolhida é "Ana Lima • ana.teste@exemplo.com", e abaixo aparece o aviso "O nome da conta (Ana Lima) é diferente do nome do candidato (Ana Teste). Confira se é a mesma pessoa antes de incluir.". Em "Condições para inclusão", as seis condições estão atendidas ("Tudo certo"), e o botão "Incluir participante" continua habilitado.
**Comprova:** RF11. A conta ainda precisa ter o mesmo e-mail do candidato. Quando os nomes diferem, a web só avisa o coordenador, sem bloquear a inclusão.

#### 65. Nomes iguais sem aviso

![Inclusão sem aviso de nome](../../releases/release2/evidencias/web/65-rf11-inclusao-nome-sem-aviso.png)

**Mostra:** a mesma tela para o candidato "Bruno Costa" (`bruno.teste@exemplo.com`), com a conta "bruno cóstá • bruno.teste@exemplo.com". Não aparece aviso de nome, e as seis condições estão atendidas.
**Comprova:** RF11. A comparação dos nomes ignora maiúsculas, acentos e espaços, então nomes que só diferem nisso não geram aviso.

### Testes e cobertura

#### 62. Testes

![Resultado do npm test depois da troca de senha](../../releases/release2/evidencias/web/62-senha-testes.png)

**Mostra:** o fim da execução do `npm test -- --run`: **53 arquivos e 822 testes passando**. Na parte visível da lista aparecem arquivos que ganharam testes nesta feature, como `src/api/autenticacao.test.ts` (8 testes), `src/api/cliente.test.ts` (14) e `src/pages/recrutamento/inclusao.test.ts` (17).
**Comprova:** a troca de senha, o modo restrito da barra, o tratamento do `TROCA_SENHA_OBRIGATORIA`, a mensagem do `EMAIL_COM_VINCULOS` e o aviso de nome têm testes automatizados (Vitest e Testing Library). Os arquivos novos são `src/pages/conta/alterarSenha.test.tsx` e `src/components/BarraNavegacao.test.tsx`. A lista completa, com o número de testes de cada arquivo, está na seção 4.1 da [tabela de testes](../../releases/release2/evidencias/tabela-de-testes.md).

#### 63. Cobertura

![Relatório de cobertura em HTML depois da troca de senha](../../releases/release2/evidencias/web/63-senha-cobertura.png)

**Mostra:** o relatório em HTML do Istanbul (`web/coverage/index.html`), com o total e a cobertura de cada pasta, incluindo a nova pasta `src/pages/conta`.
**Comprova:** a cobertura da web depois da troca de senha e do aviso de nome:

| Escopo                                          | Linhas cobertas |
| ----------------------------------------------- | --------------- |
| Toda a web                                      | **99,53%**      |
| Troca de senha (`src/pages/conta`)              | 100%            |
| Autenticação (`src/autenticacao`)               | 96,11%          |
| Componentes, como a barra (`src/components`)    | 98,52%          |
| Rotas (`src/routes`)                            | 100%            |
| Usuários (`src/pages/usuarios`)                 | 99,56%          |
| Login (`src/pages/login`)                       | 100%            |
| Início e páginas de erro (`src/pages`)         | 100%            |
| Acompanhamento (`src/pages/acompanhamento`)     | 99,72%          |
| Painel e relatório (`src/pages/painel`)         | 100%            |
| Configuração do estudo (`src/pages/protocolo`)  | 99,26%          |
| Estudos (`src/pages/estudos`)                   | 100%            |
| Recrutamento (`src/pages/recrutamento`)         | 99,5%           |
| Serviços da API (`src/api`)                     | 99,88%          |

A única pasta em vermelho continua sendo `src`, com 0%, por causa do `App.tsx`, explicado na evidência 18 da Release 1.

## Testes E2E (Playwright)

Os testes E2E abrem o navegador, entram como coordenador e percorrem, com o backend real, o agendamento e o registro de visitas (`acompanhamento.e2e.ts`) e os pedidos do participante e o painel de indicadores (`pedidos-painel.e2e.ts`). Os dados são fictícios e criados pela própria suíte, então ela pode rodar várias vezes. As contas novas passam pela troca de senha do primeiro acesso (`PUT /auth/senha`) antes do login, como exige o backend.

1. Na raiz do projeto, suba o banco e o backend: `docker compose up -d --build`. Confirme `http://localhost:8080/auth/csrf` com `200`.
2. Por padrão, a suíte usa `admin@example.test`. Com o banco de demonstração, defina `E2E_ADMIN_EMAIL=admin@clinicalstudypb.test` e `E2E_ADMIN_SENHA=Demo@123` antes de rodar.
3. Na pasta `web`, na primeira vez: `npm ci` e `npx playwright install chromium`.
4. Execute `npm run e2e`. O Vite sobe sozinho na porta 5173 com `VITE_*_API=real`, inclusive `VITE_PAINEL_API`, para o painel usar o backend. Espera-se **8 testes passando**.
5. Os prints dos cenários ficam em `web/test-results/capturas/` e o relatório HTML em `web/playwright-report/` (`npx playwright show-report`). As duas pastas são ignoradas pelo Git.

Os E2E não rodam no GitHub Actions porque exigem o backend e o banco. Os testes do Vitest continuam sendo executados com `npm test`.
