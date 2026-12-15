import type { Gatilho, StatusExecucao } from './api'

const FUSO = 'America/Sao_Paulo'

export function dataHora(iso?: string) {
  if (!iso) return '—'
  return new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short', timeZone: FUSO }).format(new Date(iso))
}

export function hora(iso?: string) {
  if (!iso) return '—'
  return new Intl.DateTimeFormat('pt-BR', { timeStyle: 'short', timeZone: FUSO }).format(new Date(iso))
}

function mesmoDia(a: Date, b: Date) {
  const f = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeZone: FUSO })
  return f.format(a) === f.format(b)
}

/** "hoje às 07:30", "ontem às 18:02", "12/12 às 07:30" */
export function quando(iso?: string) {
  if (!iso) return '—'
  const d = new Date(iso)
  const agora = new Date()
  const ontem = new Date(agora.getTime() - 86400000)
  const amanha = new Date(agora.getTime() + 86400000)
  const h = hora(iso)
  if (mesmoDia(d, agora)) return `hoje às ${h}`
  if (mesmoDia(d, ontem)) return `ontem às ${h}`
  if (mesmoDia(d, amanha)) return `amanhã às ${h}`
  const dia = new Intl.DateTimeFormat('pt-BR', { day: '2-digit', month: '2-digit', timeZone: FUSO }).format(d)
  return `${dia} às ${h}`
}

export function relativo(iso?: string) {
  if (!iso) return '—'
  const s = Math.round((Date.now() - new Date(iso).getTime()) / 1000)
  if (s < 45) return 'agora há pouco'
  if (s < 3600) return `há ${Math.round(s / 60)} min`
  if (s < 86400) return `há ${Math.round(s / 3600)} h`
  return quando(iso)
}

export function duracao(ms?: number) {
  if (ms === undefined || ms === null) return '—'
  if (ms < 1000) return `${ms} ms`
  const s = ms / 1000
  if (s < 60) return `${s.toFixed(s < 10 ? 1 : 0).replace('.', ',')} s`
  const m = Math.floor(s / 60)
  return `${m} min ${Math.round(s % 60)} s`
}

export function duracaoEntre(inicio?: string, fim?: string) {
  if (!inicio) return '—'
  const f = fim ? new Date(fim).getTime() : Date.now()
  return duracao(f - new Date(inicio).getTime())
}

export function tamanho(bytes: number) {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${Math.round(bytes / 1024)} KB`
  return `${(bytes / 1024 / 1024).toFixed(1).replace('.', ',')} MB`
}

export const ROTULO_STATUS: Record<StatusExecucao, string> = {
  NA_FILA: 'Na fila',
  RODANDO: 'Trabalhando',
  SUCESSO: 'Concluída',
  PARCIAL: 'Concluída com falhas',
  FALHA: 'Falhou',
  CANCELADA: 'Cancelada',
}

export const ROTULO_ORIGEM: Record<string, string> = {
  MANUAL: 'Manual',
  AGENDADA: 'Agendada',
  WEBHOOK: 'Webhook',
  REPROCESSO: 'Reprocesso',
  TESTE: 'Teste',
}

const DIAS: Record<string, string> = { 'MON-FRI': 'De segunda a sexta', '*': 'Todo dia' }

/** "0 30 7 * * MON-FRI" → "De segunda a sexta às 07:30" */
export function descreverAgenda(cron?: string) {
  if (!cron) return ''
  const [, min, horaCampo, , , dia] = cron.split(' ')
  const mm = min.padStart(2, '0')
  if (horaCampo.includes('/')) {
    const [inicio, passo] = horaCampo.split('/')
    return `A cada ${passo} h (a partir de ${inicio.padStart(2, '0')}:${mm})`
  }
  return `${DIAS[dia] ?? 'Todo dia'} às ${horaCampo.padStart(2, '0')}:${mm}`
}

export function descreverGatilho(gatilho: Gatilho, cron?: string) {
  if (gatilho === 'AGENDADO') return descreverAgenda(cron)
  if (gatilho === 'WEBHOOK') return 'Quando outro sistema chamar'
  return 'Quando você mandar'
}
