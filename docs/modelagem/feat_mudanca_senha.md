# Modelagem da troca de senha, do primeiro acesso e dos vínculos da conta (RF01, RF02 e RF11)

>Este documento registra a modelagem da troca da própria senha, da troca obrigatória no primeiro acesso, do aviso de nome divergente na inclusão e do bloqueio de troca de e-mail de participante com vínculo, definida por Georis em 02/12/2026. O objetivo é orientar o backend, a web, o mobile, a documentação e o QA/DevOps com o mesmo contrato e uma ordem de entrega que evite conflitos entre as branches.

O ponto de partida é o Kickoff inicial da equipe. Ele define a senha inicial no cadastro (RF01) e o login e logout (RF02), mas não prevê troca nem redefinição de senha (por não ser um requisito exigido diretamente pela professora). 
A conta do participante é criada pelo administrador e ligada ao candidato **somente pelo e-mail** (8.3), o que deixa duas lacunas: *ninguém consegue trocar a senha que o administrador definiu*, e o nome da conta pode divergir do nome do candidato sem qualquer sinal na tela. Estas mudanças são complementos de RF01, RF02 e RF11, não requisitos novos.

## 1. Visão geral

| Mudança | O que passa a valer | Camadas |
|---|---|---|
| 1. Troca de senha | Qualquer usuário autenticado troca a própria senha a qualquer momento. Contas criadas pelo administrador **precisam trocá-la no primeiro acesso**, em todos os perfis. | Backend, web, mobile |
| 2. Nome divergente | Na inclusão, a tela mostra o nome da conta e **avisa** quando ele difere do nome do candidato. O aviso não bloqueia. | Web |
| 3. Bloqueio de e-mail | O administrador não altera o e-mail de uma conta de participante que já tem participação em estudo. | Backend (mensagem na web) |

```mermaid
sequenceDiagram
    actor U as Usuário novo
    participant C as Web ou app
    participant A as API
    participant B as Banco
    U->>C: Login com a senha inicial
    C->>A: POST /auth/login
    A-->>C: 200, deveTrocarSenha = true
    C->>U: Abre só a tela de troca de senha
    U->>C: Senha atual e nova senha
    C->>A: PUT /auth/senha
    A->>B: Grava o novo hash e limpa a pendência
    A-->>C: 200, deveTrocarSenha = false
    C->>U: Libera o restante do sistema
```

## 2. Modelo de dados

Um campo novo em `Usuario`, sem tabela nova.

| Campo | Tipo | Regra |
|---|---|---|
| `deveTrocarSenha` | Booleano (`deve_trocar_senha`) | Obrigatório, padrão `false`. Vira `true` na criação da conta pelo administrador (`POST /usuarios`). Volta a `false` quando a pessoa troca a senha. |

- As contas existentes e as de demonstração da migração V4 ficam com `false`, então o README e os testes atuais continuam funcionando.
- `PUT /usuarios/{id}` não altera o campo, e a listagem de usuários não o expõe.
- Para demonstrar o primeiro acesso, basta o administrador criar uma conta nova.
- O construtor atual de `Usuario` não muda: o `UsuarioService.cadastrar` chama um método `exigirTrocaDeSenha()` antes de salvar. Assim os testes que criam contas diretamente não quebram.

## 3. Regras por mudança

### 3.1. Troca de senha e primeiro acesso

A troca só é aceita quando **todas** as condições abaixo forem verdadeiras:

1. Há sessão autenticada, de qualquer perfil, e a troca vale apenas para a própria conta.
2. A `senhaAtual` confere com o hash BCrypt armazenado.
3. A `novaSenha` tem pelo menos 8 caracteres e no máximo 72 bytes em UTF-8, como na criação da conta.
4. A `novaSenha` é diferente da `senhaAtual`.

Efeito: grava o novo hash BCrypt e define `deveTrocarSenha = false`. A sessão atual continua válida, e outras sessões da mesma conta seguem até expirar pelos 30 minutos sem uso (D05). Essa limitação é aceita nesta entrega.

**Bloqueio no backend.** Enquanto `deveTrocarSenha` for `true`, o `FiltroUsuarioAtivo` responde `403` com `TROCA_SENHA_OBRIGATORIA` a toda rota, exceto:

| Liberadas com a troca pendente |
|---|
| `GET /auth/csrf`, `GET /auth/sessao`, `PUT /auth/senha` e `POST /auth/logout` |

O filtro já recarrega a conta a cada requisição, então a pendência vale na hora, inclusive para uma sessão aberta antes da mudança. Esconder telas não é segurança (Kickoff 4.4), por isso a web e o app apenas **reagem** a essa regra.

**Comportamento das interfaces.**

| Situação | Web | Mobile |
|---|---|---|
| Login com `deveTrocarSenha = true` | Qualquer rota leva a `/conta/senha`. A barra mostra só "Sair". | Só a tela de troca fica acessível; abas e navegação ficam bloqueadas. |
| Troca concluída | Atualiza a sessão da tela e abre a página inicial. | Atualiza a sessão e libera as abas. |
| `403 TROCA_SENHA_OBRIGATORIA` em qualquer chamada | Leva a `/conta/senha`. | Reconsulta `GET /auth/sessao`; o layout redireciona para a tela de troca. |
| Troca voluntária (sem pendência) | Link "Alterar senha" na barra de navegação. | Linha "Alterar senha" na aba Perfil. |

Os campos da tela são senha atual, nova senha e confirmação. A confirmação é conferida só no cliente e não vai para a API. No modo obrigatório a tela explica que a senha inicial foi criada pelo administrador.

### 3.2. Aviso de nome divergente (RF11)

A regra de inclusão do Kickoff 8.3 não muda: a conta precisa estar ativa, ser de participante e ter o **mesmo e-mail** do candidato. A API já devolve o `nome` da conta em `contas`, então não há mudança no backend.

Na tela de inclusão, a seção "Conta de participante" passa a mostrar o nome da conta ao lado do e-mail. Quando os nomes diferem, aparece um aviso no mesmo estilo do alerta de e-mail diferente que já existe, **sem desabilitar** o botão de incluir.

- A comparação ignora maiúsculas, acentos, espaços nas pontas e espaços repetidos.
- Texto sugerido: "O nome da conta (X) é diferente do nome do candidato (Y). Confira se é a mesma pessoa antes de incluir."

### 3.3. Bloqueio de troca de e-mail com vínculo

O e-mail liga a conta ao candidato na inclusão (8.3). Depois dela, o vínculo guarda o id da conta e não quebra, mas os dois e-mails passariam a divergir. Por isso, no `UsuarioService.editar`, a troca é recusada quando **as duas** condições valem:

1. o e-mail novo é diferente do atual, depois de retirar espaços e ignorar maiúsculas (a mesma normalização do cadastro);
2. a conta tem participação em algum estudo (`participacoes.existsByParticipanteId`), em qualquer situação, inclusive retirada.

Contas de pesquisador, de coordenador ou de participante sem participação continuam podendo trocar de e-mail. Nome e perfil continuam editáveis, e o perfil segue a regra `PERFIL_COM_VINCULOS`.

## 4. Efeito nas regras já entregues

| Regra existente | Mudança |
|---|---|
| RF01: `POST /usuarios` | A conta nasce com `deveTrocarSenha = true`. Contrato de entrada inalterado. |
| RF02: `POST /auth/login` e `GET /auth/sessao` | A resposta ganha o campo `deveTrocarSenha`. |
| RF03: permissões | A troca da própria senha vale para os quatro perfis (seção 5). |
| `PUT /usuarios/{id}` | Novo erro `EMAIL_COM_VINCULOS`. |
| Testes que criam usuários pelo `POST /usuarios` e depois chamam rotas protegidas | Passam a receber `403` até a troca. Revisar `AutenticacaoTest` e `UsuarioControllerTest` no backend e `web/e2e/api.ts` no E2E. |

## 5. Permissões

| Operação | Admin | Pesquisador | Coordenador | Participante |
|---|---|---|---|---|
| Trocar a própria senha | Própria | Própria | Própria | Própria |
| Trocar ou redefinir a senha de outra conta | Não | Não | Não | Não |
| Alterar o e-mail de uma conta, RF01 | Sim, com a regra da seção 3.3 | Não | Não | Não |

Sem sessão, a troca recebe `401`. O app continua restrito ao perfil de participante: um perfil diferente que entre pelo app tem a sessão encerrada como hoje, e o primeiro acesso desses perfis acontece na web.

## 6. Rotas e contrato

| Operação | Rota | Sucesso |
|---|---|---|
| Trocar a própria senha | `PUT /auth/senha` | `200`, com os dados da sessão e `deveTrocarSenha = false` |
| Login e sessão atual | `POST /auth/login` e `GET /auth/sessao` | `200`, com `id`, `nome`, `email`, `perfil` e **`deveTrocarSenha`** |

A rota exige cookie de sessão e token CSRF, como as demais alterações. Exemplo de entrada:

```json
{
  "senhaAtual": "senha-inicial-123",
  "novaSenha": "nova-senha-456"
}
```

A resposta de sucesso é o mesmo `SessaoResposta` do login, para que web e app atualizem a sessão sem outra chamada. A senha nunca é devolvida nem registrada em log.

## 7. Erros

Formato do Kickoff: `codigo`, `mensagem` e `errosCampos` quando houver erro em campo.

| Situação | HTTP | Código / retorno |
|---|---|---|
| Troca sem sessão | 401 | Não autenticado |
| Token CSRF ausente ou inválido | 403 | `CSRF_INVALIDO` |
| Campo vazio, nova senha com menos de 8 caracteres ou acima de 72 bytes | 400 | `VALIDACAO_INVALIDA`, com `errosCampos` |
| Senha atual incorreta | 400 | `SENHA_ATUAL_INCORRETA` |
| Nova senha igual à atual | 400 | `SENHA_NOVA_IGUAL_ATUAL` |
| Qualquer rota fora da lista liberada com a troca pendente | 403 | `TROCA_SENHA_OBRIGATORIA` |
| Trocar o e-mail de participante com participação | 400 | `EMAIL_COM_VINCULOS` |

A senha atual incorreta usa **400 e não 401**: o cliente web trata 401 com alguém logado como sessão expirada e encerraria a sessão. O `403` novo tem código próprio, diferente de `ACESSO_NEGADO`, para que o tratador de acesso negado da web não o confunda com falta de permissão.

## 8. Exemplos para conferir a implementação

| Situação | Resultado esperado |
|---|---|
| Administrador cria uma conta e a pessoa faz login. | `deveTrocarSenha = true` na resposta do login. |
| Essa pessoa chama `GET /estudos` antes de trocar a senha. | `403 TROCA_SENHA_OBRIGATORIA`. |
| Essa pessoa chama `GET /auth/sessao`, `PUT /auth/senha` ou `POST /auth/logout`. | Permitido. |
| Troca com senha atual correta e nova válida. | `200`, `deveTrocarSenha = false`; `GET /estudos` volta a funcionar na mesma sessão. |
| Troca com senha atual errada. | `400 SENHA_ATUAL_INCORRETA`; a sessão continua aberta. |
| Nova senha igual à atual, curta ou acima de 72 bytes. | `400`. |
| Login com conta de demonstração do V4. | `deveTrocarSenha = false`; nada muda. |
| Troca voluntária por usuário sem pendência. | `200`; a senha antiga deixa de funcionar no próximo login. |
| Coordenador usa `PUT /auth/senha` com o corpo de outra conta. | Não existe campo de conta: a troca é sempre da própria sessão. |
| Candidato e conta com e-mail igual e nomes diferentes. | Inclusão permitida, com o aviso na tela. |
| Nomes que diferem só por maiúsculas ou acentos. | Sem aviso. |
| Administrador troca o e-mail de participante que já foi incluído. | `400 EMAIL_COM_VINCULOS`. |
| Administrador troca só maiúsculas do e-mail desse participante. | Permitido, pois não há mudança real. |
| Administrador troca o e-mail de coordenador ou de participante sem participação. | Permitido. |

## 9. Divisão do trabalho e ordem de entrega

A mudança é dividida por **arquivos**, com um responsável por arquivo, para que as branches não editem o mesmo trecho. O contrato das seções 6 e 7 já está fechado, então web, mobile e docs podem começar a preparar o trabalho, mas só abrem PR depois que o backend estiver na `main`.

```mermaid
flowchart LR
    B[1. Backend: migração, contrato, filtro e e-mail] --> M[2. Merge do backend na main]
    M --> W1[3. Web: tela, rota e barra]
    M --> MO[3. Mobile: tela, layout e perfil]
    M --> Q[3. QA e DevOps: E2E e Postman]
    W2[Web, recrutamento: aviso de nome] --> F[4. Docs fecha a documentação]
    W1 --> F
    MO --> F
    Q --> F
```

O aviso de nome (3.2) não depende do backend e pode ser entregue a qualquer momento.


### 9.1. Backend (primeiro)

Arquivos: `usuarios/`, `compartilhado/seguranca/`, migração e testes do backend.

1. **Migração:** `deve_trocar_senha BOOLEAN NOT NULL DEFAULT FALSE` em `usuarios`. Usar a próxima versão livre na `main` no momento do PR. A V13 está reservada à T4063 (dados de demonstração); quem mergear primeiro fica com a V13 e o outro renumera antes do merge. As duas migrações não dependem uma da outra.
2. **`Usuario`:** campo, `isDeveTrocarSenha()`, `exigirTrocaDeSenha()` e `alterarSenha(String novoHash)`, que também zera o campo. O construtor atual não muda.
3. **`UsuarioAutenticado` e `SessaoResposta`:** carregam o campo, que sai no login e em `/auth/sessao`.
4. **`UsuarioService`:** `cadastrar` chama `exigirTrocaDeSenha()`; novo método `alterarSenha(id, senhaAtual, novaSenha)` com as regras 2 a 4 da seção 3.1; `editar` aplica a regra da seção 3.3 (erro `EMAIL_COM_VINCULOS`, no molde do `validarPerfilComVinculos`).
5. **DTO e controller:** novo DTO `SenhaAlteracaoEntrada` (validação de tamanho e de bytes) e `PUT /auth/senha` no `AutenticacaoController`, com anotações OpenAPI e os erros da seção 7.
6. **Filtro:** o `FiltroUsuarioAtivo` aplica o bloqueio com `TROCA_SENHA_OBRIGATORIA` e a lista de rotas liberadas; a resposta JSON sai por `RespostaErroSeguranca`.
7. **OpenAPI:** conferir a documentação gerada (`DocumentacaoApiTest`) com a rota e o campo novos.

Testes:

- **Serviço:** troca com sucesso (hash novo, pendência limpa); senha atual incorreta; nova igual à atual; nova curta e acima de 72 bytes; `cadastrar` marca a pendência; e-mail com participação rejeitado; só maiúsculas aceito; e-mail de coordenador, pesquisador e de participante sem participação aceito.
- **Controller e segurança (MockMvc):** `PUT /auth/senha` com `200`, `400`, `401` e `403` de CSRF; login e sessão devolvem o campo; bloqueio em rota protegida e liberação das quatro rotas; conta de demonstração não bloqueada.
- **Integração (PostgreSQL):** migração aplicada com padrão `false`; fluxo cadastro, login, bloqueio, troca e acesso liberado na mesma sessão.
- Ajustar `AutenticacaoTest` e `UsuarioControllerTest`; manter a cobertura do código de negócio (pacotes `service`) acima de 80%.

### 9.2. Web: login e usuários

Arquivos: `web/src/api/autenticacao.ts` e `cliente.ts`, `web/src/autenticacao/`, `web/src/routes/`, `web/src/components/BarraNavegacao.tsx`, `web/src/pages/conta/` (novo) e `web/src/pages/usuarios/`.

1. **`api/autenticacao.ts`:** `UsuarioSessao` ganha `deveTrocarSenha`; nova função `alterarSenha(senhaAtual, novaSenha)` que devolve a sessão.
2. **`cliente.ts`:** novo tratador para o código `TROCA_SENHA_OBRIGATORIA`, separado do `ACESSO_NEGADO`, que leva a `/conta/senha`.
3. **`ProvedorAutenticacao.tsx` e `contextoAutenticacao.ts`:** a função `mesmosDados` passa a comparar o campo novo (sem isso a tela não percebe a mudança); o contexto expõe uma função para atualizar o usuário depois da troca; registra o tratador do item 2.
4. **`RotaProtegida.tsx`:** com `deveTrocarSenha`, qualquer rota diferente de `/conta/senha` redireciona para ela.
5. **Nova página `pages/conta/AlterarSenha.tsx`** e a rota `/conta/senha` em `AppRoutes.tsx`, aberta a todos os perfis. Dois modos: obrigatório (sem navegação, só "Sair") e voluntário.
6. **`BarraNavegacao.tsx`:** link "Alterar senha" no menu da conta e modo restrito quando a troca estiver pendente.
7. **`pages/usuarios/EditarUsuario.tsx`:** conferir que o `400 EMAIL_COM_VINCULOS` aparece como mensagem do formulário.

Testes (Vitest e Testing Library): validação de cada campo (vazio, menos de 8, confirmação diferente, nova igual à atual); sucesso atualiza a sessão e navega; erro de senha atual incorreta; modo obrigatório sem links de navegação; redirecionamento da `RotaProtegida`; tratador do `403` novo; link na barra; mensagem do `EMAIL_COM_VINCULOS`.

### 9.3. Web: recrutamento

Arquivos: `web/src/pages/recrutamento/InclusaoCandidato.tsx` e `inclusaoCandidato.test.tsx`.

1. Mostrar o nome da conta ao lado do e-mail na seção "Conta de participante".
2. Aviso de nome divergente com a normalização da seção 3.2, no estilo do alerta `emailDiferente`, sem bloquear o botão.

Testes: nomes diferentes mostram o aviso; nomes iguais ignorando maiúsculas e acentos não mostram; o botão de incluir continua habilitado com o aviso.

### 9.4. Mobile

Arquivos: `mobile/services/authService.ts`, `mobile/contexts/AuthContext.tsx`, `mobile/app/`, `mobile/mobile/__tests__/`.

1. **`authService.ts`:** `Sessao` ganha `deveTrocarSenha`; nova `alterarSenha`, com CSRF e cookie como o `login`; mapear `SENHA_ATUAL_INCORRETA` e `SENHA_NOVA_IGUAL_ATUAL` para erros próprios.
2. **`AuthContext.tsx`:** expõe `alterarSenha`, que atualiza a sessão com a resposta; o `403 TROCA_SENHA_OBRIGATORIA` de qualquer serviço dispara a reconsulta de `/auth/sessao`.
3. **Nova tela `app/alterar-senha.tsx`**, com os campos da seção 3.1.
4. **`app/_layout.tsx`:** com `deveTrocarSenha`, as abas e o modal ficam bloqueados e só a tela de troca é acessível. Conferir o comportamento do `Stack.Protected` no emulador.
5. **`app/(tabs)/perfil.tsx`:** linha "Alterar senha" que abre a tela.

Testes (Jest e React Native Testing Library): login com a pendência abre a tela de troca; sucesso libera as abas; senha atual incorreta mostra o erro; a aba Perfil abre a tela; o `403` novo leva à reconsulta da sessão; atualizar as fixtures de `Sessao` existentes com `deveTrocarSenha: false`.

### 9.5. QA e DevOps

Arquivos: `web/e2e/`, `docs/postman/` e, se precisar, `mobile/.maestro/`.

1. **`web/e2e/api.ts`:** no `prepararCenario`, trocar via API a senha das três contas logo após criá-las (a nova senha precisa ser diferente da inicial), e exportar as senhas finais. Sem isso, os cenários atuais recebem `403`.
2. **Novo E2E web:** o administrador cria a conta, a pessoa entra, é levada a `/conta/senha`, troca a senha e chega à página inicial; depois sai e entra com a nova senha.
3. **Coleção Postman:** pasta de senha com troca válida, senha atual incorreta e o bloqueio `TROCA_SENHA_OBRIGATORIA`. O `execucao.md` da pasta descreve a ordem das requisições.
4. **Mobile (Maestro):** os fluxos atuais usam contas de demonstração (`false`) e não mudam. Um fluxo de primeiro acesso é opcional.
5. **CI e Compose:** sem mudança nos workflows nem no `docker-compose.yml`; a migração roda pelo Flyway na subida. Conferir que o job do backend continua verde e com a cobertura do código de negócio.

### 9.6. Docs (por último)

Arquivos: `docs/` e README. Nenhum outro responsável edita estes arquivos.

1. Copiar este documento para `docs/modelagem/RF01-RF02-RF11.md`.
2. `docs/api/autenticacao.md`: nova linha no contrato (`PUT /auth/senha`), campo `deveTrocarSenha`, o passo de primeiro acesso no fluxo da web e os códigos novos.
3. `docs/decisoes-e-versoes.md`: seção datada de 02/12/2026 com as decisões da seção 10.
4. `README.md`: nota na seção das credenciais de demonstração explicando que contas criadas pelo administrador exigem a troca no primeiro acesso, e a funcionalidade complementar na lista de funcionalidades.
5. README da Release 2: registrar a mudança como complemento de RF01, RF02 e RF11, além dos 22 RFs.
6. `docs/api/openapi.md`: atualizar se listar as rotas de autenticação.

## 10. Decisões desta modelagem

O Kickoff não define estes pontos, então ficam aqui registrados:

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

## Migração

Nova migração Flyway com a coluna `deve_trocar_senha` em `usuarios` (`BOOLEAN NOT NULL DEFAULT FALSE`). Todas as contas existentes iniciam sem pendência. A versão segue a regra do item 1 da seção 9.1 (V13 ou a próxima livre).

## Referências

- **Kickoff.docx**: seções 2.2 (sessão e BCrypt), 4.4 (vínculo e perfil validados pelo backend), 5.2 e 5.3 (permissões e proteções da conta), 8.2 (senha inicial no cadastro), 8.3 (e-mail da conta igual ao do candidato); D01, D04, D05 e D13.
- **docs/api/autenticacao.md**: contrato atual de login, sessão, logout e CSRF.
