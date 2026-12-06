# Sessão e controle de acesso - Sprint 1

O login usa e-mail e senha. O Spring Security confere a conta no PostgreSQL,
compara a senha com o hash BCrypt e guarda a identidade em uma sessão no servidor.
O navegador recebe o cookie `JSESSIONID`, marcado como HttpOnly: o JavaScript
envia o cookie nas requisições, mas não lê seu valor.

Essa implementação segue o Kickoff: sessão, BCrypt, CSRF, origem web restrita,
perfis e bloqueio de contas desativadas. A troca da própria senha e o primeiro acesso
obrigatório complementam RF01, RF02 e RF11. Os endereços abaixo concretizam o contrato
para a integração da web; nomes de endpoints não eram exigências da professora.

## Fluxo para a web

1. Consultar `GET /auth/csrf` antes do login e guardar `token` e `headerName`.
2. Enviar `POST /auth/login` com JSON `{ "email": "...", "senha": "..." }`,
   o cookie e o token no cabeçalho indicado pela resposta anterior.
3. Após o sucesso, consultar novamente `GET /auth/csrf`, pois o login renova a sessão
   e descarta a proteção CSRF anterior.
4. Consultar `GET /auth/sessao` ao recarregar a página para recuperar a identificação.
5. Se o login ou a consulta da sessão retornar `deveTrocarSenha: true`, a web deve
   redirecionar para `/conta/senha` e manter somente a opção de sair. Enviar
   `PUT /auth/senha` com a senha atual, a nova senha, o cookie e o CSRF.
   A confirmação da nova senha é validada na interface e não vai para a API.
6. Após a troca, atualizar os dados da sessão com a resposta `200`, que traz
   `deveTrocarSenha: false`, e liberar a navegação conforme o perfil, sem novo login.
   Ao receber `403 TROCA_SENHA_OBRIGATORIA`, a web deve redirecionar para a troca.
7. Enviar o token CSRF nas operações POST, PUT, PATCH e DELETE, incluindo o logout.
8. Para sair, enviar `POST /auth/logout`. Depois, limpar os dados da sessão na tela.
   Para entrar novamente, começar pelo primeiro passo.

No `fetch`, usar `credentials: "include"` em todas essas chamadas. No Axios,
usar `withCredentials: true`. Não é necessário enviar um cabeçalho Authorization.
O token CSRF protege requisições de alteração; ele não substitui a senha nem o cookie.

## Contrato HTTP

| Método e endereço | Entrada | Resposta de sucesso |
|---|---|---|
| `GET /auth/csrf` | Nenhuma | `200` com `token` e `headerName` |
| `POST /auth/login` | JSON com `email` e `senha`, cookie e CSRF | `200` com `id`, `nome`, `email`, `perfil` e `deveTrocarSenha` |
| `GET /auth/sessao` | Cookie da sessão autenticada | `200` com os mesmos dados públicos do login |
| `PUT /auth/senha` | JSON com `senhaAtual` e `novaSenha`, cookie e CSRF | `200` com os mesmos dados públicos da sessão e `deveTrocarSenha: false` |
| `POST /auth/logout` | Cookie e CSRF | `204`, sem corpo; sessão invalidada no servidor |

Os retornos nunca incluem senha ou hash. E-mails são consultados sem distinguir
maiúsculas e espaços nas pontas, seguindo a restrição criada por Luiz no banco.
A senha é preservada exatamente como foi digitada. BCrypt admite até 72 bytes;
uma senha de login acima desse limite é recusada, inclusive quando houver acentos.

| Situação | HTTP | Código JSON |
|---|---|---|
| Campos de login ou troca de senha inválidos | `400` | `VALIDACAO_INVALIDA`, com `errosCampos` |
| Senha atual incorreta na troca | `400` | `SENHA_ATUAL_INCORRETA` |
| Nova senha igual à atual | `400` | `SENHA_NOVA_IGUAL_ATUAL` |
| Alteração de e-mail de participante com participação | `400` | `EMAIL_COM_VINCULOS` |
| E-mail não cadastrado, senha errada ou conta desativada no login | `401` | `CREDENCIAIS_INVALIDAS` |
| Consulta protegida sem sessão válida | `401` | `AUTENTICACAO_NECESSARIA` |
| Perfil sem permissão | `403` | `ACESSO_NEGADO` |
| Acesso a rota não liberada enquanto a troca está pendente | `403` | `TROCA_SENHA_OBRIGATORIA` |
| Alteração sem CSRF ou com token inválido | `403` | `CSRF_INVALIDO` |

A verificação CSRF acontece antes do login. Por isso, um POST sem o token pode
receber `403` mesmo sem estar autenticado. Um preflight de origem não permitida
é recusado pelo filtro CORS, que pode responder sem o corpo JSON da API.

## Troca de senha e primeiro acesso (RF01, RF02 e RF11)

Qualquer perfil autenticado pode trocar a própria senha, inclusive sem pendência.
A conta é identificada pela sessão, não por um ID enviado no corpo da requisição.
A nova senha deve ser diferente da atual, ter pelo menos 8 caracteres, não ser
formada apenas por espaços e ter no máximo 72 bytes em UTF-8. A senha atual deve
ser informada e conferir com o hash BCrypt armazenado. Nenhuma senha é normalizada.

Exemplo de entrada de `PUT /auth/senha`:

```json
{
  "senhaAtual": "senha-inicial-123",
  "novaSenha": "nova-senha-456"
}
```

Exemplo de resposta `200` (os mesmos cinco campos do login e de `/auth/sessao`):

```json
{
  "id": 1,
  "nome": "Pessoa fictícia",
  "email": "pesquisador@example.test",
  "perfil": "PESQUISADOR",
  "deveTrocarSenha": false
}
```

Contas criadas pelo administrador (`POST /usuarios`) começam com a pendência
ativa. A migração V14 acrescenta `deve_trocar_senha BOOLEAN NOT NULL DEFAULT FALSE`
à tabela `usuarios`; contas existentes e de demonstração ficam sem pendência.
A edição administrativa não altera esse campo, e a resposta de gestão de usuários
não o expõe. A pendência é informada no login e na consulta da sessão.

Enquanto a pendência estiver ativa, o filtro bloqueia as demais rotas com
`403 TROCA_SENHA_OBRIGATORIA`. Permanecem disponíveis, respeitando a autenticação
e o CSRF aplicáveis:

- `GET /auth/csrf` e `GET /auth/sessao`;
- `PUT /auth/senha`;
- `POST /auth/login` e `POST /auth/logout`;
- `GET /v3/api-docs`, `GET /v3/api-docs.yaml` e `GET /v3/api-docs/**`;
- `GET /swagger-ui.html` e `GET /swagger-ui/**`.

O login permite entrar com outra conta sem logout prévio, mediante credenciais
válidas e CSRF. A documentação pública continua acessível, sem liberar as
operações protegidas. O bloqueio é aplicado no backend, inclusive em sessões já abertas.

Na troca bem-sucedida, o novo hash BCrypt é persistido e a pendência é removida.
A sessão atual continua válida; as outras sessões da mesma conta não são encerradas
pela troca e seguem o prazo de 30 minutos de inatividade (D05, padrão configurado).
Não há redefinição pelo administrador nem recuperação por e-mail nesta entrega.
Se a senha atual estiver incorreta, o retorno é `400`, não `401`, para não confundir
o erro com sessão expirada. A pendência permanece e a sessão continua aberta.
No mobile, o cliente deve reconsultar `/auth/sessao` ao receber o novo `403`.
A implementação das telas e dos redirecionamentos é responsabilidade dos clientes.

## Permissões das rotas implementadas na Sprint 1

| Operação | Perfil permitido |
|---|---|
| Gestão em `/usuarios` e seus subendereços | Administrador |
| `POST /estudos` | Pesquisador |
| `GET /estudos` | Pesquisador: próprios estudos; coordenador: estudos vinculados |
| `GET /estudos/coordenadores` | Pesquisador; retorna ID e nome de coordenadores ativos |
| `PUT /estudos/{id}/coordenador` | Somente o pesquisador responsável pelo estudo; exige CSRF |
| Consulta da própria sessão | Qualquer perfil autenticado |
| `PUT /auth/senha` (complemento da Release 2) | Qualquer perfil autenticado, somente a própria conta; exige CSRF |

O filtro controla o perfil, enquanto o serviço e o repositório limitam o acesso
pelos vínculos. O responsável de um novo estudo vem do identificador autenticado,
nunca de um valor livre do formulário. O coordenador só recebe os estudos ligados
à própria conta; sem vínculos, recebe `[]`. Não existe consulta individual
`GET /estudos/{id}` nesta entrega.

O coordenador pode ser escolhido no cadastro ou atribuído/substituído depois pelo
pesquisador responsável. Ao tentar alterar um estudo alheio, a API retorna `404`.
Coordenador inativo ou de outro perfil resulta em `400 COORDENADOR_INVALIDO`;
conta inexistente resulta em `404`. A seleção retorna só ID e nome, preservando
os dados administrativos. Consulte exemplos no [guia do OpenAPI](openapi.md).

Na gestão de usuários, uma mudança de perfil incompatível com estudos existentes
é rejeitada com `400 PERFIL_COM_VINCULOS`. A desativação continua preservando os
vínculos, mas impede que essa conta use o sistema ou seja escolhida em nova atribuição.
A troca de e-mail de conta com participação em estudo, inclusive retirada, é recusada
com `400 EMAIL_COM_VINCULOS`. A comparação ignora maiúsculas e espaços nas pontas.
Nome e perfil seguem editáveis conforme as regras existentes; pesquisador,
coordenador e participante sem participação podem alterar o e-mail.

A conta é relida por identificador nas requisições autenticadas. Desativação encerra
o acesso na próxima requisição; mudança de perfil atualiza as permissões da sessão.
Isso preserva o reconhecimento da conta mesmo depois de alterar seu e-mail.
Rotas novas precisam ser incluídas na política de acesso, pois a regra final nega
operações que ainda não foram autorizadas.

## Ambiente local

Configurar estas variáveis no terminal ou na configuração de execução do IntelliJ:

```text
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/clinicalstudypb
SPRING_DATASOURCE_USERNAME=clinicalstudypb
SPRING_DATASOURCE_PASSWORD=senha_definida_no_seu_banco
WEB_ORIGINS=http://localhost:5173
SESSION_COOKIE_SECURE=false
SESSION_TIMEOUT=30m
```

Endereço, usuário e senha devem corresponder ao PostgreSQL preparado pela equipe.
O Kickoff fixa PostgreSQL 17.11. `.env.example` documenta os nomes; copiar esse arquivo
para `.env` não faz o Spring carregá-lo automaticamente.

O Flyway aplica as migrações e o Hibernate valida a estrutura, sem recriar tabelas.
Para testar credenciais reais, a preparação dos dados deve fornecer uma conta ativa
com senha codificada pelo bean `PasswordEncoder`. Essa mesma instância deve ser usada
na gestão de usuários de Luiz ao cadastrar ou trocar uma senha.

O prazo de 30 minutos sem atividade e a origem Vite são padrões locais configuráveis.
Usar `localhost` de forma consistente na web e na API, sem alternar com `127.0.0.1`.
Para mais de uma origem permitida, separar os endereços completos por vírgula.
Em uma execução com HTTPS, definir `SESSION_COOKIE_SECURE=true`. O cookie usa
SameSite=Lax; uma implantação futura em sites diferentes exige revisar esse arranjo.

As sessões ficam em memória: reiniciar o backend exige novo login.

## Conferir o fluxo manualmente

Também é possível usar a página Swagger do backend seguindo o
[guia de OpenAPI](openapi.md). Os passos abaixo usam `curl` e o mesmo contrato.

Com o backend e o PostgreSQL ligados, começar por:

```bash
curl -i -c /tmp/clinical-cookies.txt http://localhost:8080/auth/csrf
```

Copiar o `token` retornado. O arquivo guarda o cookie para a próxima chamada:

```bash
curl -i -b /tmp/clinical-cookies.txt -c /tmp/clinical-cookies.txt \
  -H 'Content-Type: application/json' \
  -H 'X-CSRF-TOKEN: COLE_O_TOKEN_RETORNADO' \
  -d '{"email":"EMAIL_DA_CONTA_FICTICIA","senha":"SENHA_CONFIGURADA"}' \
  http://localhost:8080/auth/login
```

Esses valores são marcadores; usar a conta fictícia preparada no banco. Depois:

```bash
curl -i -b /tmp/clinical-cookies.txt http://localhost:8080/auth/sessao
curl -i -b /tmp/clinical-cookies.txt -c /tmp/clinical-cookies.txt http://localhost:8080/auth/csrf
```

Copiar o novo token retornado. Se a sessão indicar `deveTrocarSenha: true`, ou
para testar uma troca voluntária, enviar a senha atual e uma nova senha válida:

```bash
curl -i -X PUT -b /tmp/clinical-cookies.txt -c /tmp/clinical-cookies.txt \
  -H 'Content-Type: application/json' \
  -H 'X-CSRF-TOKEN: COLE_O_NOVO_TOKEN' \
  -d '{"senhaAtual":"SENHA_CONFIGURADA","novaSenha":"NovaSenhaLocal456!"}' \
  http://localhost:8080/auth/senha
```

A troca retorna `200` com `deveTrocarSenha: false`. Consultar `/auth/sessao`
com o mesmo cookie confirma a sessão; a senha antiga não serve para um novo login.
Em seguida, encerrar a sessão usando o token obtido após o login:

```bash
curl -i -X POST -b /tmp/clinical-cookies.txt -c /tmp/clinical-cookies.txt \
  -H 'X-CSRF-TOKEN: COLE_O_NOVO_TOKEN' http://localhost:8080/auth/logout
curl -i -b /tmp/clinical-cookies.txt http://localhost:8080/auth/sessao
```

O logout deve retornar `204`; a consulta seguinte, `401`. Os exemplos são para
Linux/macOS. No Windows, o mesmo fluxo pode ser executado no Postman com seu gerenciador
de cookies e o token no cabeçalho indicado.

## Testes

Com JDK 21 e as dependências Maven disponíveis:

```bash
cd backend
./mvnw verify
```

No Windows, usar `.\mvnw.cmd verify`.

`AutenticacaoTest` exercita filtros reais, BCrypt, sessão, renovação de CSRF,
credenciais recusadas, matriz de perfis, logout, CORS, desativação e troca de perfil.
O repositório é simulado para isolar o comportamento de acesso. Isso não verifica
a consulta SQL nem as migrações. Os testes também cobrem a troca de senha e o
bloqueio obrigatório. `UsuarioServiceTest`, `SenhaAlteracaoEntradaTest` e
`UsuarioControllerTest` conferem as regras e validações; `DocumentacaoApiTest`
confere o contrato OpenAPI. Para o banco real, preparar o PostgreSQL exclusivo de
testes e as variáveis `CLINICALSTUDYPB_TEST_DB_*` conforme o
[guia de OpenAPI](openapi.md#verificação-automatizada-e-limites), e executar
`./mvnw -Dtest=TrocaSenhaPersistenciaIT test` (Windows: `mvnw.cmd -B -Dtest=TrocaSenhaPersistenciaIT test`).
Esse teste confere a migração V13 para V14, as contas de demonstração e o fluxo de
primeiro acesso na mesma sessão. Os testes do contrato de erros MVC permanecem separados.

Referências de implementação: [sessões no Spring Security](https://docs.spring.io/spring-security/reference/servlet/authentication/session-management.html),
[CSRF](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html) e
[CORS](https://docs.spring.io/spring-security/reference/servlet/integrations/cors.html).
