import { Ban, CircleAlert, CircleCheck, CircleX, Clock, Loader } from 'lucide-react'
import type { StatusExecucao } from '../api'
import { ROTULO_STATUS } from '../formato'

const ESTILO: Record<StatusExecucao, string> = {
  NA_FILA: 'bg-slate-100 text-slate-600',
  RODANDO: 'bg-marca-50 text-marca-700',
  SUCESSO: 'bg-emerald-50 text-emerald-700',
  PARCIAL: 'bg-amber-50 text-amber-700',
  FALHA: 'bg-rose-50 text-rose-700',
  CANCELADA: 'bg-slate-100 text-slate-500',
}

export function IconeStatus({ status, className = 'size-4' }: { status: StatusExecucao; className?: string }) {
  switch (status) {
    case 'SUCESSO': return <CircleCheck className={`${className} text-emerald-600`} />
    case 'PARCIAL': return <CircleAlert className={`${className} text-amber-500`} />
    case 'FALHA': return <CircleX className={`${className} text-rose-600`} />
    case 'RODANDO': return <Loader className={`${className} animate-spin text-marca-600`} />
    case 'CANCELADA': return <Ban className={`${className} text-slate-400`} />
    default: return <Clock className={`${className} text-slate-400`} />
  }
}

export function Selo({ status }: { status: StatusExecucao }) {
  return (
    <span className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 text-xs font-medium whitespace-nowrap ${ESTILO[status]}`}>
      <IconeStatus status={status} className="size-3.5" />
      {ROTULO_STATUS[status]}
    </span>
  )
}
