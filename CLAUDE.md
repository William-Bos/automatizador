# Automatizador (construtor de robôs RPA)

## Stack
- Backend: Java 21, Spring Boot 3.5, JPA, Flyway, Playwright for Java, Apache POI (pacote `br.dev.automatizador`)
- Frontend: Vite + React 19 + TypeScript, React Flow (`@xyflow/react`), TanStack Query, Tailwind 4
- Banco: PostgreSQL 16

## Regras
- Tudo em português, para o dono de pequeno negócio: mensagens de erro que uma pessoa entende (`FalhaPasso`)
- Empresas fictícias; sistemas-alvo (`/sistemas/horizonte`, `/sistemas/gestao`) moram no próprio backend
- Bloco novo = classe `@Component` que implementa `Bloco` em `motor/blocos` + entrada na ordem de `Motor.catalogo()`; o editor monta o formulário pela `DefinicaoBloco`
- Falha de dado (sistema recusou) usa `new FalhaPasso(msg, false)` para não repetir
- Dados livres (linha de planilha, entrada, saída de passo) vão em TEXT via `JsonTexto` para manter a ordem das colunas
- Execuções só pelo `Trabalhador` (fila no Postgres); andamento gravado pelo `Registro` em transações curtas
- Testar antes de seguir: `cd backend && mvn test` (banco `automatizador_teste`, Chromium do Playwright) e `cd frontend && npm run build`

## Testes
`BaseIntegracao` sobe a aplicação na porta 18089 com tarefas automáticas desligadas, limpa as tabelas, chama `semear_sistemas()` e roda a fila com `trabalhador.processarTudo()`.

- README.md é vitrine para contratante: o que resolve, link da demo, prints, funcionalidades, tecnologias em uma linha e aviso de demonstração com empresa fictícia. Nada de variáveis de ambiente, comandos, caminhos de arquivo ou deploy no README: isso vai em `docs/TECNICO.md`.
