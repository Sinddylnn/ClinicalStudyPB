# Como consultar e manter a documentação da API

O **contrato da API** é o combinado entre o backend e quem usa suas operações:
endereço, método HTTP, dados enviados, respostas e permissões. **OpenAPI** é o
formato desse contrato; **Swagger UI** é a página que permite consultá-lo e fazer
requisições. O **springdoc 3.1.1** lê os controllers e DTOs Java para gerar os dois.

Essa é uma entrega da task **3191: Publicar OpenAPI e documentar decisões e versões**.
O contrato cobre autenticação, gestão de usuários e estudos, recrutamento,
configuração de protocolos e acompanhamento de participantes, incluindo visitas,
resultados, retirada, histórico, consultas do aplicativo, painel de
indicadores e relatório PDF. As operações descritas correspondem aos controllers implementados.

## Abrir a documentação

Primeiro, configure o PostgreSQL e as variáveis do backend seguindo o README e o
[guia de autenticação](autenticacao.md#ambiente-local). O arquivo `.env`, sozinho,
não configura a execução Java: informe as variáveis no terminal ou no IntelliJ.

Na pasta `backend`, com JDK 21:

```bash
./mvnw spring-boot:run
```

No Windows, use `.\mvnw.cmd spring-boot:run`. Quando o servidor iniciar:

| Endereço local | O que mostra |
|---|---|
| <http://localhost:8080/swagger-ui.html> | Interface Swagger UI, com redirecionamento para sua página inicial |
| <http://localhost:8080/v3/api-docs> | Contrato OpenAPI em JSON |
| <http://localhost:8080/v3/api-docs.yaml> | O mesmo contrato em YAML |

Esses endereços acompanham a porta configurada para o servidor. A consulta da
documentação por GET é pública no ambiente acadêmico local. As operações descritas
continuam protegidas pelas regras de sessão, perfil e CSRF. Uma sessão com troca
de senha pendente mantém acesso à documentação pública e às rotas de autenticação
liberadas na lista abaixo, sem acesso às demais operações protegidas.

> **publicar** _significa disponibilizar a documentação no próprio backend em
execução_. Não foi criada uma hospedagem na internet.

## Fazer o primeiro teste no Swagger

Use a interface aberta no próprio backend, mantendo `localhost` em todas as chamadas.
Para testar um login válido, deve existir uma conta fictícia ativa no banco, com senha
armazenada como hash BCrypt. Os exemplos da documentação não criam essa conta.

1. Abra **GET /auth/csrf**, clique em **Try it out** e depois em **Execute**.
   Copie o campo `token` da resposta. O campo `headerName` informa `X-CSRF-TOKEN`.
2. Abra **POST /auth/login** e ative **Try it out**. Cole o token no campo
   `X-CSRF-TOKEN` e informe o e-mail e a senha da conta fictícia no JSON.
   Uma resposta `200` contém `id`, `nome`, `email`, `perfil` e `deveTrocarSenha`.
3. Execute novamente **GET /auth/csrf** e copie o **novo** token. Um login
   bem-sucedido renova a sessão e descarta o token CSRF anterior.
4. Execute **GET /auth/sessao**. O navegador envia o cookie automaticamente e a API
   devolve os dados públicos da conta autenticada.
5. Se `deveTrocarSenha` for `true`, execute **PUT /auth/senha** com o novo
   CSRF e o JSON de senha atual e nova senha (exemplo abaixo). O retorno `200`
   traz os mesmos dados da sessão com `deveTrocarSenha: false`. A mesma sessão
   passa a acessar as rotas permitidas ao perfil. Sem pendência, essa troca é opcional.
6. Execute **POST /auth/logout**, preenchendo `X-CSRF-TOKEN` com o novo token.
   O resultado esperado é `204`, sem corpo de resposta.
7. Repita **GET /auth/sessao**. Agora a resposta deve ser `401`, pois o logout
   encerrou a sessão.

Exemplo fictício de entrada para **PUT /auth/senha** (usar a senha atual da conta):

```json
{
  "senhaAtual": "senha-inicial-123",
  "novaSenha": "nova-senha-456"
}
```

A nova senha tem no mínimo 8 caracteres, até 72 bytes em UTF-8 e deve ser diferente
da atual. Os campos não podem ser vazios ou conter apenas espaços. Enquanto houver
pendência, o backend libera apenas as seguintes rotas, respeitando a proteção
aplicável a cada uma:

- `GET /auth/csrf` e `GET /auth/sessao`;
- `PUT /auth/senha`;
- `POST /auth/login` e `POST /auth/logout`;
- `GET /v3/api-docs`, `GET /v3/api-docs.yaml` e `GET /v3/api-docs/**`;
- `GET /swagger-ui.html` e `GET /swagger-ui/**`.

Assim, é possível recarregar o Swagger ou entrar com outra conta sem logout prévio.
Um novo login continua exigindo credenciais válidas e CSRF, e renova a sessão e o token.
A troca de senha vale para a própria conta, em qualquer perfil, e não encerra a sessão.

O cookie `JSESSIONID` identifica a sessão e é **HttpOnly**: o navegador o administra,
mas o JavaScript não pode ler seu valor. Não copie cookies para o botão **Authorize**
do Swagger e não use token Bearer. Neste projeto, a autenticação começa no endpoint
de login. O token **CSRF** é outra informação: ele comprova que a requisição de
alteração foi preparada dentro da mesma sessão.

**Example Value** mostra um modelo de JSON; não comprova que uma chamada foi feita.
Depois de clicar em **Execute**, confira o código e o corpo em **Server response**.
Os exemplos genéricos de `ErroApi` ilustram a estrutura; o código real depende do erro.

**Try it out faz requisições reais.** Login e logout afetam sua sessão; trocar
a senha altera o hash no banco. Cadastro,
edição, desativação e reativação já alteram os dados fictícios do banco.

## Testar a gestão de usuários

Entre com uma conta fictícia de perfil **ADMINISTRADOR** e obtenha um novo CSRF
após o login. Se houver pendência, conclua a troca antes de acessar o grupo
**Usuários** no Swagger:

| Operação | O que enviar | Resultado esperado |
|---|---|---|
| `POST /usuarios` | CSRF e JSON com `nome`, `email`, `senha`, `perfil` | `201`, conta ativa com ID gerado e pendência de troca de senha no banco |
| `GET /usuarios` | A sessão já mantida pelo navegador | `200`, lista de contas ativas e desativadas |
| `PUT /usuarios/{id}` | ID, CSRF e JSON com `nome`, `email`, `perfil` | `200`, dados atualizados; não altera senha |
| `PATCH /usuarios/{id}/desativar` | ID e CSRF, sem corpo JSON | `200`, `ativo: false` |
| `PATCH /usuarios/{id}/reativar` | ID e CSRF, sem corpo JSON | `200`, `ativo: true` |

Exemplo fictício para cadastro; troque o e-mail se já existir no seu banco:

```json
{
  "nome": "Ana Pesquisa",
  "email": "ana.pesquisa@example.test",
  "senha": "ExemploLocal123!",
  "perfil": "PESQUISADOR"
}
```

Use o ID devolvido no cadastro para editar, desativar e reativar **essa conta de
teste**, mantendo sua conta administradora disponível. Repetir o cadastro com o
mesmo e-mail deve retornar `409`. Novas senhas precisam ter pelo menos **8 caracteres**
e não podem conter apenas espaços. Senha curta, nome ou e-mail acima de 255 caracteres
e senha acima de 72 bytes em UTF-8 retornam `400`. Acentos podem ocupar mais de um byte.
O mínimo se aplica ao cadastro e à troca; não altera a autenticação de contas já existentes.
Contas criadas pelo administrador precisam trocar a senha no primeiro acesso;
as existentes e de demonstração ficam sem pendência pela migração V14. A resposta
de gestão de usuários não expõe `deveTrocarSenha`.
O último administrador ativo não pode ser desativado nem perder seu perfil: `400`.
Também retorna `400 PERFIL_COM_VINCULOS` ao tentar mudar o perfil de um pesquisador
responsável ou coordenador para um perfil incompatível com os estudos vinculados.
Alterar o e-mail de conta com participação em estudo, inclusive retirada, retorna
`400 EMAIL_COM_VINCULOS`. Mudanças apenas de maiúsculas ou espaços nas pontas
não configuram troca de e-mail. Nome e perfil seguem as regras existentes.
A desativação não apaga esses vínculos, mas impede o acesso da conta.

Para conferir o perfil, encerre a sessão de administrador, obtenha outro CSRF e
entre como o pesquisador de teste. Antes da troca, `GET /usuarios` retorna
`403 TROCA_SENHA_OBRIGATORIA`. Obtenha o novo CSRF e conclua a troca conforme o
fluxo acima. Depois, `GET /usuarios` deve retornar `403 ACESSO_NEGADO` pelo perfil.
Após o logout, `GET /auth/sessao` deve retornar `401`. Em caso de `403`, confira
perfil, CSRF e pendência; o campo `codigo` distingue os motivos.

## Testar estudos e atribuição de coordenador

Com o administrador, prepare contas fictícias de **PESQUISADOR** e **COORDENADOR**.
Anote seus IDs. Depois faça logout, entre como pesquisador, obtenha o novo CSRF
e conclua a troca de senha se houver pendência. Faça o mesmo no primeiro acesso
das outras contas antes de testar as operações protegidas.
O pesquisador não acessa `GET /usuarios`: existe uma consulta específica para a
seleção do coordenador, expondo somente os dados necessários.

| Operação | O que enviar | Resultado esperado |
|---|---|---|
| `GET /estudos/coordenadores` | Sessão de pesquisador | `200`, ID e nome de coordenadores ativos |
| `POST /estudos` | Sessão de pesquisador, CSRF e JSON de cadastro | `201`, responsável da sessão e estado `PLANEJAMENTO` |
| `GET /estudos` | Sessão de pesquisador ou coordenador | `200`, somente estudos vinculados àquela conta; pode retornar `[]` |
| `PUT /estudos/{id}/coordenador` | Sessão do pesquisador responsável, CSRF e `coordenadorId` | `200`, estudo com o coordenador atribuído ou substituído |

Exemplo de cadastro permitido **sem coordenador**:

```json
{
  "titulo": "Estudo fictício da Sprint 1",
  "objetivo": "Demonstrar o cadastro e a consulta de estudos",
  "dataInicio": "2026-11-01",
  "dataFim": "2026-11-01",
  "limiteParticipantes": 20
}
```

Para escolher o coordenador já no cadastro, acrescente `"coordenadorId": 3`,
substituindo `3` pelo ID retornado na consulta de coordenadores disponíveis. Omitir
o campo ou informar `null` deixa o estudo sem coordenador. O campo `responsavelId`
não faz parte do cadastro: o backend usa o pesquisador autenticado.

Para atribuir depois, use o ID do estudo em `PUT /estudos/{id}/coordenador` e envie:

```json
{ "coordenadorId": 3 }
```

Essa operação exige um ID positivo e não aceita `null` como remoção. Se já havia
um coordenador, ele é substituído. Repetir a mesma escolha mantém o mesmo vínculo.
A resposta de estudo contém `id`, `titulo`, `objetivo`, `responsavelId`,
`responsavelNome`, `coordenadorId`, `dataInicio`, `dataFim`, `limiteParticipantes` e `estado`.

`responsavelNome` é o nome atual do pesquisador, obtido pelo backend. A web pode
mostrá-lo e usá-lo na busca sem consultar a rota administrativa de usuários.
O nome também aparece nas respostas de cadastro e de atribuição do coordenador.

A listagem usa **ID decrescente**, seguindo a sequência de inclusão dos cadastros.
A data prevista de início não determina essa ordem. O ID não é uma data/hora de
auditoria nem indica a ordem exata dos commits de transações simultâneas; ele é
o critério simples adotado para esta entrega.

Para conferir o isolamento, cadastre estudos com dois pesquisadores e dois
coordenadores diferentes. Entre como cada coordenador e execute `GET /estudos`:
devem aparecer apenas os vinculados à conta. Um coordenador sem vínculo recebe
lista vazia. Depois de substituir o coordenador de um estudo, ele deve sair da
listagem do anterior e aparecer na do novo coordenador.

Confira também as recusas:

- `limiteParticipantes` aceita inteiros de `1` a `2147483647`. Enviar `2.5`, `2.0`,
  `2e0` ou um número acima desse máximo resulta em `400 REQUISICAO_INVALIDA`,
  sem salvar o estudo. O cliente deve enviar `2`, por exemplo. A conversão de
  decimal para inteiro foi desativada na API, inclusive para IDs recebidos no JSON.

- Datas iguais são aceitas; término anterior ao início resulta em `400 DATA_INVALIDA`.
- Campos obrigatórios, título acima de 150 caracteres, objetivo acima de 2000,
  limite de participantes não positivo e ID de coordenador não positivo resultam
  em `400 VALIDACAO_INVALIDA`, com os campos indicados em `errosCampos`.
- Conta escolhida inexistente resulta em `404 RECURSO_NAO_ENCONTRADO`; conta inativa
  ou de outro perfil resulta em `400 COORDENADOR_INVALIDO`.
- Atribuição em estudo alheio ou inexistente resulta em `404`. Coordenador,
  administrador e participante não podem cadastrar nem atribuir coordenadores: `403`.

A regra aprovada exige coordenador antes do recrutamento. **A transição para
recrutamento ainda será implementada na funcionalidade correspondente**; estes
endpoints não alteram o estado. A escolha e a atribuição já funcionam nesta entrega.

Ao iniciar o backend atualizado, Flyway aplica **V3** para criar a coluna opcional,
a chave estrangeira e o índice do coordenador. V1/V2 permanecem intactas. Estudos
antigos continuam sem coordenador até a atribuição pelo responsável; não é
necessário apagar o banco ou o volume Docker.

## Entender as respostas

| Resposta | Significado neste fluxo |
|---|---|
| `200` | Consulta, login ou atualização concluída |
| `201` | Cadastro de usuário ou estudo concluído |
| `204` | Logout concluído, sem JSON de resposta |
| `400` | Dados inválidos ou regra de negócio recusada, como remover o último administrador ativo |
| `401` | Credenciais recusadas ou ausência de uma sessão autenticada válida |
| `403` | Token CSRF ausente/inválido, perfil sem permissão ou troca de senha pendente |
| `404` | Conta inexistente ou estudo inexistente/não pertencente ao pesquisador na atribuição |
| `409` | E-mail já cadastrado |

CSRF é verificado antes do controller. Por isso, um login sem token pode responder
`403` antes mesmo de validar o e-mail e a senha. A senha aceita no login tem limite
de **72 bytes em UTF-8**, por causa do BCrypt; bytes não equivalem sempre a caracteres.
No cadastro, ultrapassar esse limite é uma validação `400` (`SENHA_MUITO_LONGA`);
no login, as credenciais são recusadas com `401`. Na troca, nova senha acima do
limite ou abaixo do mínimo resulta em `400 VALIDACAO_INVALIDA`, com `errosCampos`.
Senha atual incorreta retorna `400 SENHA_ATUAL_INCORRETA`; nova senha igual à atual,
`400 SENHA_NOVA_IGUAL_ATUAL`. O bloqueio de primeiro acesso usa
`403 TROCA_SENHA_OBRIGATORIA`, distinto de `ACESSO_NEGADO` e `CSRF_INVALIDO`.
A edição de e-mail com participação retorna `400 EMAIL_COM_VINCULOS`.

Os erros controlados usam `codigo`, `mensagem` e, quando houver validação de campos,
`errosCampos`. Campos obrigatórios usam os mesmos textos do formulário web, como
“Informe o título.” e “Informe o nome completo.”. Mensagens repetidas de validações
do mesmo campo são apresentadas apenas uma vez.

Quando o JSON tem um tipo incompatível, a leitura falha antes da validação dos DTOs.
Nesse caso, a resposta permanece `400 REQUISICAO_INVALIDA`, com a mensagem geral
“Confira o formato e os dados da requisição.”; não há `errosCampos`. Isso é diferente
de receber um inteiro válido, como `0`, que é recusado pela regra do campo.

DTOs de resposta nunca incluem senha ou hash. A tabela detalhada de
códigos e o fluxo por `curl` estão em [autenticação](autenticacao.md).

## Onde a documentação é construída

| Arquivo no backend | Responsabilidade |
|---|---|
| `pom.xml` | Inclui `springdoc-openapi-starter-webmvc-ui` na versão 3.1.1 |
| `compartilhado/documentacao/ConfiguracaoOpenApi.java` | Define nome, versão, cookie de sessão, cabeçalho CSRF e operação de logout |
| `usuarios/api/AutenticacaoController.java` e `UsuarioController.java` | Descrevem autenticação e gestão de usuários, resultados e requisitos de acesso |
| `estudos/api/EstudoController.java` | Descreve cadastro, listagem, opções e atribuição de coordenadores |
| `estudos/api/VisitaAgendadaController.java`, `ResultadoAtividadeController.java`, `ParticipacaoConsultaController.java`, `RetiradaParticipanteController.java`, `HistoricoParticipacaoController.java` e `ParticipanteConsultaController.java` | Descrevem visitas, resultados, participações, retirada, histórico e consultas do participante |
| `estudos/api/IndicadoresPainelController.java` | Descreve a consulta dos indicadores do painel de um estudo (RF21) |
| `estudos/api/RelatorioEstudoController.java` | Descreve a geração e o download do relatório PDF de um estudo (RF22) |
| DTOs em `usuarios/api`, `estudos/api` e `compartilhado/erro/ErroApi.java` | Explicam os campos que entram e saem da API |
| `compartilhado/seguranca/ConfiguracaoSeguranca.java` | Permite consultar os arquivos da documentação sem liberar as operações protegidas |
| `application.properties` | Configura a página Swagger e a geração das respostas documentadas |

Os caminhos de pacotes da tabela partem de
`src/main/java/br/edu/uepb/clinicalstudypb`. O arquivo de propriedades fica em
`src/main/resources`.

O logout merece atenção: `POST /auth/logout` é executado por um **filtro do Spring
Security**, e não por um método do controller. Por isso, `OpenApiCustomizer` acrescenta
essa operação existente ao contrato. Esse código não implementa um segundo logout.

## Manter o contrato quando novas funcionalidades chegarem

- Documente o controller que realmente foi implementado. Use `@Operation` para
  explicar sua finalidade e `@ApiResponse` para descrever os resultados reais.
- Use `@Schema` para explicar os campos dos DTOs. Essa anotação documenta;
  validações como `@NotBlank` e regras no serviço continuam responsáveis por rejeitar
  dados incorretos.
- Declare a sessão nas operações protegidas com `@SecurityRequirement(name = "sessao")`
  e o parâmetro `TokenCsrf` nas operações de alteração. Essas anotações descrevem a
  segurança; quem a aplica é o Spring Security e, para vínculos, a regra de negócio.
- Confira exemplos, formatos de erro e perfis junto de quem implementa a web.
  Uma operação aparecer no Swagger não comprova que a tela está integrada.
- Atualize os testes do contrato quando novos endpoints entrarem. O teste atual
  confere autenticação, usuários, estudos e contratos de funcionalidades de recrutamento
  e acompanhamento, sem limitar o total de caminhos. Assim, novas rotas podem ser
  adicionadas sem quebrar uma contagem fixa.

As versões e as decisões aprovadas estão em [decisões e versões](../decisoes-e-versoes.md).
Os contratos de estudos descritos acima já têm implementação no backend.

## Verificação automatizada e limites

```bash
cd backend
./mvnw verify
```

`DocumentacaoApiTest` gera e lê o contrato, acessa os recursos da interface e confere
que a sessão, os perfis documentados e o CSRF estão descritos corretamente. Também
confere DTOs, limites dos campos e respostas sem senha, inclusive `PUT /auth/senha`
e os cinco campos de `SessaoResposta`. Os testes de autenticação
e usuários, junto de `EstudoControllerTest`, exercitam os filtros e as regras com
repositórios simulados. Isso verifica o comportamento da API, mas não substitui a
conferência da persistência no banco real.

`EstudoPersistenciaIT` usa PostgreSQL real e precisa ser chamado explicitamente.
Ele não roda no `verify` comum. Prepare um **banco exclusivo de testes** e informe:

```bash
export CLINICALSTUDYPB_TEST_DB_URL='jdbc:postgresql://localhost:5433/clinicalstudypb_test'
export CLINICALSTUDYPB_TEST_DB_USER='USUARIO_DO_BANCO_DE_TESTES'
export CLINICALSTUDYPB_TEST_DB_PASSWORD='SENHA_DO_BANCO_DE_TESTES'
./mvnw -Dtest=EstudoPersistenciaIT test
```

O Compose da equipe oferece `db-test` na porta 5433. Os valores devem coincidir com
esse ambiente; as variáveis acima não iniciam o banco. O teste confere a persistência,
as consultas filtradas, a troca de coordenador, o bloqueio de mudança de perfil e
a migração de V2 para V3 preservando um estudo existente. Também confere que a chave
estrangeira rejeita um coordenador inexistente. Ele cria e remove um schema temporário
no banco de testes; nunca aponte essas variáveis para seu banco de desenvolvimento.

Com as mesmas variáveis, `./mvnw -Dtest=TrocaSenhaPersistenciaIT test` (Windows:
`mvnw.cmd -B -Dtest=TrocaSenhaPersistenciaIT test`) verifica a atualização V13 para
V14, contas de demonstração e o fluxo cadastro, login, bloqueio, troca e acesso
liberado na mesma sessão, em schemas isolados.

Em 23/10/2026, a execução local com PostgreSQL 17.11 aplicou V1 e V2 e permitiu
conferir autenticação e gestão de usuários por HTTP real. A página Swagger também
foi aberta e executou `GET /auth/csrf` com retorno 200. Isso não comprova testes de
concorrência nem integração das telas. Cada integrante deve conferir seu ambiente.
A integração das telas continua na task 3171, inclusive a seleção do coordenador
pelos novos endpoints; a existência do contrato não comprova que a web já o utiliza.

Na conferência de 20/11/2026, `./mvnw -Dtest=DocumentacaoApiTest test` passou com
**14 testes**, incluindo verificações das rotas e schemas de visitas, resultados,
listagem de participações, retirada, consultas do participante e histórico. Essa
execução focada não substitui `./mvnw verify` nem a conferência de persistência no
PostgreSQL. Também não representa uma execução da interface web nem testes de carga
ou concorrência simultânea.


Referências: [springdoc](https://springdoc.org/),
[propriedades do springdoc](https://springdoc.org/properties.html),
[autenticação por cookie no OpenAPI/Swagger](https://swagger.io/docs/specification/v3_0/authentication/cookie-authentication/)
e [CSRF no Spring Security](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html).


## Mudança de estado do estudo

O Swagger inclui `PATCH /estudos/{id}/estado`, o DTO `AlteracaoEstadoEntrada` e as
respostas `200`, `400`, `401`, `403` e `404`. A rota exige pesquisador responsável,
sessão e CSRF. `EstudoResposta` inclui `justificativaEncerramento`, e a atribuição
de coordenador documenta o bloqueio para estudos encerrados.

Consulte [as regras e os exemplos de mudança de estado](../modelagem/estados-estudo.md).

## Configuração do protocolo, RF05 e RF06

As rotas de critérios, visitas previstas e atividades estão detalhadas em
[Configuração do protocolo](configuracao-protocolo.md). A declaração de ausência
de exclusões pode ser consultada por GET, e as operações de edição e remoção
usam os mesmos campos e validações do cadastro.

## Candidatos e elegibilidade

As consultas permitem o pesquisador responsável e o coordenador vinculado.
O PUT de elegibilidade é exclusivo do coordenador durante o recrutamento,
antes da inclusão. Após incluir, retorna 400 com `CANDIDATO_JA_INCLUIDO`.
O contrato e a integração com a inclusão estão em
[Recrutamento e elegibilidade](recrutamento-e-elegibilidade.md).


## Consentimento e inclusão, RF10 e RF11

Foram acrescentados GET/PUT de consentimento, GET do histórico e GET/POST de
inclusão sob `/estudos/{estudoId}/candidatos/{candidatoId}`.
Os contratos, os erros e os exemplos estão em
[Consentimento e inclusão](consentimento-inclusao.md).


## Acompanhamento de participantes, RF12 a RF20

O contrato de acompanhamento inclui agendamento e registro de visitas (RF12 e RF13),
resultados de atividades (RF14), retirada de participantes (RF16), consultas do
participante (RF17 e RF18), pedidos de reagendamento (RF19), pedidos de retirada
voluntária (RF20) e o histórico completo de gestão (RF15, task #3959),
implementados no backend.
As regras, exemplos JSON e códigos de erro estão em
[Acompanhamento de participantes](acompanhamento-de-participantes.md).

O cadastro (`POST .../resultados`) e a edição (`PUT .../resultados/{resultadoId}`)
de resultados da RF14 foram implementados na task #3958. Exigem sessão do
coordenador vinculado, token CSRF, estudo em `RECRUTAMENTO` ou `EXECUCAO`,
participação `ATIVA` e visita `REALIZADA`. O cadastro retorna `201`, e a edição
retorna `200`. A RF14 possui testes de service, HTTP e persistência com PostgreSQL.

A retirada de participante
(`POST /estudos/{estudoId}/participacoes/{participacaoId}/retirada`, RF16)
foi implementada e está documentada no Swagger. As consultas do participante
(`GET /participante/estudos`, `GET /participante/visitas/proximas` e
`GET /participante/visitas/historico`, RF17 e RF18) também estão implementadas
e documentadas no Swagger e exigem uma conta com perfil `PARTICIPANTE`.

O RF19 acrescenta duas ações do participante, `POST
/participante/visitas/{visitaId}/confirmacao` (resposta `200`) e `POST
/participante/visitas/{visitaId}/reagendamentos` (resposta `201`), além da
listagem dos pedidos pelo coordenador (`GET
/estudos/{estudoId}/solicitacoes-reagendamento`, `200`) e das operações de
aprovação e recusa (`POST .../{solicitacaoId}/aprovacao` e
`POST .../{solicitacaoId}/recusa`, ambas `200`). O pedido mantém a visita
inalterada até a resposta. As escritas exigem CSRF; os principais erros são
`400` para regras e validação, `401`, `403`, `404` e `409 SOLICITACAO_JA_PENDENTE`
na criação concorrente de pedidos.

O RF20 inclui `POST /participante/estudos/{estudoId}/retirada-solicitacoes`
(`201`), `GET /estudos/{estudoId}/solicitacoes-retirada` (`200`) e
`POST .../{solicitacaoId}/conclusao` (`200`). O participante cria o pedido
pendente, e o coordenador vinculado o conclui pela retirada do RF16. As escritas
exigem CSRF; os erros principais incluem `400`, `401`, `403`, `404` e
`409 SOLICITACAO_JA_PENDENTE` ao criar outro pedido pendente.

O histórico completo de gestão (RF15) utiliza
`GET /estudos/{estudoId}/participacoes/{participacaoId}/historico` e retorna `200`
com `participacaoId` e `itens`. A lista reúne as visitas (com resultados e correções)
e a eventual retirada em ordem cronológica. O campo `tipo` distingue `VISITA`
de `RETIRADA` e é declarado como discriminador no OpenAPI. Os itens expõem
os nomes dos responsáveis (`registradoPorNome`, `corrigidaPorNome` e
`retiradaPorNome`), além de seus IDs, e as correções apresentam os campos
`motivoAnterior` e `motivoNovo`. É uma consulta somente de leitura,
permitida ao pesquisador responsável e ao coordenador vinculado, inclusive para
estudos encerrados e participações retiradas. A operação exige sessão, não exige
CSRF e documenta também os retornos `401`, `403` e `404`. Não se confunde com
`GET /participante/visitas/historico`, que retorna apenas o comparecimento do
próprio participante, sem resultados, motivos ou correções.

`GET /participante/estudos` inclui `dataInclusao` e `dataRetirada`. As respostas de visita do coordenador e o item `VISITA` do histórico incluem `presencaConfirmadaEm`. O encerramento de estudo com solicitação pendente retorna `400 SOLICITACOES_PENDENTES`.

O OpenAPI é gerado a partir dos controllers e DTOs existentes. O teste
`documentaHistoricoCompletoDaParticipacao` consulta `/v3/api-docs` e verifica a
operação do RF15, a segurança por sessão, os códigos `200`, `401`, `403` e `404`,
o schema `HistoricoParticipacaoResposta`, as variantes `ItemHistoricoVisitaResposta`
e `ItemHistoricoRetiradaResposta`, o discriminador `tipo` com seus dois mapeamentos
e os campos de responsáveis e motivos das correções. Os testes de API também
verificam as permissões e a resposta JSON do endpoint. A resposta de
`POST .../correcoes` utiliza `CorrecaoVisitaResposta` e inclui os mesmos campos
`motivoAnterior`, `motivoNovo` e `corrigidaPorNome`.
O teste `documentaConfirmacaoEReagendamentoDoParticipante` verifica também as
rotas do participante no RF19, seus status, schemas de resposta e o parâmetro
CSRF. Os contratos detalhados, exemplos JSON e tabelas de erros dos RF19 e RF20
estão em [Acompanhamento de participantes](acompanhamento-de-participantes.md).

## Painel de indicadores, RF21

A consulta dos indicadores (`GET /estudos/{estudoId}/indicadores`)
foi implementada no backend na task #4061.

A operação retorna as contagens de candidatos, total histórico de
incluídos, participantes ativos e retirados, visitas realizadas e
pendentes. Visitas com situação `AGENDADA` são consideradas pendentes,
mesmo quando possuem data passada.

A consulta é permitida ao pesquisador responsável e ao coordenador
vinculado ao estudo. Exige sessão autenticada, mas não exige CSRF.

As regras de contagem, o exemplo JSON e os códigos de erro estão em
[Painel de indicadores](painel-de-indicadores.md).

## Relatório do estudo, RF22

A geração do relatório (`GET /estudos/{estudoId}/relatorio`) foi implementada
no backend na task #4062. A operação reutiliza a consulta autorizada do painel
(RF21), incluindo a identificação, o estado e as seis contagens do estudo,
além da data de geração em UTC.

A resposta `200` contém um arquivo binário `application/pdf` e o cabeçalho
`Content-Disposition` para download. O OpenAPI descreve o conteúdo com
schema `string` de formato `binary`. Os erros `400`, `401`, `403`, `404` e
`500` utilizam o schema `ErroApi` em `application/json`. A operação exige
sessão do pesquisador responsável ou coordenador vinculado, sem token CSRF.

O contrato, os cabeçalhos e as orientações para a web estão em
[Painel de indicadores e relatório](painel-de-indicadores.md).
