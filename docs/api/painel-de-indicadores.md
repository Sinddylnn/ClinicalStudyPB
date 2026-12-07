# Contrato do painel de indicadores e do relatório (RF21 e RF22)

> **Estado em 30/11/2026:** painel de indicadores (RF21, task #4061) e geração do relatório PDF (RF22, task #4062) implementados no backend.

## Perfis e permissões

A consulta dos indicadores e a geração do relatório são permitidas ao pesquisador responsável pelo estudo
e ao coordenador vinculado.

As rotas exigem sessão autenticada pelo cookie `JSESSIONID`.
Por serem operações de leitura, não exigem token CSRF.

## Consultar indicadores (RF21: implementado)

`GET /estudos/{estudoId}/indicadores`

Retorna as contagens de candidatos, participantes e visitas
do estudo informado.

### Regras de contagem

| Campo | Regra |
|---|---|
| `totalCandidatos` | Todos os candidatos cadastrados no estudo |
| `totalIncluidos` | Total histórico de participações, incluindo as retiradas |
| `participantesAtivos` | Participações com situação `ATIVA` |
| `participantesRetirados` | Participações com situação `RETIRADA` |
| `visitasRealizadas` | Visitas com situação `REALIZADA` |
| `visitasPendentes` | Visitas com situação `AGENDADA`, independentemente da data |

Visitas ausentes e canceladas não são contabilizadas como
realizadas ou pendentes.

Estudos sem registros retornam os indicadores com valor zero.
A consulta permanece disponível para estudos encerrados,
desde que o usuário possua vínculo autorizado.

### Exemplo de resposta (200)

```json
{
  "estudoId": 10,
  "totalCandidatos": 8,
  "totalIncluidos": 5,
  "participantesAtivos": 3,
  "participantesRetirados": 2,
  "visitasRealizadas": 7,
  "visitasPendentes": 4
}
```

### Respostas HTTP

| HTTP | Código de erro | Situação |
|---|---|---|
| `200` | — | Indicadores consultados com sucesso |
| `400` | `REQUISICAO_INVALIDA` | Identificador do estudo com formato inválido |
| `401` | `AUTENTICACAO_NECESSARIA` | Sessão ausente ou inválida |
| `403` | `ACESSO_NEGADO` ou `TROCA_SENHA_OBRIGATORIA` | Perfil sem permissão ou troca de senha obrigatória pendente |
| `404` | `RECURSO_NAO_ENCONTRADO` | Estudo inexistente ou fora do vínculo autorizado |

Exemplo de erro `400` para identificador do estudo com formato inválido:

```json
{
  "codigo": "REQUISICAO_INVALIDA",
  "mensagem": "Confira o formato e os dados da requisição."
}
```

## Gerar relatório PDF (RF22: implementado)

`GET /estudos/{estudoId}/relatorio`

Gera o relatório do estudo informado em memória, sem gravar arquivos no servidor.
Utiliza a mesma consulta autorizada e as mesmas seis contagens da RF21,
incluindo estudos encerrados e estudos sem registros. A identificação, o estado
e as contagens são obtidos em uma transação de leitura com isolamento
`REPEATABLE_READ`.

### Conteúdo do relatório

- Identificador e título do estudo.
- Estado atual do estudo em linguagem legível: Planejamento, Recrutamento, Execução ou Encerrado.
- Data e hora de geração em UTC no formato `dd/MM/aaaa HH:mm (UTC)` (ex.: `30/11/2026 13:14 (UTC)`).
- Total de candidatos e de incluídos, participantes ativos e retirados.
- Visitas realizadas e pendentes, conforme as regras da RF21.

O PDF utiliza páginas A4, com quebra de linhas para títulos longos. Caracteres
não representáveis pela fonte são identificados por seu código Unicode
(ex.: `[U+1F600]`). Não inclui dados individuais dos participantes.

### Resposta de sucesso (200)

Exemplo de cabeçalhos para o estudo de identificador 10:

```http
HTTP/1.1 200 OK
Content-Type: application/pdf
Content-Disposition: attachment; filename="relatorio-estudo-10.pdf"
Cache-Control: no-store
```

O corpo contém os bytes do PDF, não um objeto JSON nem uma string Base64.
O cabeçalho `Content-Length` informa o tamanho do arquivo em bytes.

### Respostas HTTP

| HTTP | Código de erro | Situação |
|---|---|---|
| `200` | — | Relatório PDF gerado com sucesso |
| `400` | `REQUISICAO_INVALIDA` | Identificador do estudo com formato inválido |
| `401` | `AUTENTICACAO_NECESSARIA` | Sessão ausente ou inválida |
| `403` | `ACESSO_NEGADO` ou `TROCA_SENHA_OBRIGATORIA` | Perfil sem permissão ou troca de senha obrigatória pendente |
| `404` | `RECURSO_NAO_ENCONTRADO` | Estudo inexistente ou fora do vínculo autorizado |
| `500` | `ERRO_INTERNO` | Falha interna na geração do PDF |

As respostas de erro seguem o formato JSON `ErroApi`. A mensagem de erro
interno é genérica e não expõe detalhes da implementação.

Exemplo de erro `500` quando ocorre uma falha interna durante a geração do PDF:

```json
{
  "codigo": "ERRO_INTERNO",
  "mensagem": "Ocorreu um erro interno. Tente novamente."
}
```

### Integração com a web

Enviar o cookie de sessão e aceitar tanto `application/pdf` quanto
`application/json`. No Axios, configurar `responseType: 'blob'`, manter
`withCredentials: true` e enviar `Accept: application/pdf, application/json`.
Em caso de sucesso, utilizar o blob para o download.

Na web, o interceptor de respostas em `web/src/api/cliente.ts` chama
`converterErro` (`web/src/api/erros.ts`) antes de devolver a falha à tela.
Como `responseType: 'blob'` também se aplica às respostas de erro, a integração
precisa decodificar o blob JSON antes de chamar `converterErro`, preservando
os códigos e mensagens da API e o tratamento de sessão (401/403). Fazer a
conversão somente na tela, depois do interceptor atual, não é suficiente.
Esse ajuste pertence à implementação do download na web, não à RF22 do backend.

O CORS expõe `Content-Disposition` às origens autorizadas, permitindo recuperar
o nome do arquivo. Não é necessário enviar token CSRF nesse GET.

## OpenAPI

As operações estão documentadas nos grupos **Painel de indicadores** e
**Relatório do estudo** do Swagger UI.

Consulte também a documentação geral em [OpenAPI](openapi.md).
