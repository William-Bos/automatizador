import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  addEdge, Background, BackgroundVariant, Controls, MarkerType, MiniMap, ReactFlow, ReactFlowProvider,
  useEdgesState, useNodesState, useReactFlow, type Connection, type Edge,
} from '@xyflow/react'
import '@xyflow/react/dist/style.css'
import { ArrowLeft, Check, ExternalLink, Loader, Play, Save, X } from 'lucide-react'
import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { api, ErroApi, type DefinicaoBloco, type Fluxo, type Robo } from '../api'
import { Selo } from '../componentes/Selo'
import { Botao, Carregando } from '../componentes/ui'
import { duracaoEntre } from '../formato'
import { IconeGatilho } from '../paginas/Robos'
import { ContextoEditor, NoBloco, ROTULO_LIGACAO, type NoEditor, type SituacaoBloco } from './NoBloco'
import { PainelConfig } from './PainelConfig'
import { Paleta } from './Paleta'

const tiposNo = { bloco: NoBloco }

function estiloLigacao(saida: string): Partial<Edge> {
  const r = ROTULO_LIGACAO[saida]
  const cor = r?.cor ?? '#94a3b8'
  return {
    sourceHandle: saida,
    label: r?.texto,
    style: { stroke: cor },
    labelStyle: { fill: cor, fontWeight: 600, fontSize: 11 },
    labelBgStyle: { fill: '#fff' },
    markerEnd: { type: MarkerType.ArrowClosed, color: cor },
    type: 'smoothstep',
  }
}

function paraEditor(fluxo: Fluxo): { nos: NoEditor[]; ligacoes: Edge[] } {
  return {
    nos: fluxo.nos.map((n) => ({
      id: n.id, type: 'bloco', position: { x: n.posicao?.x ?? 0, y: n.posicao?.y ?? 0 },
      data: { tipo: n.tipo, rotulo: n.rotulo, config: n.config ?? {} }, deletable: n.tipo !== 'gatilho',
    })),
    ligacoes: fluxo.ligacoes.map((l) => ({ id: l.id, source: l.origem, target: l.destino, ...estiloLigacao(l.saida || 'proximo') })),
  }
}

function paraFluxo(nos: NoEditor[], ligacoes: Edge[]): Fluxo {
  return {
    nos: nos.map((n) => ({ id: n.id, tipo: n.data.tipo, rotulo: n.data.rotulo, posicao: n.position, config: n.data.config })),
    ligacoes: ligacoes.map((l) => ({ id: l.id, origem: l.source, destino: l.target, saida: l.sourceHandle ?? 'proximo' })),
  }
}

/** Nomes de dados disponíveis: os criados por blocos anteriores e os fixos da execução. */
function variaveisDisponiveis(nos: NoEditor[]): string[] {
  const v = new Set<string>()
  for (const n of nos) {
    const nome = n.data.config.variavel ?? (n.data.tipo === 'guardar_linha' ? n.data.config.lista : undefined)
    if (nome) v.add(String(nome))
    if (n.data.tipo === 'gatilho' && n.data.config.tipo === 'WEBHOOK') v.add('entrada')
  }
  return [...v, 'numeroItem', 'hoje', 'data']
}

let contador = 0
const novoId = (tipo: string) => `${tipo}-${Date.now().toString(36)}${(contador++).toString(36)}`

function valoresPadrao(def: DefinicaoBloco): Record<string, unknown> {
  const c: Record<string, unknown> = {}
  for (const campo of def.campos) if (campo.padrao !== undefined && campo.padrao !== null) c[campo.nome] = campo.padrao
  return c
}

function Tela({ robo, blocos }: { robo: Robo; blocos: DefinicaoBloco[] }) {
  const catalogo = useMemo(() => Object.fromEntries(blocos.map((b) => [b.tipo, b])), [blocos])
  const inicial = useMemo(() => paraEditor(robo.fluxo), [robo])
  const [nos, setNos, aoMudarNos] = useNodesState<NoEditor>(inicial.nos)
  const [ligacoes, setLigacoes, aoMudarLigacoes] = useEdgesState<Edge>(inicial.ligacoes)
  const [nome, setNome] = useState(robo.nome)
  const [alterado, setAlterado] = useState(false)
  const [selecionado, setSelecionado] = useState<string | null>(null)
  const [erro, setErro] = useState<string | null>(null)
  const [salvoAgora, setSalvoAgora] = useState(false)
  const [execucaoId, setExecucaoId] = useState<number | null>(null)
  const { screenToFlowPosition, setViewport } = useReactFlow()
  const cliente = useQueryClient()
  const area = useRef<HTMLDivElement>(null)

  const marcar = () => { setAlterado(true); setSalvoAgora(false) }

  const salvar = useMutation({
    mutationFn: () => api.salvarRobo(robo.id, { nome, descricao: robo.descricao, fluxo: paraFluxo(nos, ligacoes), minutosPorItem: robo.minutosPorItem }),
    onSuccess: (r) => {
      setAlterado(false); setErro(null); setSalvoAgora(true)
      cliente.setQueryData(['robo', robo.id], r)
      cliente.invalidateQueries({ queryKey: ['robos'] })
    },
    onError: (e) => setErro(e instanceof ErroApi ? e.message : 'Não consegui salvar'),
  })

  const executar = useMutation({
    mutationFn: async () => {
      if (alterado) await salvar.mutateAsync()
      return api.executar(robo.id)
    },
    onSuccess: (r) => setExecucaoId(r.execucaoId),
    onError: (e) => setErro(e instanceof ErroApi ? e.message : 'Não consegui executar'),
  })

  const { data: acompanhamento } = useQuery({
    queryKey: ['execucao', execucaoId],
    queryFn: () => api.execucao(execucaoId!),
    enabled: execucaoId !== null,
    refetchInterval: (q) => {
      const s = q.state.data?.execucao.status
      return s && s !== 'NA_FILA' && s !== 'RODANDO' ? false : 800
    },
  })

  const situacao = useMemo(() => {
    const mapa: Record<string, SituacaoBloco> = {}
    for (const p of acompanhamento?.passos ?? []) {
      const s = mapa[p.noId] ?? { status: 'OK', ok: 0, falha: 0 }
      if (p.status === 'OK') s.ok++
      if (p.status === 'FALHA') s.falha++
      s.status = p.status
      s.detalhe = p.detalhe
      mapa[p.noId] = s
    }
    return mapa
  }, [acompanhamento])

  // Ctrl+S salva
  useEffect(() => {
    const tecla = (e: KeyboardEvent) => {
      if ((e.ctrlKey || e.metaKey) && e.key === 's') { e.preventDefault(); salvar.mutate() }
    }
    window.addEventListener('keydown', tecla)
    return () => window.removeEventListener('keydown', tecla)
  }, [salvar])

  const aoConectar = useCallback((c: Connection) => {
    marcar()
    setLigacoes((atual) => {
      // cada saída liga em um só bloco: a nova ligação substitui a anterior
      const sem = atual.filter((l) => !(l.source === c.source && (l.sourceHandle ?? 'proximo') === (c.sourceHandle ?? 'proximo')))
      const saida = c.sourceHandle ?? 'proximo'
      return addEdge({ ...c, id: `${c.source}-${saida}-${c.target}`, ...estiloLigacao(saida) }, sem)
    })
  }, [setLigacoes])

  const adicionar = useCallback((tipo: string, posicao?: { x: number; y: number }) => {
    const def = catalogo[tipo]
    if (!def) return
    const id = novoId(tipo)
    const anterior = nos.find((n) => n.id === selecionado)
    const pos = posicao ?? (anterior ? { x: anterior.position.x, y: anterior.position.y + 118 } : { x: 0, y: (nos.length + 1) * 118 })
    setNos((atual) => [...atual.map((n) => ({ ...n, selected: false })),
      { id, type: 'bloco', position: pos, selected: true, data: { tipo, rotulo: def.nome, config: valoresPadrao(def) } }])
    if (anterior && !posicao) {
      const saida = catalogo[anterior.data.tipo]?.saidas[0]?.id ?? 'proximo'
      const jaTem = ligacoes.some((l) => l.source === anterior.id && (l.sourceHandle ?? 'proximo') === saida)
      if (!jaTem) aoConectar({ source: anterior.id, target: id, sourceHandle: saida, targetHandle: null })
    }
    setSelecionado(id)
    marcar()
  }, [catalogo, nos, ligacoes, selecionado, setNos, aoConectar])

  const aoSoltar = (e: React.DragEvent) => {
    e.preventDefault()
    const tipo = e.dataTransfer.getData('application/bloco')
    if (tipo) adicionar(tipo, screenToFlowPosition({ x: e.clientX - 130, y: e.clientY - 30 }))
  }

  const noSelecionado = nos.find((n) => n.id === selecionado)
  const situacaoExec = acompanhamento?.execucao
  const passoAtual = acompanhamento?.passos.at(-1)

  return (
    <ContextoEditor.Provider value={{ catalogo, situacao }}>
      <div className="flex h-full flex-col">
        <header className="flex items-center gap-3 border-b border-slate-200 bg-white px-4 py-2.5">
          <Link to="/robos" className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100"><ArrowLeft className="size-5" /></Link>
          <div className="min-w-0 flex-1">
            <input
              aria-label="Nome do robô"
              value={nome}
              onChange={(e) => { setNome(e.target.value); marcar() }}
              className="w-full max-w-xl rounded-md px-1.5 py-0.5 text-lg font-semibold text-slate-900 outline-none hover:bg-slate-50 focus:bg-slate-50"
            />
            <div className="flex items-center gap-1.5 px-1.5 text-xs text-slate-500">
              <IconeGatilho gatilho={robo.gatilho} className="size-3.5" />
              {robo.ativo ? 'Ligado' : 'Pausado'} · {nos.length} blocos
              {alterado && <span className="ml-2 rounded bg-amber-50 px-1.5 text-amber-700">Alterações não salvas</span>}
              {salvoAgora && !alterado && <span className="ml-2 flex items-center gap-1 text-emerald-600"><Check className="size-3" />Salvo</span>}
            </div>
          </div>
          <Botao onClick={() => salvar.mutate()} disabled={salvar.isPending}><Save className="size-4" />Salvar</Botao>
          <Botao variante="primario" onClick={() => executar.mutate()} disabled={executar.isPending || situacaoExec?.status === 'RODANDO'}>
            {situacaoExec?.status === 'RODANDO' || situacaoExec?.status === 'NA_FILA' ? <Loader className="size-4 animate-spin" /> : <Play className="size-4" />}
            Executar agora
          </Botao>
        </header>
        {erro && (
          <div className="flex items-center gap-2 border-b border-rose-200 bg-rose-50 px-4 py-2 text-sm text-rose-700">
            {erro}<button className="ml-auto" onClick={() => setErro(null)}><X className="size-4" /></button>
          </div>
        )}
        <div className="flex min-h-0 flex-1">
          <Paleta blocos={blocos} aoAdicionar={(t) => adicionar(t)} />
          <div className="relative min-w-0 flex-1" ref={area} onDragOver={(e) => e.preventDefault()} onDrop={aoSoltar}>
            <ReactFlow
              nodes={nos}
              edges={ligacoes}
              nodeTypes={tiposNo}
              onNodesChange={(m) => { if (m.toArray().some((x) => x.type !== 'select' && x.type !== 'dimensions')) marcar(); aoMudarNos(m) }}
              onEdgesChange={(m) => { if (m.getByType('remove').length > 0) marcar(); aoMudarLigacoes(m) }}
              onConnect={aoConectar}
              onNodeClick={(_, n) => setSelecionado(n.id)}
              onPaneClick={() => setSelecionado(null)}
              onInit={() => {
                // mostra o começo do robô em tamanho legível, em vez de encolher tudo para caber
                const largura = area.current?.clientWidth ?? 1000
                const xs = nos.map((n) => n.position.x)
                const minX = Math.min(...xs), maxX = Math.max(...xs) + 260
                const minY = Math.min(...nos.map((n) => n.position.y))
                const zoom = Math.max(0.7, Math.min(1, (largura - 120) / (maxX - minX)))
                setViewport({ x: (largura - (maxX - minX) * zoom) / 2 - minX * zoom, y: 40 - minY * zoom, zoom })
              }}
              minZoom={0.2}
              deleteKeyCode={['Delete', 'Backspace']}
              proOptions={{ hideAttribution: true }}
            >
              <Background variant={BackgroundVariant.Dots} gap={20} size={1.2} color="#cbd5e1" />
              <Controls showInteractive={false} position="bottom-left" />
              <MiniMap pannable zoomable position="bottom-right" className="!rounded-lg !border !border-slate-200" maskColor="rgb(241 245 249 / 0.7)" />
            </ReactFlow>
            {situacaoExec && (
              <div className="absolute top-4 left-1/2 z-10 flex w-[560px] -translate-x-1/2 items-center gap-3 rounded-xl border border-slate-200 bg-white/95 px-4 py-3 shadow-lg backdrop-blur">
                <Selo status={situacaoExec.status} />
                <div className="min-w-0 flex-1 text-sm">
                  {situacaoExec.status === 'RODANDO' || situacaoExec.status === 'NA_FILA' ? (
                    <span className="block truncate text-slate-600">{!passoAtual ? 'Abrindo o navegador…' : passoAtual.status === 'RODANDO' ? `${passoAtual.rotulo}…` : `${passoAtual.rotulo}: ${passoAtual.detalhe ?? ''}`}</span>
                  ) : (
                    <span className="text-slate-600">{situacaoExec.erro ?? 'Tudo certo'} · {duracaoEntre(situacaoExec.iniciadaEm, situacaoExec.finalizadaEm)}</span>
                  )}
                  {situacaoExec.itensTotal > 0 && (
                    <div className="mt-1.5 flex h-1.5 overflow-hidden rounded-full bg-slate-100">
                      <div className="bg-emerald-500" style={{ width: `${(situacaoExec.itensOk / situacaoExec.itensTotal) * 100}%` }} />
                      <div className="bg-rose-500" style={{ width: `${(situacaoExec.itensFalha / situacaoExec.itensTotal) * 100}%` }} />
                    </div>
                  )}
                </div>
                <Link to={`/execucoes/${situacaoExec.id}`} className="flex items-center gap-1 text-sm font-medium text-marca-600 hover:underline">Detalhes<ExternalLink className="size-3.5" /></Link>
                {situacaoExec.status !== 'RODANDO' && situacaoExec.status !== 'NA_FILA' && (
                  <button onClick={() => setExecucaoId(null)} className="text-slate-400 hover:text-slate-600"><X className="size-4" /></button>
                )}
              </div>
            )}
          </div>
          {noSelecionado && catalogo[noSelecionado.data.tipo] && (
            <PainelConfig
              key={noSelecionado.id}
              no={noSelecionado}
              def={catalogo[noSelecionado.data.tipo]}
              variaveis={variaveisDisponiveis(nos)}
              aoMudar={(d) => { marcar(); setNos((atual) => atual.map((n) => n.id === noSelecionado.id ? { ...n, data: { ...n.data, ...d } } : n)) }}
              aoApagar={() => {
                marcar()
                setNos((atual) => atual.filter((n) => n.id !== noSelecionado.id))
                setLigacoes((atual) => atual.filter((l) => l.source !== noSelecionado.id && l.target !== noSelecionado.id))
                setSelecionado(null)
              }}
            />
          )}
        </div>
      </div>
    </ContextoEditor.Provider>
  )
}

export function Editor() {
  const { id } = useParams()
  const navegar = useNavigate()
  const { data: robo, error } = useQuery({ queryKey: ['robo', Number(id)], queryFn: () => api.robo(Number(id)), staleTime: Infinity })
  const { data: blocos } = useQuery({ queryKey: ['blocos'], queryFn: api.blocos, staleTime: Infinity })
  if (error) return <div className="p-8 text-sm text-slate-500">Robô não encontrado. <button className="text-marca-600 underline" onClick={() => navegar('/robos')}>Voltar</button></div>
  if (!robo || !blocos) return <Carregando />
  return (
    <ReactFlowProvider>
      <Tela key={robo.id} robo={robo} blocos={blocos} />
    </ReactFlowProvider>
  )
}
