# Contrato de acompanhamento de participantes (RF12 a RF20)

> **Estado em 29/11/2026:** agendamento e reagendamento (RF12, task #3964), registro e correção de visitas (RF13, task #3965), resultados de atividades (RF14, task #3958), retirada de participante (RF16, task #3957), consultas do aplicativo (RF17 e RF18, task #3951), ações do participante para confirmar presença e pedir reagendamento (RF19, task #4056), listagem e resposta aos pedidos de reagendamento pelo coordenador (RF19, task #4060) e pedido de retirada voluntária e conclusão pelo RF16 (RF20, task #4057) implementadas. A consulta de histórico completo de gestão (RF15, task #3959) está implementada no backend. A task #4058 ajustou as regras de reagendamento, registro da visita, encerramento e os campos retornados ao participante e ao coordenador.

Este documento reúne os contratos de acompanhamento dos RF12 a RF20. A web e o aplicativo utilizam a mesma API e os mesmos dados persistidos.

A modelagem do domínio está em [RF12 a RF18](../modelagem/RF12-RF18.md). A documentação geral sobre Swagger e OpenAPI está em [OpenAPI](openapi.md).

## Convenções

As rotas protegidas exigem uma sessão autenticada pelo cookie `JSESSIONID`. Operações que alteram dados também exigem o token CSRF no cabeçalho `X-CSRF-TOKEN`.

Datas e horários são enviados como `Instant` no formato ISO 8601, preferencialmente em UTC, por exemplo, `2026-11-15T13:30:00Z`.  
O backend compara o dia da visita no fuso `America/Recife`. Por isso, uma visita às 22h locais do último dia do estudo é aceita, mesmo sendo o dia seguinte em UTC.

As respostas de erro usam o formato já adotado pelo projeto:

```json
{
  "codigo": "DATA_VISITA_INVALIDA",
  "mensagem": "A data da visita está fora do período permitido.",
  "errosCampos": {
    "dataHora": "Informe uma data válida."
  }
}
```

`errosCampos` é omitido quando o problema não está associado a campos específicos. No código atual, cada campo está associado a uma mensagem textual.

## Perfis e permissões

| Operação | Perfil permitido |
|---|---|
| Agendar, reagendar, registrar e corrigir a situação de visitas | Coordenador vinculado ao estudo |
| Consultar uma visita agendada e seus dados | Coordenador vinculado ao estudo, somente leitura |
| Registrar e editar resultados | Coordenador vinculado ao estudo |
| Consultar resultados de uma visita | Coordenador vinculado ao estudo, somente leitura |
| Registrar retirada | Coordenador vinculado ao estudo |
| Pedir retirada voluntária | Participante autenticado, somente nas próprias participações |
| Listar e concluir pedidos de retirada | Coordenador vinculado ao estudo |
| Pedir, listar ou concluir pedidos de retirada | Pesquisador ou administrador, não permitido |
| Consultar histórico completo | Pesquisador responsável ou coordenador vinculado |
| Listar as participações do estudo | Pesquisador responsável ou coordenador vinculado, somente leitura |
| Consultar estudos, próximas visitas e comparecimento no app | Participante autenticado, apenas para seus próprios dados, implementado |
| Confirmar presença e pedir reagendamento no app | Participante autenticado, apenas nas próprias participações |
| Confirmar presença e pedir reagendamento no app | Coordenador, pesquisador ou administrador, não permitido |
| Listar, aprovar e recusar pedidos de reagendamento | Coordenador vinculado ao estudo |
| Acessar estas operações | Administrador, não permitido |


Uma sessão ausente ou inválida retorna `401`. Perfil sem permissão ou falha de CSRF retorna `403`. Uma conta com troca obrigatória de senha pendente também recebe `403 TROCA_SENHA_OBRIGATORIA` nas rotas protegidas. Recursos inexistentes ou fora do vínculo autorizado retornam `404`, evitando revelar dados de outro estudo ou participante.

## Rotas web

Todos os caminhos de gestão começam com `/estudos/{estudoId}`. As operações de escrita exigem sessão, permissão e CSRF.

| Método | Caminho | Finalidade | Sucesso |
|---|---|---|---|
| GET | `/estudos/{estudoId}/participacoes` | Listar participantes incluídos e suas situações | `200` |
| GET | `/estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}` | Consultar os dados de uma visita agendada | `200` |
| POST | `/estudos/{estudoId}/participacoes/{participacaoId}/visitas` | Agendar visita | `201` |
| PUT | `/estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}` | Reagendar visita ainda pendente | `200` |
| PATCH | `/estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/situacao` | Registrar realização, ausência ou cancelamento | `200` |
| POST | `/estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/correcoes` | Corrigir situação final, preservando o histórico | `201` |
| GET | `/estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/resultados` | Listar resultados registrados na visita | `200` |
| POST | `/estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/resultados` | Registrar resultado de uma atividade prevista | `201` |
| PUT | `/estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/resultados/{resultadoId}` | Editar resultado existente | `200` |
| POST | `/estudos/{estudoId}/participacoes/{participacaoId}/retirada` | Registrar retirada | `200` |
| GET | `/estudos/{estudoId}/solicitacoes-reagendamento` | Listar pedidos de reagendamento, com filtro opcional por situação | `200` |
| POST | `/estudos/{estudoId}/solicitacoes-reagendamento/{solicitacaoId}/aprovacao` | Aprovar pedido e alterar a data da visita | `200` |
| POST | `/estudos/{estudoId}/solicitacoes-reagendamento/{solicitacaoId}/recusa` | Recusar pedido com justificativa | `200` |
| GET | `/estudos/{estudoId}/solicitacoes-retirada` | Listar pedidos de retirada, com filtro opcional por situação | `200` |
| POST | `/estudos/{estudoId}/solicitacoes-retirada/{solicitacaoId}/conclusao` | Concluir pedido pela retirada do RF16 | `200` |
| GET | `/estudos/{estudoId}/participacoes/{participacaoId}/historico` | Consultar histórico completo | `200` |

Já implementadas na task 3964 (PR #41): `GET /estudos/{estudoId}/participacoes`, `POST .../visitas` e `PUT .../visitas/{visitaAgendadaId}`.

Na task 3965 (RF13), foram implementados o registro de situação da visita (`PATCH .../situacao`) e a correção com histórico (`POST .../correcoes`). Também foi adicionada uma validação que impede o encerramento de estudos em execução enquanto existirem visitas `AGENDADA`.

Na task #3957 (RF16), foi implementado o registro de retirada: `POST /estudos/{estudoId}/participacoes/{participacaoId}/retirada`. Na task #3958 (RF14), foram implementados o cadastro e a edição de resultados de atividades. As consultas do participante para o aplicativo (RF17 e RF18, task #3951) também estão implementadas. A consulta de histórico completo de gestão também está implementada (RF15, task #3959).

Em 20/11/2026, foram adicionados dois endpoints de leitura para a tela de acompanhamento: a consulta de uma visita agendada e a listagem de resultados dessa visita. Ambos são exclusivos do coordenador vinculado ao estudo e não exigem CSRF.

### Listar participantes incluídos

`GET /estudos/{estudoId}/participacoes`

Leitura permitida ao coordenador vinculado e ao pesquisador responsável pelo estudo. A lista vem em ordem crescente de `id`. O campo `dataRetirada` é incluído como `null` enquanto a participação estiver `ATIVA` e contém a data e hora da retirada quando estiver `RETIRADA`. Um estudo sem participações devolve `[]`.

| HTTP | Situação |
|---|---|
| `200` | Lista devolvida |
| `401` | Sessão ausente ou inválida |
| `403` | Perfil sem permissão (administrador ou participante) |
| `404` | Estudo inexistente ou fora do vínculo (outro pesquisador ou coordenador não vinculado) |

Exemplo de resposta:

```json
[
  {
    "id": 120,
    "participanteId": 45,
    "participanteNome": "Ana Participante",
    "dataInclusao": "2026-11-10T12:00:00Z",
    "situacao": "ATIVA",
    "dataRetirada": null
  },
  {
    "id": 121,
    "participanteId": 46,
    "participanteNome": "Bruno Participante",
    "dataInclusao": "2026-11-10T12:30:00Z",
    "situacao": "RETIRADA",
    "dataRetirada": "2026-11-12T14:00:00Z"
  }
]
```

### Consultar visita agendada

`GET /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}`

Consulta os dados de uma visita específica, sem modificar seu estado. É permitida apenas ao **coordenador vinculado ao estudo**. Antes de retornar a visita, o backend verifica se ela pertence à participação informada e se tanto a participação quanto o protocolo da visita pertencem ao estudo da URL.

A leitura também é permitida quando o estudo está `ENCERRADO` ou a participação está `RETIRADA`; as restrições de estado aplicadas ao agendamento e ao registro não se aplicam à consulta. Não é necessário enviar corpo nem token CSRF.

Resposta `200` (exemplo ilustrativo):

```json
{
  "id": 501,
  "participacaoId": 120,
  "visitaPrevistaId": 18,
  "nomeVisita": "Visita inicial",
  "dataHora": "2026-11-15T13:30:00Z",
  "situacao": "REALIZADA",
  "motivo": null,
  "registradoPorId": 12,
  "registradoEm": "2026-11-15T14:00:00Z",
  "presencaConfirmadaEm": null
}
```

`presencaConfirmadaEm` é preenchido quando o participante confirmou presença na data atual da visita; é `null` quando não houve confirmação ou depois de uma mudança de data.

| HTTP | Código / retorno | Quando ocorre |
|---|---|---|
| `200` | Dados da visita | Visita encontrada e vinculada ao estudo e à participação |
| `401` | Não autenticado | Sessão ausente ou inválida |
| `403` | Acesso negado | Perfil diferente de coordenador |
| `404` | `RECURSO_NAO_ENCONTRADO` | Estudo não vinculado ao coordenador, visita inexistente ou vínculo de participação/protocolo incorreto |

### Agendar visita

`POST /estudos/{estudoId}/participacoes/{participacaoId}/visitas`

Requisição:

```json
{
  "visitaPrevistaId": 18,
  "dataHora": "2026-11-15T13:30:00Z"
}
```

Somente o coordenador vinculado agenda; o pesquisador responsável recebe `403`. O estudo deve estar em `RECRUTAMENTO` ou `EXECUCAO` e a participação deve estar `ATIVA`.

| HTTP | Código | Situação |
|---|---|---|
| `400` | `ESTADO_ESTUDO_INVALIDO` | Estudo fora de recrutamento ou execução |
| `400` | `PARTICIPACAO_INVALIDA` | Participação retirada |
| `400` | `DATA_VISITA_INVALIDA` | Data anterior a hoje ou fora do período do estudo |
| `400` | `VALIDACAO_INVALIDA` | `visitaPrevistaId` ou `dataHora` ausentes, ou `visitaPrevistaId` não positivo |
| `404` | `RECURSO_NAO_ENCONTRADO` | Estudo, participação ou visita prevista fora do vínculo |
| `409` | `VISITA_JA_AGENDADA` | Já existe visita `AGENDADA` para essa participação e visita prevista |

Resposta `201`:

```json
{
  "id": 501,
  "participacaoId": 120,
  "visitaPrevistaId": 18,
  "nomeVisita": "Visita inicial",
  "dataHora": "2026-11-15T13:30:00Z",
  "situacao": "AGENDADA",
  "motivo": null,
  "registradoPorId": null,
  "registradoEm": null,
  "presencaConfirmadaEm": null
}
```

`presencaConfirmadaEm` é inicialmente `null` e passa a conter a data da confirmação quando o participante confirmar presença.

### Reagendar visita

`PUT /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}`

Requisição:

```json
{
  "dataHora": "2026-11-16T13:30:00Z"
}
```

Só é permitido alterar a data enquanto a visita estiver `AGENDADA`. Se a nova data for diferente da atual, a confirmação de presença é limpa porque vale somente para a data confirmada. A visita continua `AGENDADA`, com o mesmo ID e a mesma visita prevista. Resposta `200` com a representação atualizada da visita.

Somente o coordenador vinculado reagenda, com o estudo em `RECRUTAMENTO` ou `EXECUCAO` e a participação `ATIVA`. A nova data segue as mesmas regras do agendamento. O pesquisador responsável recebe `403`.

| HTTP | Código | Situação |
|---|---|---|
| `400` | `TRANSICAO_VISITA_INVALIDA` | Visita não está `AGENDADA` |
| `400` | `ESTADO_ESTUDO_INVALIDO` | Estudo fora de recrutamento ou execução |
| `400` | `PARTICIPACAO_INVALIDA` | Participação retirada |
| `400` | `DATA_VISITA_INVALIDA` | Data anterior a hoje ou fora do período do estudo |
| `400` | `VALIDACAO_INVALIDA` | `dataHora` ausente |
| `404` | `RECURSO_NAO_ENCONTRADO` | Estudo fora do vínculo, ou visita que não pertence à participação ou ao estudo da rota |

Não há `409` no reagendamento.

Resposta `200`:

```json
{
  "id": 501,
  "participacaoId": 120,
  "visitaPrevistaId": 18,
  "nomeVisita": "Visita inicial",
  "dataHora": "2026-11-16T13:30:00Z",
  "situacao": "AGENDADA",
  "motivo": null,
  "registradoPorId": null,
  "registradoEm": null,
  "presencaConfirmadaEm": null
}
```


### Registrar situação da visita (RF13: implementado)

`PATCH /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/situacao`

Requisição para registrar realização:

```json
{
  "situacao": "REALIZADA"
}
```

Requisição para registrar ausência com motivo opcional:

```json
{
  "situacao": "AUSENTE",
  "motivo": "Participante não compareceu"
}
```

Requisição para cancelar:

```json
{
  "situacao": "CANCELADA",
  "motivo": "Unidade de atendimento indisponível"
}
```

Somente o **coordenador vinculado ao estudo** pode registrar a situação. O estudo precisa estar em `RECRUTAMENTO` ou `EXECUCAO`, a participação precisa estar `ATIVA` e a visita deve pertencer à participação e ao estudo informados na rota. A visita deve estar `AGENDADA`.

`REALIZADA` e `AUSENTE` são permitidas a partir do **dia agendado**, incluindo o próprio dia, considerando o fuso `America/Recife`. `CANCELADA` é permitida mesmo antes da data da visita, desde que tenha `motivo`. O motivo é opcional em `AUSENTE`, proibido em `REALIZADA` e tem limite de 500 caracteres quando informado. Uma situação final não pode ser registrada novamente pelo `PATCH`; para alterar uma situação final, utiliza-se a rota de correções.

A resposta é `200 OK`, com a representação atualizada da visita, incluindo `situacao`, `motivo`, `registradoPorId`, `registradoEm` e `presencaConfirmadaEm`. Quando há pedido de reagendamento `PENDENTE` para a visita, o backend o passa a `CANCELADA`, sem responsável, usando o mesmo instante do registro.

Resposta `200`:

```json
{
  "id": 501,
  "participacaoId": 120,
  "visitaPrevistaId": 18,
  "nomeVisita": "Visita inicial",
  "dataHora": "2026-11-15T13:30:00Z",
  "situacao": "REALIZADA",
  "motivo": null,
  "registradoPorId": 12,
  "registradoEm": "2026-11-15T14:00:00Z",
  "presencaConfirmadaEm": "2026-11-14T12:00:00Z"
}
```

| HTTP | Código / retorno | Quando ocorre |
|---|---|---|
| `400` | `ESTADO_ESTUDO_INVALIDO` | Estudo em `PLANEJAMENTO` ou `ENCERRADO` |
| `400` | `PARTICIPACAO_INVALIDA` | Participação `RETIRADA` |
| `400` | `TRANSICAO_VISITA_INVALIDA` | Visita já finalizada, alvo `AGENDADA` ou realização/ausência antes do dia previsto |
| `400` | `VALIDACAO_INVALIDA` | Situação ausente ou motivo ausente, excessivo ou incompatível com a situação |
| `401` | Não autenticado | Sessão ausente ou inválida |
| `403` | Acesso negado | Perfil sem permissão ou CSRF ausente/inválido |
| `404` | `RECURSO_NAO_ENCONTRADO` | Estudo, participação ou visita inexistente ou fora do vínculo da rota |

### Corrigir situação da visita (RF13: implementado)

`POST /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/correcoes`

Requisição para corrigir `CANCELADA` para `REALIZADA`:

```json
{
  "situacao": "REALIZADA",
  "justificativa": "A visita ocorreu, mas havia sido registrada como cancelada",
  "motivo": null
}
```

Requisição para corrigir uma situação final para `CANCELADA`:

```json
{
  "situacao": "CANCELADA",
  "justificativa": "O registro anterior estava incorreto",
  "motivo": "Participante solicitou o cancelamento"
}
```

A correção exige **`situacao` e `justificativa`**, que deve ter de 1 a 500 caracteres após remover os espaços das pontas. O campo **`motivo` faz parte da requisição**: é obrigatório para nova situação `CANCELADA`, opcional para `AUSENTE` e deve ficar vazio para `REALIZADA` (limite de 500 caracteres quando informado).

Somente o **coordenador vinculado** pode corrigir, com o estudo em `RECRUTAMENTO` ou `EXECUCAO` e a participação `ATIVA`. É permitido trocar apenas **uma situação final por outra situação final diferente**; não se pode corrigir uma visita ainda `AGENDADA` nem retornar para `AGENDADA`. Uma correção para `REALIZADA` ou `AUSENTE` só pode ocorrer a partir do dia agendado, no fuso `America/Recife`.

Se já houver resultados vinculados à visita, a correção é bloqueada. Caso contrário, o backend atualiza a situação e registra um histórico com a situação anterior, a nova situação, a justificativa, o motivo anterior, o motivo novo, quem corrigiu e quando. Ao corrigir `CANCELADA` para `REALIZADA`, o motivo do cancelamento permanece em `motivoAnterior` no histórico, enquanto o `motivo` atual da visita passa a ser `null`.

Resposta `201 Created`, contendo os dados do registro de correção (exemplo ilustrativo):

```json
{
  "id": 901,
  "visitaAgendadaId": 501,
  "situacaoAnterior": "CANCELADA",
  "situacaoNova": "REALIZADA",
  "justificativa": "A visita ocorreu, mas havia sido registrada como cancelada",
  "motivoAnterior": "Unidade de atendimento indisponível",
  "motivoNovo": null,
  "corrigidaPorId": 12,
  "corrigidaPorNome": "Maria Coordenadora",
  "corrigidaEm": "2026-11-16T15:00:00Z"
}
```

A resposta inclui `motivoAnterior` e `motivoNovo`, preservando os motivos antes e depois da correção. Também retorna `corrigidaPorId` e `corrigidaPorNome`. Esses dados ficam registrados na entidade e são reutilizados no histórico completo da participação.

| HTTP | Código / retorno | Quando ocorre |
|---|---|---|
| `400` | `ESTADO_ESTUDO_INVALIDO` | Estudo fora de `RECRUTAMENTO` ou `EXECUCAO` |
| `400` | `PARTICIPACAO_INVALIDA` | Participação `RETIRADA` |
| `400` | `TRANSICAO_VISITA_INVALIDA` | Visita ainda `AGENDADA`, destino `AGENDADA`, destino igual à situação atual ou realização/ausência de visita futura |
| `400` | `VALIDACAO_INVALIDA` | `situacao` ou `justificativa` inválidas, ou motivo incompatível com a nova situação |
| `400` | `CORRECAO_BLOQUEADA` | Visita com resultado de atividade já registrado |
| `401` | Não autenticado | Sessão ausente ou inválida |
| `403` | Acesso negado | Perfil sem permissão ou CSRF ausente/inválido |
| `404` | `RECURSO_NAO_ENCONTRADO` | Estudo, participação ou visita inexistente ou fora do vínculo da rota |

### Encerramento de estudo com pendências (regra RF07)

Na transição `EXECUCAO` → `ENCERRADO`, o backend primeiro conta os pedidos pendentes de reagendamento e retirada. Se houver algum, bloqueia o encerramento com **HTTP `400` e código `SOLICITACOES_PENDENTES`**, com a mensagem `O estudo possui N pedido(s) de reagendamento e M pedido(s) de retirada pendente(s).`, incluindo sempre as duas quantidades.

Somente quando não há solicitações pendentes, o backend verifica as visitas `AGENDADA` e pode bloquear com **HTTP `400` e código `VISITAS_PENDENTES`**. A ordem é necessária porque um pedido de reagendamento pendente sempre implica uma visita `AGENDADA`; se as visitas fossem verificadas primeiro, `SOLICITACOES_PENDENTES` não apareceria nesse caso. Visitas previstas no protocolo que ainda não foram agendadas não entram na contagem. A mensagem de `VISITAS_PENDENTES` informa a quantidade e os IDs dos participantes envolvidos, sem repetir participantes.

### Consultar resultados da visita (RF14)

`GET /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/resultados`

Lista os resultados de atividades registrados na visita, para uso na tela de acompanhamento. É uma consulta somente de leitura, permitida ao **coordenador vinculado ao estudo**. O backend valida o estudo, a participação, a visita e o vínculo do protocolo antes de consultar os resultados.

Os registros são ordenados pelo `atividadePrevistaId` crescente e, em caso de empate, pelo `id` do resultado. A resposta é um **array de `ResultadoAtividadeResposta`**, com os mesmos campos dos resultados cadastrados ou editados. Quando a visita existe e não há resultados registrados, a resposta é `200` com `[]`, e não `404`.

A consulta pode ser feita mesmo se o estudo estiver `ENCERRADO`, a participação estiver `RETIRADA` ou a visita não estiver `REALIZADA`. Essas condições restringem o cadastro e a edição, mas não a leitura de dados existentes. Não é necessário enviar corpo nem token CSRF.

Resposta `200` com resultados (exemplo ilustrativo):

```json
[
  {
    "id": 701,
    "visitaAgendadaId": 501,
    "atividadePrevistaId": 31,
    "descricaoAtividade": "Avaliação inicial",
    "texto": "Resultado fictício da avaliação",
    "registradoPorId": 12,
    "registradoEm": "2026-11-16T15:10:00Z",
    "atualizadoPorId": null,
    "atualizadoEm": null
  }
]
```

Resposta `200` para visita sem resultados:

```json
[]
```

| HTTP | Código / retorno | Quando ocorre |
|---|---|---|
| `200` | Lista de resultados, inclusive `[]` | Visita válida e consulta autorizada |
| `401` | Não autenticado | Sessão ausente ou inválida |
| `403` | Acesso negado | Perfil diferente de coordenador |
| `404` | `RECURSO_NAO_ENCONTRADO` | Estudo não vinculado ao coordenador, visita inexistente ou vínculo de participação/protocolo incorreto |

### Registrar resultado de atividade (RF14)

`POST /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/resultados`

Requisição:

```json
{
  "atividadePrevistaId": 31,
  "texto": "Resultado fictício da avaliação"
}
```

O cadastro é exclusivo do coordenador vinculado ao estudo. O estudo deve estar em `RECRUTAMENTO` ou `EXECUCAO`, a participação deve estar `ATIVA` e a visita deve estar `REALIZADA`. A atividade precisa pertencer à visita prevista associada à visita agendada. O resultado deve ter de 1 a 1.000 caracteres após remover os espaços das pontas. O preenchimento pode ser parcial, com no máximo um resultado por atividade prevista em cada visita. Depois do primeiro resultado, a correção da situação da visita é bloqueada.

Resposta `201`:

```json
{
  "id": 701,
  "visitaAgendadaId": 501,
  "atividadePrevistaId": 31,
  "descricaoAtividade": "Avaliação inicial",
  "texto": "Resultado fictício da avaliação",
  "registradoPorId": 12,
  "registradoEm": "2026-11-16T15:10:00Z",
  "atualizadoPorId": null,
  "atualizadoEm": null
}
```

### Editar resultado (RF14)

`PUT /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}/resultados/{resultadoId}`

Requisição:

```json
{
  "texto": "Resultado fictício corrigido"
}
```

A edição altera apenas o campo `texto`, sem trocar a atividade prevista ou excluir o resultado. Exige coordenador vinculado, estudo em `RECRUTAMENTO` ou `EXECUCAO`, participação `ATIVA` e visita `REALIZADA`. O resultado precisa pertencer à visita informada na URL. O texto continua obrigatório, com 1 a 1.000 caracteres depois de remover os espaços das pontas.

Os campos `registradoPorId` e `registradoEm` permanecem com os valores do cadastro. Os campos `atualizadoPorId` e `atualizadoEm` identificam a última edição. **A entidade atual não guarda versões anteriores do texto:** ao editar, o campo `texto` passa a conter o valor atualizado.

Resposta `200`:

```json
{
  "id": 701,
  "visitaAgendadaId": 501,
  "atividadePrevistaId": 31,
  "descricaoAtividade": "Avaliação inicial",
  "texto": "Resultado fictício corrigido",
  "registradoPorId": 12,
  "registradoEm": "2026-11-16T15:10:00Z",
  "atualizadoPorId": 12,
  "atualizadoEm": "2026-11-17T20:05:00Z"
}
```

**Erros do cadastro e da edição de resultados (RF14)**

| HTTP | Código / retorno | Quando ocorre |
|---|---|---|
| `400` | `ESTADO_ESTUDO_INVALIDO` | Estudo fora de `RECRUTAMENTO` ou `EXECUCAO` |
| `400` | `PARTICIPACAO_INVALIDA` | Participação `RETIRADA` |
| `400` | `RESULTADO_INVALIDO` | Visita não realizada ou atividade sem vínculo com a visita prevista |
| `400` | `VALIDACAO_INVALIDA` | Atividade ausente/não positiva no cadastro ou texto ausente, vazio ou com mais de 1.000 caracteres |
| `401` | Não autenticado | Sessão ausente ou inválida |
| `403` | Acesso negado | Perfil sem permissão ou CSRF ausente/inválido |
| `404` | `RECURSO_NAO_ENCONTRADO` | Estudo, visita ou resultado inexistente ou fora dos vínculos da URL |
| `409` | `RESULTADO_JA_REGISTRADO` | Cadastro de resultado duplicado para a mesma visita e atividade |

### Registrar retirada (RF16, implementado)

`POST /estudos/{estudoId}/participacoes/{participacaoId}/retirada`

Requisição:

```json
{
  "motivo": "Participante solicitou a retirada do estudo"
}
```

Somente o **coordenador vinculado ao estudo** registra a retirada, com o estudo em `RECRUTAMENTO` ou `EXECUCAO` e a participação `ATIVA`. O motivo é obrigatório, de 1 a 500 caracteres após remover os espaços das pontas. A participação deve pertencer ao estudo da rota.

A retirada é **irreversível**. Na mesma transação, o backend marca a participação como `RETIRADA` (com data, motivo e responsável) e cancela as visitas `AGENDADA` da participação, com o motivo automático "Retirada do participante". Visitas já finalizadas e seus resultados são preservados. A participação continua contando como inclusão histórica, portanto **a vaga não é liberada**. A conta do participante e seus outros estudos não são afetados.

Resposta `200`:

```json
{
  "participacaoId": 120,
  "situacao": "RETIRADA",
  "dataRetirada": "2026-11-16T16:00:00Z",
  "motivoRetirada": "Participante solicitou a retirada do estudo",
  "retiradaPorId": 12
}
```

| HTTP | Código / retorno | Quando ocorre |
|---|---|---|
| `400` | `ESTADO_ESTUDO_INVALIDO` | Estudo fora de `RECRUTAMENTO` ou `EXECUCAO` |
| `400` | `PARTICIPACAO_JA_RETIRADA` | Participação já está `RETIRADA` |
| `400` | `VALIDACAO_INVALIDA` | `motivo` ausente, em branco ou acima de 500 caracteres, com erro de campo em `errosCampos` |
| `401` | Não autenticado | Sessão ausente ou inválida |
| `403` | Acesso negado | Perfil sem permissão ou CSRF ausente ou inválido |
| `404` | `RECURSO_NAO_ENCONTRADO` | Estudo ou participação inexistente ou fora do vínculo da rota |

A retirada direta conclui o pedido de retirada `PENDENTE` da participação, se houver. Quando a retirada vem de um pedido sem motivo, `motivoRetirada` recebe o texto automático "Retirada voluntária solicitada pelo participante". Na mesma transação, os pedidos de reagendamento `PENDENTE` da participação são cancelados, sem responsável.

### Pedidos de reagendamento no coordenador (RF19, task #4060)

As três operações são exclusivas do **coordenador vinculado ao estudo**. O pesquisador, o participante e o administrador recebem `403`. Um coordenador sem vínculo com o estudo recebe `404`. A listagem e as respostas exigem que tanto o estudo da participação quanto o estudo do protocolo da visita prevista correspondam ao estudo informado na URL. Pedidos com vínculo inconsistente não aparecem na listagem e não podem ser respondidos (`404`).

#### Listar pedidos

`GET /estudos/{estudoId}/solicitacoes-reagendamento`

O parâmetro de consulta `situacao` é opcional. Sem filtro, a consulta retorna todos os pedidos do estudo, inclusive os encerrados. Para exibir apenas os pendentes, usar `?situacao=PENDENTE`. As situações do reagendamento são `PENDENTE`, `APROVADA`, `RECUSADA` e `CANCELADA`.

O filtro usa o enum compartilhado `SituacaoSolicitacao`. Na implementação atual, `CONCLUIDA` também é aceito como valor do filtro, mas pertence ao fluxo de retirada (RF20) e não corresponde a pedidos de reagendamento. Nesse caso, a lista é vazia. Valores que não pertencem ao enum retornam `400` com `REQUISICAO_INVALIDA`.

A lista é ordenada por `solicitadaEm` decrescente e, em caso de empate, por `id` decrescente. A consulta não altera dados, não exige CSRF e retorna `200` com `[]` quando não há pedidos correspondentes. As restrições de estado do estudo, da participação e da visita aplicadas às respostas não impedem a leitura dos pedidos existentes.

Exemplo de resposta `200`:

```json
[
  {
    "id": 601,
    "visitaAgendadaId": 501,
    "visitaPrevistaId": 18,
    "visitaNome": "Visita inicial",
    "participacaoId": 120,
    "participanteId": 45,
    "participanteNome": "Ana Participante",
    "dataHoraOriginal": "2026-11-29T13:30:00Z",
    "dataHoraDesejada": "2026-12-03T17:00:00Z",
    "motivo": "Consulta médica no mesmo horário",
    "situacao": "PENDENTE",
    "solicitadaEm": "2026-11-28T13:30:00Z",
    "respondidaPorId": null,
    "encerradaEm": null,
    "dataHoraAprovada": null,
    "justificativaRecusa": null
  }
]
```

Exemplo de erro `400` para um valor inválido no filtro `situacao`:

```json
{
  "codigo": "REQUISICAO_INVALIDA",
  "mensagem": "Confira o formato e os dados da requisição."
}
```

#### Aprovar pedido

`POST /estudos/{estudoId}/solicitacoes-reagendamento/{solicitacaoId}/aprovacao`

Requisição com sessão e CSRF válidos:

```json
{
  "dataHoraAprovada": "2026-12-04T14:00:00-03:00"
}
```

A data aprovada é obrigatória e pode ser diferente da data desejada pelo participante. Segue a regra de data do RF12: o dia deve ser igual ou posterior a hoje e estar dentro do período do estudo, considerando o fuso `America/Recife`.

O pedido passa para `APROVADA`, com `dataHoraAprovada`, `respondidaPorId` e `encerradaEm` preenchidos. Na mesma transação, o backend altera `dataHora` da visita existente e limpa `presencaConfirmadaEm`, permitindo que o participante confirme a presença para o novo horário. O ID da visita, a visita prevista e a situação `AGENDADA` permanecem os mesmos. `dataHoraOriginal` e `dataHoraDesejada` do pedido são preservadas.

Resposta `200`:

```json
{
  "id": 601,
  "visitaAgendadaId": 501,
  "visitaPrevistaId": 18,
  "visitaNome": "Visita inicial",
  "participacaoId": 120,
  "participanteId": 45,
  "participanteNome": "Ana Participante",
  "dataHoraOriginal": "2026-11-29T13:30:00Z",
  "dataHoraDesejada": "2026-12-03T17:00:00Z",
  "motivo": "Consulta médica no mesmo horário",
  "situacao": "APROVADA",
  "solicitadaEm": "2026-11-28T13:30:00Z",
  "respondidaPorId": 12,
  "encerradaEm": "2026-11-28T15:00:00Z",
  "dataHoraAprovada": "2026-12-04T17:00:00Z",
  "justificativaRecusa": null
}
```

Exemplo de erro `400` quando o pedido já foi respondido ou cancelado:

```json
{
  "codigo": "SOLICITACAO_NAO_PENDENTE",
  "mensagem": "O pedido já foi respondido ou cancelado."
}
```

#### Recusar pedido

`POST /estudos/{estudoId}/solicitacoes-reagendamento/{solicitacaoId}/recusa`

Requisição com sessão e CSRF válidos:

```json
{
  "justificativaRecusa": "Sem disponibilidade no horário solicitado"
}
```

A justificativa é obrigatória e deve ter de 1 a 500 caracteres depois de remover os espaços das pontas. A recusa encerra o pedido como `RECUSADA`, registra a justificativa, o coordenador e o instante de encerramento. Não altera a data, a situação nem a confirmação de presença da visita. `dataHoraAprovada` permanece `null`.

Resposta `200` (alternativa à aprovação do exemplo anterior):

```json
{
  "id": 601,
  "visitaAgendadaId": 501,
  "visitaPrevistaId": 18,
  "visitaNome": "Visita inicial",
  "participacaoId": 120,
  "participanteId": 45,
  "participanteNome": "Ana Participante",
  "dataHoraOriginal": "2026-11-29T13:30:00Z",
  "dataHoraDesejada": "2026-12-03T17:00:00Z",
  "motivo": "Consulta médica no mesmo horário",
  "situacao": "RECUSADA",
  "solicitadaEm": "2026-11-28T13:30:00Z",
  "respondidaPorId": 12,
  "encerradaEm": "2026-11-28T15:00:00Z",
  "dataHoraAprovada": null,
  "justificativaRecusa": "Sem disponibilidade no horário solicitado"
}
```

Exemplo de erro `400` para justificativa ausente ou fora do limite:

```json
{
  "codigo": "JUSTIFICATIVA_RECUSA_INVALIDA",
  "mensagem": "A justificativa deve ter entre 1 e 500 caracteres."
}
```

#### Regras comuns e erros

Para aprovar ou recusar, o pedido precisa estar `PENDENTE`, a visita precisa estar `AGENDADA`, a participação precisa estar `ATIVA` e o estudo precisa estar em `RECRUTAMENTO` ou `EXECUCAO`. Um pedido encerrado não pode ser respondido novamente. Após uma aprovação ou recusa, o participante pode fazer outro pedido para a mesma visita, desde que continue atendendo às regras de criação do pedido.

| HTTP | Código / retorno | Quando ocorre |
|---|---|---|
| `200` | Lista ou pedido atualizado | Consulta, aprovação ou recusa concluída |
| `400` | `REQUISICAO_INVALIDA` | Identificador de rota ou filtro inválido, ou corpo JSON ausente/malformado/incompatível com o tipo esperado |
| `400` | `VALIDACAO_INVALIDA` | `dataHoraAprovada` ausente ou nula |
| `400` | `SOLICITACAO_NAO_PENDENTE` | Pedido já aprovado, recusado ou cancelado |
| `400` | `PARTICIPACAO_INVALIDA` | Participação não está `ATIVA` |
| `400` | `ESTADO_ESTUDO_INVALIDO` | Estudo fora de `RECRUTAMENTO` ou `EXECUCAO` |
| `400` | `TRANSICAO_VISITA_INVALIDA` | Visita não está `AGENDADA` |
| `400` | `DATA_VISITA_INVALIDA` | Dia aprovado anterior a hoje ou fora do período do estudo |
| `400` | `JUSTIFICATIVA_RECUSA_INVALIDA` | Justificativa ausente, nula, em branco ou com mais de 500 caracteres após remover os espaços das pontas |
| `401` | `AUTENTICACAO_NECESSARIA` | Sessão ausente ou inválida |
| `403` | `ACESSO_NEGADO`, `CSRF_INVALIDO` ou `TROCA_SENHA_OBRIGATORIA` | Perfil sem permissão, CSRF ausente/inválido nas operações de escrita, ou troca de senha obrigatória pendente |
| `404` | `RECURSO_NAO_ENCONTRADO` | Estudo inexistente ou sem vínculo com o coordenador, ou pedido inexistente ou fora do estudo da rota |

A aprovação e a recusa bloqueiam o estudo antes de consultar e validar o pedido. Se duas respostas concorrerem para o mesmo pedido, apenas uma é efetivada e a outra retorna `400` com `SOLICITACAO_NAO_PENDENTE`. Se a retirada do participante ocorrer primeiro, o pedido pendente é cancelado e não pode mais ser respondido. Se a resposta ocorrer primeiro, ela é preservada e a retirada cancela a visita ainda `AGENDADA`, conforme RF16. Não são criadas visitas duplicadas.

O aplicativo recebe a resposta pelas consultas de próximas visitas e histórico, no campo `solicitacoesReagendamento`, quando a visita se enquadra nos filtros dessas consultas. A representação do participante continua sem `respondidaPor` e `respondidaPorId`.

### Consultar histórico completo (RF15: implementado)

`GET /estudos/{estudoId}/participacoes/{participacaoId}/historico`

Consulta somente de leitura para o **pesquisador responsável pelo estudo** ou o **coordenador vinculado**. Pode ser realizada com o estudo `ENCERRADO` e com a participação `RETIRADA`. A participação precisa pertencer ao estudo informado na rota.

A resposta `200` contém `participacaoId` e `itens`, uma lista de ocorrências ordenada da mais antiga para a mais recente. O tipo `VISITA` é posicionado pela `dataHora` agendada, e `RETIRADA`, quando presente, pela `dataRetirada`. Visitas ainda `AGENDADA` também são incluídas. Se a participação não tiver visitas nem retirada, `itens` é `[]`.

Cada item possui o campo `tipo`, com os valores `VISITA` ou `RETIRADA`. No OpenAPI, o discriminador `tipo` identifica a variante correspondente. Cada visita contém a situação atual, o motivo (quando aplicável), `registradoPorId`, `registradoPorNome`, `registradoEm`, `presencaConfirmadaEm`, os resultados das atividades e as correções. `presencaConfirmadaEm` contém o instante da confirmação para a data atual da visita ou `null` quando não houve confirmação ou depois de uma mudança de data. Visitas ainda não registradas têm os três campos de registro nulos. Os resultados exibem `atividadePrevistaId`, `descricaoAtividade` e `texto`. As correções exibem as situações anterior e nova, a justificativa, `motivoAnterior`, `motivoNovo`, `corrigidaPorId`, `corrigidaPorNome` e `corrigidaEm`. O item de retirada informa `dataRetirada`, `motivo`, `retiradaPorId` e `retiradaPorNome`.

Exemplo de resposta `200`:

```json
{
  "participacaoId": 120,
  "itens": [
    {
      "tipo": "VISITA",
      "visitaAgendadaId": 501,
      "nomeVisita": "Visita inicial",
      "dataHora": "2026-11-15T13:30:00Z",
      "situacao": "REALIZADA",
      "motivo": null,
      "registradoPorId": 12,
      "registradoPorNome": "Maria Coordenadora",
      "registradoEm": "2026-11-15T14:00:00Z",
      "presencaConfirmadaEm": "2026-11-14T12:00:00Z",
      "resultados": [
        {
          "atividadePrevistaId": 31,
          "descricaoAtividade": "Avaliação inicial",
          "texto": "Resultado fictício"
        }
      ],
      "correcoes": [
        {
          "id": 901,
          "visitaAgendadaId": 501,
          "situacaoAnterior": "AUSENTE",
          "situacaoNova": "REALIZADA",
          "justificativa": "Registro anterior incorreto",
          "motivoAnterior": "Participante não compareceu",
          "motivoNovo": null,
          "corrigidaPorId": 12,
          "corrigidaPorNome": "Maria Coordenadora",
          "corrigidaEm": "2026-11-15T14:05:00Z"
        }
      ]
    },
    {
      "tipo": "RETIRADA",
      "dataRetirada": "2026-11-20T14:00:00Z",
      "motivo": "Retirada solicitada",
      "retiradaPorId": 12,
      "retiradaPorNome": "Maria Coordenadora"
    }
  ]
}
```

| HTTP | Código / retorno | Quando ocorre |
|---|---|---|
| `200` | Histórico da participação | Consulta autorizada, inclusive sem itens |
| `401` | Não autenticado | Sessão ausente ou inválida |
| `403` | Acesso negado | Administrador, participante ou outro perfil sem permissão |
| `404` | `RECURSO_NAO_ENCONTRADO` | Estudo ou participação inexistente ou fora do vínculo do pesquisador ou coordenador |

Este endpoint não exige CSRF, pois não modifica dados. O histórico completo de gestão não deve ser confundido com `GET /participante/visitas/historico` (RF18), que é limitado aos dados de comparecimento do próprio participante.

## Rotas do aplicativo (RF17 e RF18: implementadas)

Estas consultas se baseiam na sessão e não recebem identificador de participante na URL: a conta vem do cookie de sessão. Os `GET` exigem perfil `PARTICIPANTE`, são somente leitura e não exigem CSRF. As ações `POST` do RF19 exigem CSRF. O participante só acessa os próprios dados.

| Método | Caminho | Conteúdo |
|---|---|---|
| GET | `/participante/estudos` | Estudos em que está incluído, inclusive os retirados, em ordem crescente do id da participação, com `dataInclusao` e `dataRetirada` |
| GET | `/participante/visitas/proximas` | Visitas `AGENDADA` com dia de hoje em diante (fuso `America/Recife`), em ordem crescente de data |
| GET | `/participante/visitas/historico` | Visitas `REALIZADA`, `AUSENTE` e `CANCELADA`, da mais recente para a mais antiga |

Nas duas consultas de visitas, `estudoId` é um parâmetro de consulta opcional (`?estudoId=30`). Se o estudo não estiver entre as participações da conta, a resposta é `404`, sem revelar se ele existe. Um valor não numérico retorna `400`.

Uma visita `AGENDADA` cuja data já passou continua pendente: não aparece nas próximas nem no histórico até o coordenador registrá-la.

### Confirmar presença e pedir reagendamento (RF19)

`POST /participante/visitas/{visitaId}/confirmacao`

Perfil permitido: `PARTICIPANTE`, somente para uma visita da própria participação. Exige CSRF no cabeçalho `X-CSRF-TOKEN`. O corpo da requisição fica vazio. A confirmação não registra a visita como realizada nem altera sua situação ou data.

Resposta `200`:

```json
{
  "visitaAgendadaId": 501,
  "estudoId": 30,
  "tituloEstudo": "Estudo de acompanhamento",
  "nomeVisita": "Visita inicial",
  "dataHora": "2026-11-29T13:30:00Z",
  "situacao": "AGENDADA",
  "presencaConfirmadaEm": "2026-11-28T13:30:00Z"
}
```

| HTTP | Código | Situação |
|---|---|---|
| `400` | `PARTICIPACAO_INVALIDA` | Participação não está `ATIVA` |
| `400` | `ESTADO_ESTUDO_INVALIDO` | Estudo fora de recrutamento ou execução |
| `400` | `TRANSICAO_VISITA_INVALIDA` | Visita não está `AGENDADA` ou já passou |
| `400` | `REQUISICAO_INVALIDA` | Identificador da visita com formato inválido |
| `401` | `AUTENTICACAO_NECESSARIA` | Sessão ausente ou inválida |
| `403` | `ACESSO_NEGADO`, `CSRF_INVALIDO` ou `TROCA_SENHA_OBRIGATORIA` | Perfil sem permissão, CSRF ausente ou inválido, ou troca de senha obrigatória pendente |
| `404` | `RECURSO_NAO_ENCONTRADO` | Visita não pertence à conta autenticada |

Exemplo de erro `400` para uma visita que não está mais agendada:

```json
{
  "codigo": "TRANSICAO_VISITA_INVALIDA",
  "mensagem": "A visita precisa estar agendada e ser futura."
}
```

`POST /participante/visitas/{visitaId}/reagendamentos`

Perfil permitido: `PARTICIPANTE`, somente para uma visita da própria participação. Exige CSRF no cabeçalho `X-CSRF-TOKEN`.

Requisição:

```json
{
  "dataHoraDesejada": "2026-12-03T14:00:00-03:00",
  "motivo": "Consulta médica no mesmo horário"
}
```

Resposta `201`:

```json
{
  "id": 601,
  "situacao": "PENDENTE",
  "dataHoraOriginal": "2026-11-29T13:30:00Z",
  "dataHoraDesejada": "2026-12-03T17:00:00Z",
  "motivo": "Consulta médica no mesmo horário",
  "solicitadaEm": "2026-11-28T13:30:00Z",
  "dataHoraAprovada": null,
  "justificativaRecusa": null,
  "encerradaEm": null
}
```

O pedido não altera `dataHora` nem `presencaConfirmadaEm` da visita. A data desejada segue a regra do RF12 no fuso `America/Recife`, inclusive hoje e os limites `dataInicio` e `dataFim` do estudo. O motivo é opcional e pode ter até 500 caracteres depois da retirada dos espaços das pontas.

| HTTP | Código | Situação |
|---|---|---|
| `400` | `PARTICIPACAO_INVALIDA` | Participação retirada |
| `400` | `ESTADO_ESTUDO_INVALIDO` | Estudo fora de recrutamento ou execução |
| `400` | `TRANSICAO_VISITA_INVALIDA` | Visita não está `AGENDADA` ou já passou |
| `400` | `DATA_VISITA_INVALIDA` | Data desejada anterior a hoje ou fora do período do estudo |
| `400` | `VALIDACAO_INVALIDA` | Data desejada ausente ou motivo com mais de 500 caracteres |
| `400` | `REQUISICAO_INVALIDA` | Identificador da visita inválido ou corpo ausente/malformado |
| `404` | `RECURSO_NAO_ENCONTRADO` | Visita fora da conta autenticada |
| `409` | `SOLICITACAO_JA_PENDENTE` | Já existe pedido pendente para a visita |

Exemplo de erro `409`:

```json
{
  "codigo": "SOLICITACAO_JA_PENDENTE",
  "mensagem": "Já existe um pedido de reagendamento pendente para esta visita."
}
```

Nas consultas `GET /participante/visitas/proximas` e `GET /participante/visitas/historico`, cada visita inclui `presencaConfirmadaEm` e `solicitacoesReagendamento`. Os pedidos são ordenados do mais recente para o mais antigo e incluem pedidos encerrados. A lista fica vazia quando não há pedidos. As respostas nunca incluem `respondidaPor` ou `respondidaPorId`.

Da visita, o app não recebe resultados, motivo de cancelamento ou ausência, justificativas de correção nem dados de quem registrou. Em `solicitacoesReagendamento`, o participante recebe `motivo`, informado por ele no pedido, e `justificativaRecusa`, informada pelo coordenador ao recusar. `respondidaPor` nunca é devolvido. Participante retirado continua vendo o estudo com `situacaoParticipacao` igual a `RETIRADA`; suas visitas pendentes foram canceladas na retirada e aparecem no histórico como `CANCELADA`.

| HTTP | Situação |
|---|---|
| `200` | Consulta concluída; lista vazia quando não há dados |
| `400` | `estudoId` com formato inválido |
| `401` | Sessão ausente, expirada ou conta desativada |
| `403` | Perfil diferente de participante |
| `404` | `estudoId` sem participação da conta autenticada |

Exemplo de `GET /participante/estudos`:

```json
[
  {
    "estudoId": 30,
    "titulo": "Estudo de acompanhamento",
    "objetivo": "Objetivo fictício",
    "estado": "EXECUCAO",
    "dataInicio": "2026-11-01",
    "dataFim": "2026-12-01",
    "situacaoParticipacao": "ATIVA",
    "dataInclusao": "2026-11-10T12:00:00Z",
    "dataRetirada": null,
    "solicitacoesRetirada": [
      {
        "id": 701,
        "situacao": "PENDENTE",
        "motivo": "Mudança de cidade",
        "solicitadaEm": "2026-11-28T13:30:00Z",
        "encerradaEm": null
      }
    ]
  }
]
```

`dataInclusao` é o instante em que a participação foi incluída no estudo. O campo é histórico e também permanece disponível quando `situacaoParticipacao` é `RETIRADA`.

`dataRetirada` é o instante em que o coordenador registrou a retirada (RF16). É `null` enquanto `situacaoParticipacao` é `ATIVA` e não depende da existência de um pedido em `solicitacoesRetirada`.

`solicitacoesRetirada` contém os pedidos da participação, do mais recente ao mais antigo, incluindo os encerrados. Cada item contém `id`, `situacao`, `motivo`, `solicitadaEm` e `encerradaEm`; a lista fica vazia quando não há pedidos. O app nunca recebe `respondidaPor` nem `respondidaPorId`.

Exemplo de `GET /participante/visitas/proximas`:

```json
[
  {
    "visitaAgendadaId": 501,
    "estudoId": 30,
    "tituloEstudo": "Estudo de acompanhamento",
    "nomeVisita": "Visita inicial",
    "dataHora": "2027-02-20T13:30:00Z",
    "presencaConfirmadaEm": "2026-11-28T13:30:00Z",
    "solicitacoesReagendamento": []
  }
]
```

Exemplo de `GET /participante/visitas/historico`:

```json
[
  {
    "visitaAgendadaId": 499,
    "estudoId": 30,
    "tituloEstudo": "Estudo de acompanhamento",
    "nomeVisita": "Visita anterior",
    "dataHora": "2026-11-10T13:30:00Z",
    "situacao": "REALIZADA",
    "presencaConfirmadaEm": "2026-11-09T13:30:00Z",
    "solicitacoesReagendamento": []
  }
]
```

### Pedir retirada voluntária (RF20)

`POST /participante/estudos/{estudoId}/retirada-solicitacoes`

Perfil permitido: `PARTICIPANTE`, somente para uma participação da própria conta. Exige CSRF no cabeçalho `X-CSRF-TOKEN`. O corpo é opcional, assim como o campo `motivo`; ausência de corpo, `{}` ou motivo só com espaços representam um pedido sem justificativa.

Requisição:

```json
{
  "motivo": "Mudança de cidade"
}
```

Resposta `201`:

```json
{
  "id": 701,
  "situacao": "PENDENTE",
  "motivo": "Mudança de cidade",
  "solicitadaEm": "2026-11-28T13:30:00Z",
  "encerradaEm": null
}
```

Exemplo de erro `409`:

```json
{
  "codigo": "SOLICITACAO_JA_PENDENTE",
  "mensagem": "Já existe um pedido de retirada pendente para esta participação."
}
```

Se duas solicitações concorrentes tentarem criar o primeiro pedido pendente, a
restrição única do banco mantém o mesmo código `SOLICITACAO_JA_PENDENTE`, com a
mensagem genérica `Já existe um pedido pendente.`.

O pedido não efetiva a retirada. A participação precisa estar `ATIVA`, o estudo precisa estar em `RECRUTAMENTO` ou `EXECUCAO`, e não pode haver outro pedido `PENDENTE` para a participação. O motivo informado pode ter até 500 caracteres depois de remover os espaços das pontas.

| HTTP | Código | Situação |
|---|---|---|
| `400` | `PARTICIPACAO_INVALIDA` | Participação não está `ATIVA` |
| `400` | `ESTADO_ESTUDO_INVALIDO` | Estudo fora de recrutamento ou execução |
| `400` | `VALIDACAO_INVALIDA` | Motivo acima de 500 caracteres, com erro de campo em `errosCampos` |
| `400` | `REQUISICAO_INVALIDA` | Identificador do estudo inválido ou corpo JSON malformado |
| `401` | Não autenticado | Sessão ausente ou inválida |
| `403` | `ACESSO_NEGADO`, `CSRF_INVALIDO` ou `TROCA_SENHA_OBRIGATORIA` | Perfil sem permissão, CSRF ausente ou inválido, ou troca de senha obrigatória pendente |
| `404` | `RECURSO_NAO_ENCONTRADO` | Estudo sem participação da conta autenticada |
| `409` | `SOLICITACAO_JA_PENDENTE` | Já existe pedido pendente para a participação |

### Pedidos de retirada no coordenador (RF20)

O coordenador vinculado lista os pedidos do estudo em `GET /estudos/{estudoId}/solicitacoes-retirada`. O parâmetro `situacao` é opcional e aceita uma situação de `SituacaoSolicitacao`; um valor inválido retorna `400`. Como o enum é compartilhado, `APROVADA`, `RECUSADA` e `CANCELADA` também são aceitas, mas retornam uma lista vazia neste fluxo. A lista é ordenada da solicitação mais recente para a mais antiga e inclui os dados da participação e do participante.

Resposta `200`:

```json
[
  {
    "id": 701,
    "participacaoId": 120,
    "participanteId": 9,
    "participanteNome": "Participante Fictício",
    "motivo": "Mudança de cidade",
    "situacao": "PENDENTE",
    "solicitadaEm": "2026-11-28T13:30:00Z",
    "respondidaPorId": null,
    "encerradaEm": null
  }
]
```

Exemplo de erro `400` para um filtro `situacao` inválido:

```json
{
  "codigo": "REQUISICAO_INVALIDA",
  "mensagem": "Confira o formato e os dados da requisição."
}
```

Para efetivar o pedido, o coordenador envia `POST /estudos/{estudoId}/solicitacoes-retirada/{solicitacaoId}/conclusao`, com sessão e CSRF válidos, sem corpo. 
A operação usa a retirada do RF16. Na mesma transação, o backend verifica o vínculo do coordenador, se o pedido pertence ao estudo da rota, se está `PENDENTE` e se o estudo está em `RECRUTAMENTO` ou `EXECUCAO`; então marca a participação como `RETIRADA`, cancela as visitas `AGENDADA`, cancela os pedidos de reagendamento `PENDENTE` da participação (situação `CANCELADA`, sem responsável), conclui o pedido e registra o coordenador e o instante de encerramento. Se o pedido não tiver motivo, `motivoRetirada` recebe "Retirada voluntária solicitada pelo participante". Não existe recusa.

Resposta `200`:

```json
{
  "id": 701,
  "participacaoId": 120,
  "participanteId": 9,
  "participanteNome": "Participante Fictício",
  "motivo": "Mudança de cidade",
  "situacao": "CONCLUIDA",
  "solicitadaEm": "2026-11-28T13:30:00Z",
  "respondidaPorId": 12,
  "encerradaEm": "2026-11-28T15:00:00Z"
}
```

Exemplo de erro `400` quando o pedido já foi concluído:

```json
{
  "codigo": "SOLICITACAO_NAO_PENDENTE",
  "mensagem": "O pedido já foi concluído."
}
```

| HTTP | Código | Situação |
|---|---|---|
| `400` | `REQUISICAO_INVALIDA` | Identificador do estudo ou valor do filtro `situacao` inválido |
| `400` | `SOLICITACAO_NAO_PENDENTE` | Pedido já foi concluído |
| `400` | `ESTADO_ESTUDO_INVALIDO` | Estudo fora de recrutamento ou execução |
| `400` | `PARTICIPACAO_JA_RETIRADA` | Participação já está retirada |
| `401` | Não autenticado | Sessão ausente ou inválida |
| `403` | `ACESSO_NEGADO`, `CSRF_INVALIDO` ou `TROCA_SENHA_OBRIGATORIA` | Perfil sem permissão, CSRF ausente ou inválido, ou troca de senha obrigatória pendente |
| `404` | `RECURSO_NAO_ENCONTRADO` | Coordenador não vinculado, ou pedido não pertence ao estudo da rota |

Decisões de contrato desta task: a resposta do coordenador inclui `participanteId` e `participanteNome`; o corpo do pedido do participante é opcional.

## Códigos de erro de RF12 a RF20

Os códigos das operações seguem os cenários de teste e a modelagem. As consultas de gestão utilizam `401` para ausência de sessão, `403` para perfil sem permissão e `404` com `RECURSO_NAO_ENCONTRADO` para recursos inexistentes ou fora do vínculo.

| HTTP | Código / retorno | Situação |
|---|---|---|
| `400` | `PARTICIPACAO_INVALIDA` | Participação retirada ou incompatível com a operação |
| `400` | `PARTICIPACAO_JA_RETIRADA` | Tentativa de retirar novamente uma participação já retirada |
| `400` | `ESTADO_ESTUDO_INVALIDO` | Estudo fora de recrutamento ou execução para escrita |
| `400` | `SOLICITACAO_NAO_PENDENTE` | Responder pedido de reagendamento ou concluir pedido de retirada que não está pendente |
| `400` | `JUSTIFICATIVA_RECUSA_INVALIDA` | Justificativa de recusa ausente, vazia ou acima de 500 caracteres após remover os espaços das pontas |
| `400` | `DATA_VISITA_INVALIDA` | Data anterior ao permitido ou fora do período do estudo |
| `400` | `TRANSICAO_VISITA_INVALIDA` | Registro/reagendamento fora de `AGENDADA`, correção entre situações finais inválida ou realização/ausência antes do dia agendado |
| `400` | `REQUISICAO_INVALIDA` | Identificador de rota ou filtro com formato inválido, ou corpo ausente/malformado/incompatível |
| `400` | `CORRECAO_BLOQUEADA` | Correção impedida por resultados já vinculados à visita |
| `400` | `RESULTADO_INVALIDO` | Visita não realizada ou atividade não pertence à visita prevista |
| `400` | `VALIDACAO_INVALIDA` | Campo obrigatório ausente/vazio, acima do limite ou motivo incompatível com a situação |
| `400` | `SOLICITACOES_PENDENTES` | Estudo em execução não pode ser encerrado enquanto houver pedido pendente; a mensagem informa as quantidades de reagendamento e retirada |
| `400` | `VISITAS_PENDENTES` | Depois de verificar solicitações, estudo em execução não pode ser encerrado enquanto houver visita `AGENDADA` |
| `401` | Conforme autenticação existente | Sessão ausente, inválida ou expirada |
| `403` | Conforme segurança existente | Perfil sem permissão ou CSRF ausente/inválido |
| `404` | `RECURSO_NAO_ENCONTRADO` | Estudo, participação, visita ou resultado não existe ou está fora do vínculo autorizado |
| `409` | `VISITA_JA_AGENDADA` | Já existe visita agendada para a mesma participação e visita prevista |
| `409` | `RESULTADO_JA_REGISTRADO` | Já existe resultado para a mesma visita e atividade |
| `409` | `SOLICITACAO_JA_PENDENTE` | Já existe pedido pendente de reagendamento ou retirada |


## Conferência ao concluir os requisitos restantes

Para novas rotas e ajustes de contrato:

1. Conferir cada caminho, método, corpo, resposta e status HTTP com controllers e DTOs.
2. Conferir perfis, sessão, CSRF e ocultação de recursos fora do vínculo autorizado.
3. Conferir no `/v3/api-docs` que o OpenAPI gerado descreve as operações implementadas, sem rotas apenas planejadas.
4. Conferir se a seção de RF15 permanece coerente com os DTOs e testes.
5. Atualizar [OpenAPI](openapi.md) e os testes do contrato, quando necessário.

As rotas de RF12 a RF20 estão implementadas no backend, incluindo o histórico completo de gestão (RF15, task #3959), as consultas individuais e os pedidos de reagendamento e retirada. As regras de acompanhamento desta documentação foram ajustadas na task #4058. As anotações OpenAPI das operações estão no código; a integração das telas web é uma etapa independente.

A revisão consolidada do contrato RF19 ao RF22 está registrada na task #4059. Este documento registra o contrato implementado do RF19 nas tasks #4056 e #4060, do RF20 na task #4057 e os ajustes de regras da task #4058.
