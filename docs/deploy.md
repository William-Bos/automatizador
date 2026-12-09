# Colocando no ar

Backend no **Render** (Docker, por causa do Chromium), frontend na **Vercel** e banco no **Supabase**
(um schema só para este projeto).

## 1. Banco (Supabase)

Use o projeto que já existe. Pegue a conexão do *Session pooler* (porta 5432) e monte:

- `DATABASE_URL` = `jdbc:postgresql://<host-do-pooler>:5432/postgres?sslmode=require`
- `DATABASE_USER` = `postgres.<id-do-projeto>`
- `DATABASE_PASSWORD` = senha do banco
- `DATABASE_SCHEMA` = `automatizador` (o Flyway cria o schema e as tabelas na primeira subida)
- `DATABASE_POOL` = `3`

## 2. Backend (Render)

1. New → Web Service → este repositório, **Root Directory** `backend`, **Runtime** Docker.
2. Variáveis: as do banco acima e `TRABALHADORES=1`.
3. Health check: `/api/saude`.
4. Anote a URL (ex.: `https://automatizador-api.onrender.com`).

O plano gratuito tem 512 MB: o Chromium cabe com um trabalhador por vez. Se faltar memória, use o plano
Starter. O serviço gratuito dorme após 15 minutos; o workflow **Manter online** faz um ping a cada 10 minutos
(6h às 22h) para os robôs agendados rodarem. Configure o secret `URL_BACKEND` no GitHub com a URL do Render.

## 3. Frontend (Vercel)

1. Importar o repositório, **Root Directory** `frontend`, framework Vite.
2. Em `frontend/vercel.json`, troque o destino do `/api` pela URL do Render, se for diferente.

O painel chama `/api/...` no mesmo endereço e a Vercel repassa ao Render, então não há CORS para configurar.
