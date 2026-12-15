# Automatizador · robôs para tarefas repetitivas em sistemas web

Um construtor visual de robôs que fazem o trabalho repetitivo do jeito que uma pessoa faria: entrar no sistema, preencher formulário, copiar tabela, baixar relatório, conferir o resultado e gerar a planilha. Você monta o passo a passo arrastando blocos, e cada execução fica registrada com print de cada tela.

![Início](docs/prints/01-inicio.png)

## O que resolve
- **Horas digitando dados de planilha em sistema sem integração**: o robô cadastra linha por linha.
- **Relatórios baixados todo dia à mão**: o robô entra no portal no horário marcado, copia tudo e entrega a planilha.
- **Erro que trava o processo inteiro**: dado recusado (CPF inválido, cadastro repetido) fica anotado com o motivo e o robô segue; site fora do ar, ele espera e tenta de novo.
- **Refazer tudo por causa de três linhas**: corrige e reprocessa só o que falhou.
- **Saber se valeu a pena**: a tela inicial mostra quanto trabalho manual foi poupado.

| Editor de blocos | Acompanhando ao vivo |
|---|---|
| ![Editor](docs/prints/03-editor.png) | ![Executando](docs/prints/04-editor-executando.png) |

| Passo a passo com prints | Corrigir e reprocessar |
|---|---|
| ![Execução](docs/prints/05-execucao-passo-a-passo.png) | ![Reprocessar](docs/prints/06-corrigir-e-reprocessar.png) |

## Robôs prontos
1. **Cadastrar clientes da planilha** num sistema de gestão antigo, sem API, marcando as linhas recusadas para corrigir.
2. **Baixar pedidos novos do fornecedor** todo dia útil às 7h30, gerar a planilha para o estoque e guardar o comprovante.
3. **Consultar a situação dos pedidos** no portal e devolver a planilha atualizada, destacando os cancelados.
4. **Cadastrar o cliente que veio do site** assim que o formulário é enviado.

Os robôs podem rodar quando você mandar, num horário fixo ou quando outro sistema avisar.

**Tecnologias:** Java com Spring Boot, React, PostgreSQL e Playwright (navegador de verdade).

> Demonstração: as empresas e os sistemas usados nos exemplos são fictícios e vêm junto no projeto.

<sub>Documentação técnica: [docs/TECNICO.md](docs/TECNICO.md)</sub>
