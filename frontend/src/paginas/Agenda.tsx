import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { CalendarClock, Check, Copy, Webhook } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { api, urlWebhook } from '../api'
import { Cabecalho, Carregando, Cartao, Interruptor, Vazio } from '../componentes/ui'
import { descreverAgenda, quando } from '../formato'

function CopiarEndereco({ token }: { token: string }) {
  const [copiado, setCopiado] = useState(false)
  const url = urlWebhook(token)
  return (
    <div className="mt-2 flex items-center gap-2">
      <code className="min-w-0 flex-1 truncate rounded-md bg-slate-100 px-2 py-1.5 text-xs text-slate-700">POST {url}</code>
      <button
        className="rounded-md p-1.5 text-slate-500 hover:bg-slate-100"
        title="Copiar endereço"
        onClick={() => { navigator.clipboard?.writeText(url); setCopiado(true); setTimeout(() => setCopiado(false), 1500) }}
      >
        {copiado ? <Check className="size-4 text-emerald-600" /> : <Copy className="size-4" />}
      </button>
    </div>
  )
}

export function Agenda() {
  const cliente = useQueryClient()
  const { data: robos } = useQuery({ queryKey: ['robos'], queryFn: api.robos, refetchInterval: 10000 })
  const agendados = robos?.filter((r) => r.gatilho === 'AGENDADO') ?? []
  const webhooks = robos?.filter((r) => r.gatilho === 'WEBHOOK') ?? []
  const detalhes = useQuery({
    queryKey: ['webhooks', webhooks.map((w) => w.id).join(',')],
    queryFn: () => Promise.all(webhooks.map((w) => api.robo(w.id))),
    enabled: webhooks.length > 0,
  })
  const ativar = useMutation({ mutationFn: ({ id, v }: { id: number; v: boolean }) => api.ativar(id, v), onSuccess: () => cliente.invalidateQueries() })

  if (!robos) return <div className="p-8"><Carregando /></div>
  return (
    <div className="mx-auto max-w-5xl p-8">
      <Cabecalho titulo="Agenda e gatilhos" subtitulo="Quando cada robô começa sozinho: num horário fixo ou quando outro sistema avisa." />

      <h2 className="mb-3 flex items-center gap-2 font-semibold text-slate-900"><CalendarClock className="size-5 text-slate-400" />Agendados</h2>
      <Cartao className="mb-8">
        {agendados.length === 0 ? (
          <Vazio icone={<CalendarClock className="size-6" />} titulo="Nenhum robô agendado" texto='No editor, mude o bloco "Quando começar" para "Num horário agendado".' />
        ) : (
          <ul className="divide-y divide-slate-100">
            {agendados.map((r) => (
              <li key={r.id} className="flex items-center gap-4 px-5 py-4">
                <Interruptor ligado={r.ativo} aoMudar={(v) => ativar.mutate({ id: r.id, v })} />
                <div className="min-w-0 flex-1">
                  <Link to={`/robos/${r.id}`} className="font-medium text-slate-800 hover:text-marca-700">{r.nome}</Link>
                  <div className="text-sm text-slate-500">{descreverAgenda(r.agendaCron)}</div>
                </div>
                <div className="text-right text-sm">
                  <div className="text-xs text-slate-400">Próxima vez</div>
                  <div className="font-medium text-slate-700">{r.ativo ? quando(r.proximaExecucao) : 'Pausado'}</div>
                </div>
              </li>
            ))}
          </ul>
        )}
      </Cartao>

      <h2 className="mb-1 flex items-center gap-2 font-semibold text-slate-900"><Webhook className="size-5 text-slate-400" />Chamados por outros sistemas (webhook)</h2>
      <p className="mb-3 text-sm text-slate-500">Cole o endereço no seu site, loja virtual ou formulário. Cada chamada coloca o robô para trabalhar com os dados recebidos.</p>
      <Cartao>
        {webhooks.length === 0 ? (
          <Vazio icone={<Webhook className="size-6" />} titulo="Nenhum robô chamado por webhook" />
        ) : (
          <ul className="divide-y divide-slate-100">
            {webhooks.map((r) => {
              const det = detalhes.data?.find((d) => d.id === r.id)
              return (
                <li key={r.id} className="px-5 py-4">
                  <div className="flex items-center gap-4">
                    <Interruptor ligado={r.ativo} aoMudar={(v) => ativar.mutate({ id: r.id, v })} />
                    <Link to={`/robos/${r.id}`} className="flex-1 font-medium text-slate-800 hover:text-marca-700">{r.nome}</Link>
                    {r.ultimaExecucao && <span className="text-xs text-slate-500">Última chamada {quando(r.ultimaExecucao.criadaEm)}</span>}
                  </div>
                  {det && <CopiarEndereco token={det.webhookToken} />}
                </li>
              )
            })}
          </ul>
        )}
      </Cartao>
    </div>
  )
}
