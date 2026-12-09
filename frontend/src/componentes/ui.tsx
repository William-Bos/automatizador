import { X } from 'lucide-react'
import type { ButtonHTMLAttributes, ReactNode } from 'react'

type Variante = 'primario' | 'secundario' | 'perigo' | 'fantasma'

const VARIANTES: Record<Variante, string> = {
  primario: 'bg-marca-600 text-white hover:bg-marca-700 shadow-sm',
  secundario: 'bg-white text-slate-700 border border-slate-200 hover:bg-slate-50 shadow-sm',
  perigo: 'bg-white text-rose-600 border border-rose-200 hover:bg-rose-50',
  fantasma: 'text-slate-600 hover:bg-slate-100',
}

export function Botao({ variante = 'secundario', className = '', ...props }: ButtonHTMLAttributes<HTMLButtonElement> & { variante?: Variante }) {
  return (
    <button
      {...props}
      className={`inline-flex items-center justify-center gap-2 rounded-lg px-3.5 py-2 text-sm font-medium transition disabled:cursor-not-allowed disabled:opacity-50 ${VARIANTES[variante]} ${className}`}
    />
  )
}

export function Cartao({ children, className = '' }: { children: ReactNode; className?: string }) {
  return <div className={`rounded-xl border border-slate-200 bg-white shadow-sm ${className}`}>{children}</div>
}

export function Cabecalho({ titulo, subtitulo, acoes }: { titulo: string; subtitulo?: ReactNode; acoes?: ReactNode }) {
  return (
    <div className="mb-6 flex flex-wrap items-end justify-between gap-4">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight text-slate-900">{titulo}</h1>
        {subtitulo && <p className="mt-1 text-sm text-slate-500">{subtitulo}</p>}
      </div>
      {acoes && <div className="flex items-center gap-2">{acoes}</div>}
    </div>
  )
}

export function Carregando() {
  return (
    <div className="flex items-center justify-center py-20 text-sm text-slate-400">
      <span className="mr-2 size-4 animate-spin rounded-full border-2 border-slate-300 border-t-marca-600" />
      Carregando…
    </div>
  )
}

export function Vazio({ icone, titulo, texto, acao }: { icone: ReactNode; titulo: string; texto?: string; acao?: ReactNode }) {
  return (
    <div className="flex flex-col items-center justify-center px-6 py-14 text-center">
      <div className="mb-3 rounded-full bg-slate-100 p-3 text-slate-400">{icone}</div>
      <p className="font-medium text-slate-700">{titulo}</p>
      {texto && <p className="mt-1 max-w-sm text-sm text-slate-500">{texto}</p>}
      {acao && <div className="mt-4">{acao}</div>}
    </div>
  )
}

export function Modal({ titulo, aberto, aoFechar, children, largura = 'max-w-2xl' }: {
  titulo: string; aberto: boolean; aoFechar: () => void; children: ReactNode; largura?: string
}) {
  if (!aberto) return null
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4" onClick={aoFechar}>
      <div className={`max-h-[90vh] w-full ${largura} overflow-hidden rounded-2xl bg-white shadow-2xl`} onClick={(e) => e.stopPropagation()}>
        <div className="flex items-center justify-between border-b border-slate-100 px-5 py-3.5">
          <h2 className="font-semibold text-slate-900">{titulo}</h2>
          <button onClick={aoFechar} className="rounded-md p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-600"><X className="size-5" /></button>
        </div>
        <div className="max-h-[calc(90vh-60px)] overflow-auto">{children}</div>
      </div>
    </div>
  )
}

export function Interruptor({ ligado, aoMudar, titulo }: { ligado: boolean; aoMudar: (v: boolean) => void; titulo?: string }) {
  return (
    <button
      type="button"
      title={titulo}
      onClick={(e) => { e.stopPropagation(); aoMudar(!ligado) }}
      className={`relative inline-flex h-5 w-9 shrink-0 items-center rounded-full transition ${ligado ? 'bg-emerald-500' : 'bg-slate-300'}`}
    >
      <span className={`inline-block size-4 rounded-full bg-white shadow transition ${ligado ? 'translate-x-4.5' : 'translate-x-0.5'}`} />
    </button>
  )
}
