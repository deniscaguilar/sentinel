# Spec: auth-service

> Ler `00-overview.md` antes deste spec.

## Metadados

- **Stack**: Java 25 + Spring Boot 4.1.0, Spring Security, PostgreSQL, JWT
- **Camada**: Cloud (ECS Fargate)
- **Tipo**: REST API

## Contexto de negócio

Autenticação e autorização de usuários da plataforma (quem acessa o dashboard e as
APIs administrativas). Não lida com identificação de pessoas nas câmeras — isso
continua fora de escopo enquanto reconhecimento facial não for ativado.

## Requisitos funcionais

- RF01: Login com e-mail/senha, retorna JWT (access token curto + refresh token)
- RF02: Modelo de roles: `admin`, `operador`, `visualizador` (somente leitura)
- RF03: Endpoint de validação de token usado pelos demais serviços (ou biblioteca
  compartilhada de validação, se optarem por validação local via chave pública)
- RF04: CRUD de usuários (restrito a `admin`)
- RF05: Expiração e revogação de refresh token

## Requisitos não funcionais

- RNF01: Senhas com hash bcrypt, nunca armazenadas em texto plano
- RNF02: Token JWT assinado com chave RS256, chave pública distribuída para os demais
  serviços validarem localmente (evita call síncrono a cada requisição)
- RNF03: Rate limiting no endpoint de login para mitigar força bruta

## Modelo de dados (schema `auth`)

```
users(id uuid pk, email text unique, password_hash text, role text, active boolean,
      created_at timestamptz)
refresh_tokens(id uuid pk, user_id uuid fk, token_hash text, expires_at timestamptz,
               revoked boolean)
```

## API (principais endpoints)

```
POST /api/v1/auth/login        -> { access_token, refresh_token }
POST /api/v1/auth/refresh
POST /api/v1/auth/logout
GET  /api/v1/users             (admin only)
POST /api/v1/users             (admin only)
PATCH /api/v1/users/{id}/role  (admin only)
```

## Integrações

- Todos os demais serviços validam JWT emitido aqui (via chave pública compartilhada)
- Nenhuma dependência de saída

## Critérios de aceite (piloto)

- [ ] Login funcional para os usuários do piloto (provavelmente 2-3 pessoas)
- [ ] Roles aplicadas corretamente — `visualizador` não consegue alterar nada
- [ ] Token expirado é rejeitado por qualquer serviço consumidor

## Fora de escopo (piloto)

- SSO / login social
- MFA (considerar para produção, não bloqueia o piloto)
- Recuperação de senha por e-mail (piloto pode resetar manualmente via admin)
