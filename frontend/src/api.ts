export type StatusExecucao = 'NA_FILA' | 'RODANDO' | 'SUCESSO' | 'PARCIAL' | 'FALHA' | 'CANCELADA'
export type Gatilho = 'MANUAL' | 'AGENDADO' | 'WEBHOOK'

export interface Opcao { valor: string; rotulo: string }
export interface Campo {
  nome: string
  rotulo: string
  tipo: 'texto' | 'alvo' | 'variavel' | 'selecao' | 'multilinha' | 'numero' | 'arquivo' | 'hora' | 'booleano'
  obrigatorio: boolean
  ajuda?: string
  opcoes: Opcao[]
  padrao?: unknown
}
export interface DefinicaoBloco {
  tipo: string
  nome: string
  categoria: string
  descricao: string
  icone: string
  campos: Campo[]
  saidas: { id: string; rotulo: string }[]
  tentativasPadrao: number
  usaNavegador: boolean
}

export interface No {
  id: string
  tipo: string
  rotulo: string
  posicao: { x: number; y: number }
  config: Record<string, unknown>
}
export interface Ligacao { id: string; origem: string; destino: string; saida: string }
export interface Fluxo { nos: No[]; ligacoes: Ligacao[] }

export interface UltimaExecucao { id: number; status: StatusExecucao; criadaEm: string; itensOk: number; itensFalha: number }
export interface RoboResumo {
  id: number
  nome: string
  descricao: string
  ativo: boolean
  gatilho: Gatilho
  agendaCron?: string
  proximaExecucao?: string
  blocos: number
  ultimaExecucao?: UltimaExecucao
  atualizadoEm: string
}
export interface Robo {
  id: number
  nome: string
  descricao: string
  ativo: boolean
  gatilho: Gatilho
  agendaCron?: string
  proximaExecucao?: string
  webhookToken: string
  minutosPorItem: number
  fluxo: Fluxo
  atualizadoEm: string
}

export interface Execucao {
  id: number
  roboId: number
  robo: string
  status: StatusExecucao
  origem: 'MANUAL' | 'AGENDADA' | 'WEBHOOK' | 'REPROCESSO' | 'TESTE'
  criadaEm: string
  iniciadaEm?: string
  finalizadaEm?: string
  itensTotal: number
  itensOk: number
  itensFalha: number
  erro?: string
  execucaoOrigemId?: number
}
export interface Passo {
  id: number
  ordem: number
  noId: string
  tipo: string
  rotulo: string
  itemIndice?: number
  status: 'RODANDO' | 'OK' | 'FALHA'
  tentativas: number
  iniciadoEm: string
  duracaoMs: number
  detalhe?: string
  saida?: unknown
  temPrint: boolean
}
export interface Item {
  id: number
  noId: string
  indice: number
  dados: unknown
  status: 'PENDENTE' | 'OK' | 'FALHA'
  erro?: string
}
export interface ArquivoResumo {
  id: number
  nome: string
  tipo: string
  tamanho: number
  origem: 'ENTRADA' | 'GERADO' | 'BAIXADO'
  execucaoId?: number
  criadoEm: string
}
export interface ExecucaoDetalhe {
  execucao: Execucao
  entrada: Record<string, unknown>
  passos: Passo[]
  itens: Item[]
  arquivos: ArquivoResumo[]
}
export interface Resumo {
  execucoesHoje: number
  itensHoje: number
  falhasHoje: number
  horasEconomizadas30d: number
  minutosEconomizados30d: number
  taxaSucesso30d: number
  itens30d: number
  execucoes30d: number
  robosAtivos: number
  robosTotal: number
  naFila: number
  rodando: number
  dias: { data: string; sucesso: number; parcial: number; falha: number; itens: number }[]
  ultimas: Execucao[]
  proximos: { roboId: number; robo: string; quando: string }[]
}
export interface ModeloResumo { id: string; nome: string; descricao: string; categoria: string; blocos: number; tipos: string[] }

export class ErroApi extends Error {}

async function pedir<T>(caminho: string, opcoes: RequestInit = {}): Promise<T> {
  const resposta = await fetch(`/api${caminho}`, {
    ...opcoes,
    headers: opcoes.body instanceof FormData ? opcoes.headers : { 'Content-Type': 'application/json', ...opcoes.headers },
  })
  if (!resposta.ok) {
    let mensagem = `Erro ${resposta.status}`
    try {
      const corpo = await resposta.json()
      mensagem = corpo.detail ?? mensagem
    } catch {
      /* resposta sem corpo */
    }
    throw new ErroApi(mensagem)
  }
  if (resposta.status === 204) return undefined as T
  const texto = await resposta.text()
  return (texto ? JSON.parse(texto) : undefined) as T
}

const json = (corpo: unknown) => JSON.stringify(corpo ?? {})

export const api = {
  resumo: () => pedir<Resumo>('/inicio'),
  blocos: () => pedir<DefinicaoBloco[]>('/blocos'),
  robos: () => pedir<RoboResumo[]>('/robos'),
  robo: (id: number) => pedir<Robo>(`/robos/${id}`),
  criarRobo: (dados: { nome: string; descricao?: string; fluxo?: Fluxo }) =>
    pedir<Robo>('/robos', { method: 'POST', body: json(dados) }),
  salvarRobo: (id: number, dados: { nome: string; descricao: string; fluxo: Fluxo; minutosPorItem: number }) =>
    pedir<Robo>(`/robos/${id}`, { method: 'PUT', body: json(dados) }),
  ativar: (id: number, ativo: boolean) => pedir<Robo>(`/robos/${id}/ativar`, { method: 'POST', body: json({ ativo }) }),
  duplicar: (id: number) => pedir<Robo>(`/robos/${id}/duplicar`, { method: 'POST' }),
  apagarRobo: (id: number) => pedir<void>(`/robos/${id}`, { method: 'DELETE' }),
  executar: (id: number) => pedir<{ execucaoId: number }>(`/robos/${id}/executar`, { method: 'POST', body: '{}' }),
  execucoes: (filtro: { robo?: number; status?: string; limite?: number } = {}) => {
    const p = new URLSearchParams()
    if (filtro.robo) p.set('robo', String(filtro.robo))
    if (filtro.status) p.set('status', filtro.status)
    p.set('limite', String(filtro.limite ?? 50))
    return pedir<Execucao[]>(`/execucoes?${p}`)
  },
  execucao: (id: number) => pedir<ExecucaoDetalhe>(`/execucoes/${id}`),
  cancelar: (id: number) => pedir<Execucao>(`/execucoes/${id}/cancelar`, { method: 'POST' }),
  reprocessar: (id: number, correcoes?: Record<number, unknown>) =>
    pedir<Execucao>(`/execucoes/${id}/reprocessar`, { method: 'POST', body: json({ correcoes }) }),
  arquivos: () => pedir<ArquivoResumo[]>('/arquivos'),
  previa: (id: number) => pedir<Record<string, string>[]>(`/arquivos/${id}/previa`),
  enviarArquivo: (arquivo: File) => {
    const dados = new FormData()
    dados.append('arquivo', arquivo)
    return pedir<number>('/arquivos', { method: 'POST', body: dados })
  },
  apagarArquivo: (id: number) => pedir<void>(`/arquivos/${id}`, { method: 'DELETE' }),
  modelos: () => pedir<ModeloResumo[]>('/modelos'),
  usarModelo: (id: string) => pedir<Robo>(`/modelos/${id}/usar`, { method: 'POST' }),
}

export const urlArquivo = (id: number) => `/api/arquivos/${id}`
export const urlPrint = (passoId: number) => `/api/prints/${passoId}`
export const urlWebhook = (token: string) => `${window.location.origin}/api/webhook/${token}`
