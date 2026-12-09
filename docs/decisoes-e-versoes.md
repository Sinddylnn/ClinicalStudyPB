# Decisões e versões do projeto
 

## Origem das escolhas

O projeto exige aplicações web e mobile, uma API REST compartilhada, banco de dados,
controle de acesso por perfil, documentação OpenAPI/Swagger, testes e acompanhamento
no Azure DevOps. As regras específicas abaixo detalham esse escopo; não devem ser
apresentadas como se todos os seus detalhes estivessem expressos no enunciado.

| Decisão registrada no Kickoff | Consequência e situação no código |
|---|---|
| Backend Java/Spring Boot em uma aplicação, organizado por módulos | Sem microsserviços. A base e a autenticação já existem; os demais módulos evoluem nas suas tasks |
| Web React e app React Native usam a API; somente o backend acessa PostgreSQL | As interfaces enviam e recebem JSON; controllers usam DTOs, serviços aplicam regras e repositories acessam o banco |
| D01: administrador cria, lista, edita, desativa e reativa usuários; e-mail único, sem exclusão física | Entidade, restrições, endpoints de gestão e bloqueio de conta inativa implementados; contrato publicado no OpenAPI |
| D02: responsável pelo estudo é o pesquisador autenticado | Implementado no cadastro: o ID vem da sessão e não é escolhido no formulário |
| D03: estudo e protocolo são separados; protocolo antecede o recrutamento | Base de protocolo, critérios, visitas e atividades persistida. A mudança de estado consulta essa base; os endpoints de configuração seguem nas próximas tasks |
| D04: pesquisador vê seus estudos; coordenador vê os estudos em que foi vinculado; participante vê seus vínculos | `GET /estudos` filtra pelo responsável ou coordenador autenticado; sem vínculos retorna lista vazia. Os fluxos do participante continuam previstos para suas próximas tasks |
| D04 e detalhamento: pesquisador responsável atribui o coordenador; um por estudo e vários estudos por coordenador | Associação implementada em `Estudo`, opcional no cadastro e exigida ao abrir recrutamento. Estudos encerrados não permitem atribuição ou substituição |
| D05: Spring Security, sessão no servidor, 30 minutos sem uso, logout e BCrypt | Implementado com cookie HttpOnly, CSRF e CORS; fluxo local de autenticação e usuários conferido com PostgreSQL 17.11 em 23/10/2026 |
| D06: execução local, banco com Docker Compose, sem hospedagem paga | Compose disponível; não implica que o banco esteja instalado ou validado em toda máquina |
| D07: versões de referência fixadas no Kickoff | Conferir manifests e locks antes de integrar mudanças de dependências |
| D08: detalhar campos e respostas do cadastro | Autenticação, usuários, cadastro/listagem de estudos e atribuição de coordenador têm contrato publicado no OpenAPI |
| D09: coordenador registra avaliação, consentimento e inclusão; API verifica elegibilidade, aceite e vagas | Cadastro, avaliação, consentimento com histórico e inclusão implementados. O RF11 reconfere respostas, aceite, conta, duplicidade e limite na mesma transação |
| D10: coordenador registra visitas, avaliações e retirada e responde às solicitações do app | Previsto para acompanhamento; confirmação de presença não comprova comparecimento |
| D11: relatório filtrado por estudo e exportado em PDF | Implementado na RF22 (task #4062), com as contagens e permissões da RF21; sem exportação CSV |
| D12: registrar alterações e permitir consulta pelo administrador, sem editar/apagar o log pela interface | Auditoria permanece no backlog; não foi adicionada à task de autenticação, à publicação OpenAPI ou à task [4059](https://dev.azure.com/engsw2/TEAM3/_workitems/edit/4059), conforme combinado com a professora na Sprint 3 |
| D13: configurações por arquivos/variáveis; ações do participante limitadas aos fluxos previstos | Não adicionar questionários clínicos nem funcionalidades que não foram combinadas |

## Detalhes técnicos concretizados no backend

Estes detalhes implementam as decisões acima e permanecem sujeitos à revisão do PR:

- `Controller → Service → Repository → PostgreSQL`: o controller trata HTTP e DTOs;
  o serviço concentra regras; o repository usa JPA. Flyway aplica migrações, enquanto
  Hibernate valida a estrutura com `ddl-auto=validate`.
- JSON é o formato transmitido pela rede. DTO é a estrutura Java que representa
  esses dados dentro do backend. Entidades JPA não são o contrato público da API.
- Entidades existentes permanecem diretamente em `usuarios` e `estudos`, conforme
  o alinhamento da equipe; não é necessário movê-las para um subpacote `dominio`.
- Endpoints de autenticação usam `/auth`, sem prefixo `/api`. O cookie é
  `JSESSIONID`; o token vem de `GET /auth/csrf` e vai no cabeçalho `X-CSRF-TOKEN`.
- A origem web local padrão é `http://localhost:5173`; o backend usa
  `http://localhost:8080`. Execução compartilhada deve usar HTTPS e cookie Secure.
- O OpenAPI é servido pelo backend, com consulta pública por GET à documentação.
  Isso permite ler o contrato antes do login. Os endpoints de negócio conservam
  suas próprias permissões e proteção CSRF. Sessões com troca de senha pendente
  estão sujeitas ao bloqueio descrito na decisão de 02/12/2026.
- A gestão de usuários usa `/usuarios`, sem prefixo `/api`. POST cadastra; GET lista;
  PUT edita nome, e-mail e perfil; PATCH desativa ou reativa. Todas exigem administrador
  e as alterações exigem CSRF. Os DTOs de resposta não expõem senha ou hash.
- O código de gestão protege o último administrador ativo, rejeita senhas acima de
  72 bytes em UTF-8 e limita nome/e-mail a 255 caracteres. E-mail duplicado retorna
  409. São detalhes da implementação revisada, não novos requisitos atribuídos à professora.
- `POST /estudos` aceita `coordenadorId` opcional e cria o estudo em `PLANEJAMENTO`.
  O responsável vem da sessão. Datas iguais são aceitas; término anterior ao início
  retorna `400 DATA_INVALIDA`. Título tem até 150 caracteres, objetivo até 2000 e
  o limite de participantes deve ser um inteiro positivo.
- `GET /estudos` filtra por vínculo. `GET /estudos/coordenadores` oferece ao
  pesquisador somente ID e nome de coordenadores ativos para preencher a escolha.
  Não permite ao pesquisador acessar a listagem administrativa de usuários.
- `PUT /estudos/{id}/coordenador` atribui ou substitui o coordenador de um estudo
  próprio. Exige sessão de pesquisador, CSRF e ID de coordenador ativo; retorna `200`.
  Estudo inexistente ou de outro pesquisador retorna `404`. Não há operação de
  remoção do vínculo. Estudo encerrado retorna `400 ESTUDO_ENCERRADO`.
- Conta escolhida inexistente retorna `404`; conta inativa ou de outro perfil
  retorna `400 COORDENADOR_INVALIDO`. A resposta de estudo inclui `coordenadorId`,
  que pode ser `null`. Nenhum coordenador é escolhido automaticamente.
- A edição de usuários retorna `400 PERFIL_COM_VINCULOS` se a mudança de perfil
  tornar incompatível um vínculo como responsável ou coordenador. Nome continua
  editável; a edição de e-mail segue a restrição de participação da decisão de
  02/12/2026. A desativação preserva vínculos e impede o acesso da conta.
- A criação/atribuição de vínculos e a edição de perfil usam bloqueio das contas
  na transação para não aprovar decisões concorrentes incompatíveis.
- A V3 acrescenta a chave estrangeira `estudos.coordenador_id` e seu índice.
  V1 e V2 foram preservadas; estudos antigos ficam sem coordenador até a atribuição
  pelo responsável. Não é preciso apagar o banco nem criar uma entidade "Grupo".

As escolhas da publicação OpenAPI nesta task não alteram o Kickoff, não ampliam o
escopo funcional e não resolvem, sozinhas, as pendências de integração da task 3171.

## Mudanças de estado - 29/10/2026

`PATCH /estudos/{id}/estado` implementa as cinco transições do Kickoff, verificando
pesquisador responsável, protocolo, coordenador e inclusões no banco. O encerramento
antecipado exige justificativa de até 500 caracteres. Retornos, saltos, repetição e
reabertura são bloqueados. A resposta inclui o estado e a justificativa persistidos.

As migrações V5 e V6 acrescentam a justificativa e a base persistida necessária às
verificações, sem alterar V1 a V4. Essa base foi autorizada por Georis; os endpoints
de configuração e inclusão continuam nas respectivas tasks. Não há avaliação de
elegibilidade nem consentimento implementados por esta alteração.

Mudança de estado e atribuição de coordenador usam a mesma ordem de bloqueios:
contas e depois estudo. Os futuros serviços de protocolo e inclusão devem adotar
o mesmo bloqueio e conferir o estado antes da gravação. Visitas agendadas e
solicitações pertencem à Release 2 e deverão integrar a validação de encerramento
quando seus módulos existirem.

O contrato, as limitações e os comandos de teste estão em
[mudança de estado do estudo](modelagem/estados-estudo.md).

## Ajustes aprovados na revisão de integração - 26/10/2026

Estas definições foram confirmadas por Georis após a revisão da web. São decisões
da equipe que detalham o contrato; não são exigências novas atribuídas à professora.

| Decisão | Aplicação no projeto |
|---|---|
| Senha mínima de 8 caracteres para novas contas | Backend e web recusam senha curta ou formada apenas por espaços. O limite de 72 bytes do BCrypt permanece; o login de contas existentes não recebe a nova exigência |
| Não converter decimal em inteiro | JSON com `limiteParticipantes: 2.5` retorna 400, sem salvar. A configuração Jackson também protege os demais campos inteiros do JSON |
| Devolver o nome do responsável | `responsavelNome` acompanha `responsavelId` nas respostas de estudo, usando o nome atual do usuário |
| Cadastros mais recentes primeiro | `GET /estudos` usa ID decrescente, conservando os filtros de pesquisador/coordenador. A data prevista de início não participa da ordenação |
| Textos de validação consistentes | Campos obrigatórios e senha mínima usam os textos já adotados na web; a leitura de JSON incompatível mantém o erro geral `REQUISICAO_INVALIDA` |

A ordenação pelo ID representa a sequência de inclusão nesta entrega. Não substitui
uma data/hora de auditoria e não garante a ordem de conclusão de transações simultâneas.
Não foi criada uma coluna de data de cadastro, nem alterada qualquer migração existente.
As mudanças não exigem apagar o banco ou recriar o volume Docker.

## Execução local com Docker - 27/10/2026

A equipe passou a oferecer banco e backend como serviços básicos do Compose e a
web como profile opcional `web`. O profile `test` mantém o banco descartável.
O Expo continua fora do Docker, em outro terminal; não foi alterado o escopo mobile.

Os Dockerfiles usam Temurin **21.0.12.1+1** (JDK para construir e JRE para executar)
e Node **24.22.0**, preservando as versões acordadas. O backend é construído pelo
Maven Wrapper e seus testes; a web instala pelo lockfile com `npm ci` e usa Vite para
execução local. A atualização do código exige reconstrução com `--build`; não há
sincronização automática de arquivos nesta primeira configuração.

O Compose fornece as variáveis ao backend, usa `db:5432` internamente e direciona
o proxy da web a `backend:8080`. A API, a sessão, as permissões e as migrações não
foram alteradas. O volume existente do banco foi preservado. Os detalhes estão em
[execução com Docker](execucao/execucao-docker.md).

## Versões acordadas

Esta tabela reproduz a seção 2.1 do Kickoff. Ela indica o alvo aprovado, e não uma
certificação de que todos os computadores ou branches já usam o mesmo conjunto.

| Tecnologia | Versão acordada | Onde conferir |
|---|---|---|
| Java | Temurin JDK **21.0.12.1+1**, linha Java 21 | `java -version`, `javac -version` e SDK da IDE |
| Spring Boot | **4.1.1** | Parent do `backend/pom.xml` |
| Maven | **3.9.16** | Wrapper em `backend/.mvn/wrapper/maven-wrapper.properties` |
| OpenAPI e Swagger UI | **springdoc 3.1.1** | Propriedade `springdoc.version` no POM; inclui o starter `springdoc-openapi-starter-webmvc-ui` |
| Node.js | **24.22.0 LTS** | `node --version`, ambiente web/mobile e CI |
| React / React DOM | **19.2.3** | Manifest e lock da web; React DOM é usado na web |
| TypeScript | **6.0.3** | Manifests e locks das interfaces |
| Vite | **8.3.5** | Manifest e lock da web |
| Expo | **57.0.30 — SDK 57** | Manifest e lock do mobile |
| React Native | **0.86.3** | Manifest e lock do mobile |
| PostgreSQL | **17.11** | Imagem `postgres:17.11` no Compose |

O ambiente local de Georis utiliza Microsoft OpenJDK 21.0.12.1. Isso foi registrado
como diferença de distribuição em relação ao Temurin de referência; não foi feita
troca de JDK nesta task. O POM compila para Java 21.

Spring Security, Hibernate, Flyway, driver PostgreSQL e bibliotecas de teste recebem
versões do gerenciamento de dependências do Spring Boot. Não foi fixada uma versão
independente para cada uma no Kickoff. Para inspecionar as versões resolvidas:

```bash
cd backend
./mvnw dependency:tree
```

OpenAPI é a especificação e Swagger UI é a interface. **3.1.1**, na tabela, é a
versão da biblioteca **springdoc**, não a versão do projeto nem necessariamente
o número que aparece no campo `openapi` do JSON.

A revisão de 23/10 encontrou dependências diferentes na branch mobile
(Expo 58 / React Native 0.88 / React 19.3). Essa divergência segue pendente de
alinhamento; ela não muda automaticamente a stack aprovada. A conferência de
integração deve ser repetida quando essas branches forem atualizadas.

## Versão do nosso projeto

Usamos **dois números: release.evolução**. A primeira entrega da release 1 usa `1.0`.
O início da release 2 passa a `2.0`, e a evolução recomeça em zero. Não se incrementa
a versão a cada comentário, commit ou task.

| Local | Valor atual | Significado |
|---|---|---|
| POM | `2.0-SNAPSHOT` | Aplicação da release 2, evolução 0, ainda em desenvolvimento |
| OpenAPI, campo `info.version` | `2.0` | Versão do contrato da nossa API |
| Javadoc, tag `@version` | `2.0` para tipos criados ou alterados funcionalmente na Release 2; `1.0` para tipos sem mudança funcional desde a Release 1 | Versão documentada dos tipos |

Na Release 2, métodos introduzidos nas Sprints 3 e 4 usam `@since 2.0`;
métodos introduzidos até 09/11/2026 conservam `@since 1.0`. A autoria e a data
de criação dos tipos permanecem inalteradas. A data de corte corresponde à
entrega da Release 1 em 09/11/2026.

`SNAPSHOT` é um sufixo do Maven que permanece durante o desenvolvimento. Sua
remoção e a criação da tag `release2` e da GitHub Release ficam para o fechamento
da Release 2 pela equipe, nas tasks 4088 e 4089.

Registro histórico da Release 1: a revisão inicial registrou que classes criadas
por Georis em 23/10 conservavam sua data de criação, e que classes novas daquela
revisão usavam `@author Georis`, `@version 1.0` e `@since 25/10/2026`. Essas datas
e versões continuam aplicáveis conforme a política atual.



### 03/11/2026 - Revisão da configuração do protocolo (task 3392 e task 3395)

A configuração recebeu edição e remoção de critérios, visitas previstas e
atividades, além da consulta da declaração de ausência de exclusões. As leituras
permitem o pesquisador responsável e o coordenador vinculado; as alterações
continuam exclusivas do responsável durante o planejamento.

O cadastro ou a edição para EXCLUSAO exige desmarcar a declaração previamente,
conforme a modelagem. A exclusão de uma visita aproveita a cascata já definida
na V6, sem modificar migrações. As rotas e os cuidados para a integração da web
estão em [Configuração do protocolo](api/configuracao-protocolo.md).

### 04/11/2026 - Consultas e preservação da elegibilidade (task 3396 e task 3397)

O pesquisador responsável pode consultar candidatos e elegibilidade dos próprios
estudos. Cadastro e avaliação continuam exclusivos do coordenador vinculado.

A participação passa a referenciar o candidato por uma nova migração V9.
A avaliação não pode ser alterada após a inclusão, mesmo durante o recrutamento.
A verificação usa o bloqueio do estudo compartilhado com a futura inclusão da
task task 3423. As regras de integração estão em
[Recrutamento e elegibilidade](api/recrutamento-e-elegibilidade.md).


### 04/11/2026 - Consentimento e inclusão (task 3423)

RF10 e RF11 passam a utilizar o candidato e a avaliação já existentes. A V10
registra respostas e correções de consentimento sem sobrescrever o histórico.
A inclusão usa o vínculo com candidato da V9, reconfere todas as condições e
ocupa a vaga sob o mesmo bloqueio utilizado nas mudanças de estado.

O contrato acompanha a web: consentimento após avaliação registrada, resposta
ACEITOU ou RECUSOU, observação opcional de até 500 caracteres e inclusão por
contaId. A data e o coordenador vêm do backend. Leituras permitem o pesquisador
responsável e o coordenador vinculado; alterações permanecem exclusivas do
coordenador durante o recrutamento.

Contas com participações históricas não podem perder o perfil PARTICIPANTE.
A CI executa todos os testes de integração PostgreSQL. As rotas, regras e
exemplos estão em [Consentimento e inclusão](api/consentimento-inclusao.md).


## 13/11/2026 - Validação da sessão no aplicativo mobile (task 3954)

A validação da autenticação no aplicativo React Native confirmou a compatibilidade com a sessão por cookie do Spring Security definida em D05. Não foi necessário introduzir autenticação alternativa baseada em tokens.

Os testes foram realizados num celular Android físico, utilizando Expo Go e a API executada no computador pela rede Wi-Fi local.

Foram verificados:
- Login válido e inválido, com respostas HTTP 200 e 401, respectivamente.
- Reutilização do cookie `JSESSIONID` nas requisições autenticadas.
- Proteção CSRF: requisição sem token recusada com `403 CSRF_INVALIDO`; requisição com token aceita pela proteção CSRF, mas recusada pela autorização do perfil participante com `403 ACESSO_NEGADO`.
- Logout com resposta `204` e invalidação da sessão, confirmada por resposta `401` em consulta posterior.
- Persistência da sessão após fechar e reabrir o Expo Go, com `GET /auth/sessao` retornando `200` no cenário testado.

O aplicativo deverá obter o token por `GET /auth/csrf`, enviá-lo no cabeçalho indicado pela API nas operações de escrita e obter um novo token após o login, pois a sessão é renovada nesse fluxo. O cookie de sessão deve ser mantido pela pilha de rede do aplicativo.

A validação foi realizada no dispositivo físico. O comportamento no emulador Android não foi verificado nesta etapa. A persistência observada não representa garantia após limpeza dos dados ou reinstalação do aplicativo.

O resultado fornece a validação técnica necessária para a implementação do login, logout e controle de perfil participante nas próximas tasks de Horlan.

O procedimento, os resultados detalhados e as capturas estão documentados em [Validação da sessão no aplicativo mobile](../releases/release2/evidencias/mobile/roteiro-rf02-validacao-sessao.md).

## 29/11/2026 - Ajuste das regras do acompanhamento aos pedidos do participante (task 4058)

O RF12 limpa `presencaConfirmadaEm` quando a data da visita muda, tanto no
reagendamento pela web quanto na aprovação de pedido. A confirmação vale apenas
para a data confirmada, e a visita permanece `AGENDADA`.

No RF13, registrar uma situação final cancela o pedido de reagendamento pendente
da visita (D-B), sem responsável e com `encerradaEm`. Isso permite resolver um
pedido que não pode mais ser aprovado e evita que ele bloqueie o encerramento.

O RF07 bloqueia o encerramento com `SOLICITACOES_PENDENTES` e verifica solicitações
antes de visitas `AGENDADA` (D-L), pois um pedido de reagendamento pendente sempre
implica uma visita agendada. A resposta informa as quantidades de pedidos de
reagendamento e retirada.

`GET /participante/estudos` passa a incluir `dataInclusao` como `Instant`,
inclusive para participações retiradas. O backend também expõe
`presencaConfirmadaEm` ao coordenador em `VisitaAgendadaResposta` e no item
`VISITA` do histórico (D-M), para a web mostrar a confirmação na lista e no histórico.

## 30/11/2026 - Relatório PDF do estudo (task 4062)

A RF22 disponibiliza `GET /estudos/{estudoId}/relatorio` ao pesquisador
responsável e ao coordenador vinculado. A geração utiliza Apache PDFBox 3.0.8
em memória e reaproveita a consulta de dados do painel, sem duplicar regras
de acesso ou de contagem. O documento apresenta o identificador, título,
estado, data de geração em UTC e indicadores agregados do estudo.

Não houve alterações no modelo de persistência nem novas migrações.
O download utiliza `application/pdf`, `Content-Disposition` e
`Cache-Control: no-store`. A configuração CORS expõe o cabeçalho de download
às origens autorizadas. O contrato está em
[Painel de indicadores e relatório](api/painel-de-indicadores.md).

## 02/12/2026 - Troca de senha, primeiro acesso e vínculos da conta (RF01, RF02 e RF11)

Decisões definidas na [modelagem da mudança de senha](modelagem/feat-mudanca-senha.md#10-decisões-desta-modelagem), que complementam o Kickoff:

| ID | Decisão | Motivo |
|---|---|---|
| D-AA | A troca no primeiro acesso é obrigatória para todos os perfis, e o backend a impõe com `403 TROCA_SENHA_OBRIGATORIA`. | O administrador conhece a senha inicial; a regra não pode depender só da tela (Kickoff 4.4). |
| D-BB | A pendência é um campo da conta, `true` só em contas criadas pelo administrador. | Evita exigir a troca de contas já existentes e de demonstração. |
| D-CC | A senha atual incorreta responde `400`, e o bloqueio usa código próprio no `403`. | O cliente web trata 401 como sessão expirada e `ACESSO_NEGADO` como falta de permissão. |
| D-DD | Não há redefinição de senha pelo administrador nem recuperação por e-mail. | Fora do escopo desta entrega; quem esquecer a senha depende de nova conta, e isso fica como limitação conhecida. |
| D-EE | Outras sessões da mesma conta não são encerradas ao trocar a senha. | Expiram em 30 minutos sem uso (D05). |
| D-FF | O nome divergente gera só aviso; o vínculo continua pelo e-mail (8.3). | O Kickoff exige apenas o e-mail; o aviso evita a ligação equivocada por descuido sem criar regra nova. |
| D-GG | O bloqueio de e-mail vale só para conta com participação, em qualquer situação. | Mantém conta e candidato coerentes sem engessar a edição de outros perfis. |
| D-HH | Complemento de RF01, RF02 e RF11, sem RF novo. | Não altera o escopo dos 22 requisitos. |

No backend, a migração V14 acrescenta `deve_trocar_senha BOOLEAN NOT NULL DEFAULT FALSE`
à tabela `usuarios`, preservando a V13 e as contas existentes. O cadastro administrativo
ativa a pendência, e `PUT /auth/senha` permite trocar a própria senha com cookie de
sessão e CSRF. Login, sessão e troca retornam `deveTrocarSenha`. A edição de e-mail
respeita D-GG, inclusive participações retiradas.

O contrato está em [autenticação](api/autenticacao.md). As decisões referentes às
interfaces, incluindo o aviso de nome divergente (D-FF), registram o comportamento
acordado na modelagem; não comprovam a implementação das telas pela web ou mobile.
A integração dessas camadas é tratada nas respectivas entregas.

### 06/12/2026 - Decisões do acompanhamento e do painel (task [4059](https://dev.azure.com/engsw2/TEAM3/_workitems/edit/4059))

No RF19, o pedido de reagendamento permanece `PENDENTE` e não altera a data da
visita até a resposta. Há no máximo um pedido pendente por visita, garantido
também sob concorrência pelo índice único parcial
`uk_solicitacoes_reagendamento_pendente` da V12. Aprovar atualiza a mesma visita,
sem criar outra, e limpa `presencaConfirmadaEm`; recusar exige justificativa de
1 a 500 caracteres. Confirmar presença não registra comparecimento, e a visita
permanece `AGENDADA`. As definições D-B, D-L e D-M estão na
[modelagem de RF19 e RF20](modelagem/RF19-RF20.md#9-decisões-desta-modelagem).

No RF20, o pedido começa `PENDENTE` e registra data e hora, com motivo opcional.
Há no máximo um pedido pendente por participação, garantido sob concorrência
pelo índice único parcial `uk_solicitacoes_retirada_pendente` da V12. O
coordenador conclui o pedido pelo fluxo de retirada do RF16, e o pedido passa a
`CONCLUIDA`; não existe recusa de retirada voluntária. A retirada cancela os
pedidos de reagendamento pendentes das visitas que também são canceladas.

No RF21, `visitasPendentes` conta visitas `AGENDADA`, inclusive quando a data
passou; visitas `AUSENTE` e `CANCELADA` não entram nessa contagem. `totalIncluidos`
é o total histórico de participações, inclusive retiradas. O painel é somente
leitura e está disponível ao pesquisador responsável e ao coordenador vinculado;
administradores não têm acesso. No RF22, conforme D11, o relatório reutiliza a
consulta do painel e mantém as mesmas contagens, o filtro pelo estudo e as
permissões. A geração do PDF no backend já estava registrada em 30/11/2026
(task 4062).

### 06/12/2026 - Javadoc e versão da Release 2 (task [4059](https://dev.azure.com/engsw2/TEAM3/_workitems/edit/4059))

O Javadoc foi completado e padronizado no código principal e nos testes, com
documentação de tipos, métodos, construtores, records e pacotes. A auditoria
de alterações não foi implementada: D12 permanece fora do escopo, conforme
combinado com a professora na Sprint 3.

Para a Release 2, tipos criados ou alterados funcionalmente depois de 09/11/2026
usam `@version 2.0`; tipos sem mudança funcional desde a Release 1 permanecem
em `1.0`. O `@since` de métodos introduzidos nas Sprints 3 e 4 usa `2.0`, e o
dos métodos anteriores a 10/11/2026 permanece em `1.0`. O projeto e o contrato
OpenAPI passam a `2.0-SNAPSHOT` e `2.0`, respectivamente. O sufixo `SNAPSHOT`
será removido no fechamento da release; a tag `release2` e a GitHub Release
continuam pendentes da equipe (tasks 4088 e 4089).

## 07/12/2026 - dataRetirada em /participante/estudos (extra, sem task)

A resposta inclui `dataRetirada` para atender ao layout do Figma no aplicativo mobile.
O campo é nullable e aditivo, sem alterar a estrutura persistida ou exigir migration.
Clientes atuais não precisam consumir o novo campo e mantêm o comportamento existente.
