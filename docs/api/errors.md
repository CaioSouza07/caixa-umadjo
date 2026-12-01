# API: erros

Toda resposta de erro da API segue o mesmo formato, venha ela de um controller ou da cadeia de filtros do Spring Security.

## Formato

```json
{
  "message": "Dados inválidos",
  "details": [
    { "field": "email", "message": "Formato de e-mail inválido" }
  ],
  "code": 400
}
```

| Campo | Descrição |
|---|---|
| `message` | Mensagem em português, pronta para exibir |
| `details` | Erros por campo. Preenchido só nos erros de validação; nos demais vem `[]` |
| `code` | O mesmo status HTTP da resposta |

## Status

| Status | `message` | Quando |
|---|---|---|
| `400` | `Dados inválidos` | Falha de validação do corpo; `details` lista os campos |
| `400` | `Corpo da requisição inválido` | Corpo ausente ou JSON que não pode ser lido |
| `400` | `Requisição inválida` | Outros erros de cliente sem mensagem própria |
| `401` | `E-mail ou senha inválidos` | Login com e-mail inexistente, senha errada ou usuário inativo |
| `401` | `Token inválido, expirado ou ausente` | Rota protegida sem token válido |
| `401` | `Autenticação necessária` | Outras falhas de autenticação |
| `403` | `Você não tem permissão para realizar esta ação` | Autenticado, mas sem a role exigida |
| `404` | `Recurso não encontrado` | Rota inexistente, com usuário autenticado (sem token, rotas desconhecidas respondem `401`) |
| `405` | `Método HTTP não suportado para este recurso` | Ex.: `GET /auth/login` |
| `406` | `Formato de resposta não suportado` | `Accept` incompatível |
| `409` | `E-mail informado já cadastrado` | Cadastro com e-mail repetido |
| `415` | `Content-Type não suportado` | Corpo sem `Content-Type: application/json` |
| `500` | `Erro interno no servidor` | Erro não tratado; o stack trace vai para o log da API |

Os `401` e `403` barrados antes de chegar no controller são escritos pelo `SecurityErrorHandler`; os demais, pelo `GlobalExceptionHandler`. Os dois ficam em `infra/` (ver [Arquitetura](../architecture.md#api)).

## Adicionando um erro novo

1. Crie a exceção em `infra/exception/exceptions`.
2. Trate-a no `GlobalExceptionHandler`, devolvendo um `ErrorResponse` com o status adequado.
3. Inclua a linha correspondente na tabela acima.

## Veja também

- [API: autenticação](auth.md)
- [Arquitetura](../architecture.md)
- [Índice da documentação](../README.md)
