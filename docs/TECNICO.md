<!-- Parte técnica (antigo README). O README.md da raiz é a vitrine para clientes. -->

# Automatizador

Construtor visual de robôs que fazem tarefas repetitivas em sistemas web, do jeito que uma pessoa faria:
entrar no site, preencher formulário, copiar tabela, baixar relatório, conferir o resultado e gerar a planilha.
Você monta o passo a passo arrastando blocos; o robô roda num navegador de verdade (Chromium, via Playwright)
e cada execução fica registrada passo a passo, com print da tela, para conferir e reprocessar só o que falhou.

> Projeto de portfólio. As empresas e os sistemas usados como exemplo (Distribuidora Horizonte, SIG Prisma,
> Mercado Aurora) são fictícios e vêm junto no projeto, para o robô ter onde trabalhar.

![Início](prints/01-inicio.png)

## O que dá para fazer

- **Montar robôs arrastando blocos**: abrir página, clicar, preencher campo, escolher opção, esperar, conferir
  resultado, ler da tela, copiar tabela (passando as páginas sozinho), baixar arquivo, tirar print, ler e gerar
  planilha Excel/CSV, anotar resultado, chamar API, se/senão e repetir para cada linha.
- **Achar os campos pelo que aparece na tela**: "E-mail", "Salvar", "Nome / Razão social". Seletor CSS é opcional.
- **Usar dados da planilha** em qualquer campo: `{{cliente.Nome}}`, `{{pedido.Pedido}}`, `{{data}}`.
- **Começar de três jeitos**: quando você mandar, num horário (todo dia, dias úteis, a cada X horas) ou quando
  outro sistema chamar o endereço do robô (webhook).
- **Acompanhar ao vivo** no próprio editor: cada bloco acende conforme o robô passa por ele.
- **Ver o "filme" de cada execução**: passo a passo com duração, tentativas e print da tela.
- **Tratar falhas como gente grande**: site fora do ar → espera e tenta de novo; dado recusado pelo sistema
  (CPF inválido, já cadastrado) → a linha é anotada com o motivo e o robô segue para a próxima.
- **Corrigir e reprocessar só as linhas que falharam**, sem repetir o que já deu certo.
- **Ver quanto trabalho manual foi poupado** na tela Início.

| Editor de blocos | Acompanhando ao vivo |
|---|---|
| ![Editor](prints/03-editor.png) | ![Executando](prints/04-editor-executando.png) |

| Passo a passo com prints | Corrigir e reprocessar |
|---|---|
| ![Execução](prints/05-execucao-passo-a-passo.png) | ![Reprocessar](prints/06-corrigir-e-reprocessar.png) |

## Robôs prontos

1. **Cadastrar clientes da planilha no sistema**: lê `clientes-novos.xlsx` e cadastra um por um no SIG Prisma
   (sistema de gestão antigo, sem API). O sistema recusa 3 das 18 linhas (CPF inválido, e-mail sem @, cliente
   repetido); elas ficam marcadas para corrigir e reprocessar. No fim gera a planilha com os códigos criados.
2. **Baixar pedidos novos do fornecedor** (dias úteis às 7h30): entra no portal da Horizonte, filtra os pedidos
   novos, copia a tabela de todas as páginas, gera a planilha para o estoque e confirma o recebimento de cada
   pedido, guardando o comprovante. Se não houver pedido novo, segue pelo caminho "Não".
3. **Consultar situação dos pedidos**: para cada pedido da planilha, lê status, previsão e rastreio no portal,
   destaca os cancelados e devolve a planilha atualizada.
4. **Cadastrar cliente que veio do site** (webhook): o site manda os dados e o robô cadastra no sistema de gestão.

| Portal do fornecedor (fictício) | Sistema de gestão antigo (fictício) |
|---|---|
| ![Portal](prints/12-sistema-portal-fornecedor.png) | ![SIG Prisma](prints/13-sistema-gestao-antigo.png) |

## Como funciona por dentro

```
React (React Flow) ──/api──► Spring Boot ──► PostgreSQL
                                 │             ├─ robo (desenho em JSONB)
                                 │             ├─ execucao (fila: FOR UPDATE SKIP LOCKED)
                                 │             ├─ passo + print_passo (histórico com prints)
                                 │             └─ item_execucao (cada linha, para reprocessar)
                                 └─ Trabalhador ──► Motor ──► Playwright (Chromium headless)
```

- **Fila no Postgres**: execuções entram como `NA_FILA`; o trabalhador pega a próxima com
  `SELECT ... FOR UPDATE SKIP LOCKED`, então dá para ter vários trabalhadores sem pegar a mesma execução.
- **Motor**: interpreta o desenho a partir do bloco "Quando começar", seguindo a ligação da saída escolhida
  (`proximo`, `sim`/`nao`, `cada`/`fim`). "Repetir para cada" cria um item por linha e isola a falha de cada um.
- **Novas tentativas** com espera crescente (0,8 s, 1,6 s...). Falha de dado (o sistema recusou) não é repetida.
- **Reprocesso** cria uma nova execução ligada à original, com só os itens que falharam (e os dados corrigidos).
- **Agenda**: o bloco de início vira expressão cron; o agendador põe na fila quando chega a hora.
- Execução que ficou "rodando" porque o servidor reiniciou é marcada como falha na subida, pronta para reprocessar.

## Rodando no seu computador

### Jeito fácil (Docker)

Precisa só do [Docker Desktop](https://www.docker.com/products/docker-desktop/) aberto.

- **Windows**: dê dois cliques em `iniciar.bat` (para parar, `parar.bat`).
- **Linux/Mac**: `./iniciar.sh` (para parar, `./parar.sh`).

Ou direto: `docker compose up --build`. Na primeira vez demora alguns minutos (baixa as imagens e compila).
Depois abra **http://localhost:5173**. Os dados ficam guardados entre uma execução e outra.

O que sobe:

| Serviço | Endereço |
|---|---|
| Painel | http://localhost:5173 |
| Backend (API e sistemas de exemplo) | http://localhost:8080 |
| PostgreSQL | localhost:5433 (usuário e senha `automatizador`) |

Para começar do zero (apagar robôs e histórico): `docker compose down -v`.

### Sem Docker (para desenvolver)

Precisa de Java 21, Maven, Node 22 e PostgreSQL 16 rodando na porta 5432.

```sql
-- no psql, como administrador
CREATE USER automatizador WITH PASSWORD 'automatizador';
CREATE DATABASE automatizador OWNER automatizador;
CREATE DATABASE automatizador_teste OWNER automatizador;  -- só para os testes
```

```bash
cd backend && mvn spring-boot:run     # na primeira vez o Playwright baixa o Chromium sozinho
cd frontend && npm install && npm run dev
```

Abra http://localhost:5173 (o Vite repassa `/api` para o backend na porta 8080).

### Sistemas de exemplo

Os robôs trabalham em dois sistemas fictícios que sobem junto com o backend. Dá para abrir e mexer neles:

- Portal do fornecedor: http://localhost:8080/sistemas/horizonte (compras@mercadoaurora.com.br / horizonte2026)
- Sistema de gestão antigo: http://localhost:8080/sistemas/gestao (robo / prisma@2026)

### Testando o webhook

Copie o endereço do robô em **Agenda e gatilhos** e chame, por exemplo:

```bash
curl -X POST http://localhost:5173/api/webhook/SEU_TOKEN -H "Content-Type: application/json" \
  -d '{"nome":"Loja Nova Era Ltda","documento":"11.444.777/0001-61","email":"compras@novaera.com.br","telefone":"(11) 4000-1000","cidade":"Osasco","uf":"SP"}'
```

## Testes

```bash
cd backend && mvn test   # precisa de um banco automatizador_teste
```

Os testes de integração sobem a aplicação inteira e rodam os robôs com Chromium de verdade contra os sistemas
de exemplo: cadastro com recusas, reprocesso com correção, sistema fora do ar (3 tentativas), portal com
paginação, se/senão e webhook.

## Tecnologias

Java 21, Spring Boot 3.5, Spring Data JPA, Flyway, Playwright for Java, Apache POI, PostgreSQL 16,
React 19, TypeScript, React Flow, TanStack Query, Tailwind CSS 4, Docker, GitHub Actions.

