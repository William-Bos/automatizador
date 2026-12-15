import { Handle, Position, type Node, type NodeProps } from '@xyflow/react'
import { CircleCheck, CircleX, Loader } from 'lucide-react'
import { createContext, useContext } from 'react'
import type { DefinicaoBloco } from '../api'
import { COR_CATEGORIA, Icone } from '../componentes/Icone'
import { descreverGatilho } from '../formato'

export type DadosBloco = {
  tipo: string
  rotulo: string
  config: Record<string, unknown>
}
export type NoEditor = Node<DadosBloco, 'bloco'>

/** Situação de cada bloco na execução acompanhada ao vivo. */
export type SituacaoBloco = { status: 'RODANDO' | 'OK' | 'FALHA'; ok: number; falha: number; detalhe?: string }

export const ContextoEditor = createContext<{
  catalogo: Record<string, DefinicaoBloco>
  situacao: Record<string, SituacaoBloco>
}>({ catalogo: {}, situacao: {} })

const t = (v: unknown) => (v === undefined || v === null ? '' : String(v))

export function resumoBloco(tipo: string, c: Record<string, unknown>): string {
  switch (tipo) {
    case 'gatilho': {
      if (c.tipo !== 'AGENDADO') return descreverGatilho((t(c.tipo) || 'MANUAL') as 'MANUAL')
      const [h, m] = (t(c.hora) || '07:00').split(':')
      const freq = t(c.frequencia) || 'dias_uteis'
      if (freq === 'a_cada_horas') return `A cada ${t(c.intervaloHoras) || 2} h`
      return `${freq === 'diario' ? 'Todo dia' : 'Seg. a sex.'} às ${h}:${m}`
    }
    case 'abrir_pagina': return t(c.url)
    case 'clicar': return `Em "${t(c.alvo)}"`
    case 'digitar': return `${t(c.alvo)}: ${c.secreto ? '••••••' : t(c.texto)}`
    case 'selecionar': return `${t(c.alvo)}: ${t(c.opcao)}`
    case 'esperar': return c.alvo ? `Até aparecer "${t(c.alvo)}"` : `${t(c.segundos) || 2} segundos`
    case 'conferir': return `Sucesso: ${t(c.sucesso)}`
    case 'ler_texto': return `${t(c.alvo)} → {{${t(c.variavel)}}}`
    case 'extrair_tabela': return `${t(c.alvo) || 'tabela'} → {{${t(c.variavel)}}}`
    case 'baixar_arquivo': return `Botão "${t(c.alvo)}"`
    case 'tirar_print': return t(c.descricao) || 'Foto da tela'
    case 'ler_planilha': return `${t(c.arquivo)} → {{${t(c.variavel)}}}`
    case 'gravar_planilha': return t(c.nome)
    case 'guardar_linha': return `Em {{${t(c.lista)}}}`
    case 'definir': return `{{${t(c.variavel)}}} = ${t(c.valor)}`
    case 'http': return `${t(c.metodo) || 'GET'} ${t(c.url)}`
    case 'se': return `${t(c.valor)} ${t(c.operador).replace('_', ' ')} ${t(c.comparar)}`
    case 'para_cada': return `${t(c.lista)} → {{${t(c.variavel)}}}`
    default: return ''
  }
}

const HANDLE_SAIDA: Record<string, { posicao: Position; estilo: React.CSSProperties; cor: string }> = {
  proximo: { posicao: Position.Bottom, estilo: {}, cor: '#94a3b8' },
  sim: { posicao: Position.Bottom, estilo: { left: '30%' }, cor: '#10b981' },
  nao: { posicao: Position.Bottom, estilo: { left: '70%' }, cor: '#f43f5e' },
  cada: { posicao: Position.Right, estilo: {}, cor: '#d946ef' },
  fim: { posicao: Position.Bottom, estilo: {}, cor: '#64748b' },
}

export function NoBloco({ id, data, selected }: NodeProps<NoEditor>) {
  const { catalogo, situacao } = useContext(ContextoEditor)
  const def = catalogo[data.tipo]
  const cor = COR_CATEGORIA[def?.categoria ?? 'Navegador'] ?? COR_CATEGORIA.Navegador
  const s = situacao[id]
  const anel = s?.status === 'RODANDO' ? 'ring-4 ring-marca-200 border-marca-500'
    : s?.status === 'FALHA' ? 'ring-4 ring-rose-100 border-rose-400'
    : s?.status === 'OK' ? 'border-emerald-400'
    : selected ? 'border-marca-500 ring-4 ring-marca-100' : 'border-slate-200'
  const saidas = def?.saidas ?? [{ id: 'proximo', rotulo: '' }]

  return (
    <div className={`relative w-[260px] rounded-xl border-2 bg-white shadow-sm transition ${anel}`}>
      {data.tipo !== 'gatilho' && <Handle type="target" position={Position.Top} style={{ background: '#94a3b8' }} />}
      <div className="flex items-start gap-3 p-3">
        <div className={`mt-0.5 rounded-lg p-2 ${cor.fundo} ${cor.texto}`}><Icone nome={def?.icone ?? ''} className="size-4" /></div>
        <div className="min-w-0 flex-1">
          <div className="text-[11px] font-medium tracking-wide text-slate-400 uppercase">{def?.nome ?? data.tipo}</div>
          <div className="truncate text-sm font-semibold text-slate-800">{data.rotulo || def?.nome}</div>
          <div className="truncate text-xs text-slate-500">{resumoBloco(data.tipo, data.config)}</div>
        </div>
        {s && (
          <div className="absolute -top-2.5 -right-2.5 flex items-center gap-1 rounded-full bg-white px-1.5 py-0.5 text-[11px] font-semibold shadow ring-1 ring-slate-200">
            {s.status === 'RODANDO' && <Loader className="size-3.5 animate-spin text-marca-600" />}
            {s.status === 'OK' && !s.falha && <CircleCheck className="size-3.5 text-emerald-600" />}
            {s.falha > 0 && <CircleX className="size-3.5 text-rose-600" />}
            {s.ok + s.falha > 1 && <span className="text-slate-600">{s.ok}{s.falha > 0 && <span className="text-rose-600"> / {s.falha}</span>}</span>}
          </div>
        )}
      </div>
      {saidas.length > 1 && (
        <div className="flex justify-around border-t border-slate-100 px-2 py-1 text-[10px] font-semibold text-slate-400 uppercase">
          {saidas.map((sd) => <span key={sd.id}>{sd.rotulo}</span>)}
        </div>
      )}
      {saidas.map((sd) => {
        const h = HANDLE_SAIDA[sd.id] ?? HANDLE_SAIDA.proximo
        return <Handle key={sd.id} id={sd.id} type="source" position={h.posicao} style={{ ...h.estilo, background: h.cor }} />
      })}
    </div>
  )
}

export const ROTULO_LIGACAO: Record<string, { texto: string; cor: string }> = {
  sim: { texto: 'Sim', cor: '#10b981' },
  nao: { texto: 'Não', cor: '#f43f5e' },
  cada: { texto: 'Cada item', cor: '#d946ef' },
  fim: { texto: 'Ao terminar', cor: '#64748b' },
}
