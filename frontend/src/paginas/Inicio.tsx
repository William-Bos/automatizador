import { useQuery } from '@tanstack/react-query'
import { CalendarClock, ChevronRight, CircleCheck, Clock, Layers, Timer, Workflow } from 'lucide-react'
import { Link } from 'react-router-dom'
import { api, type Resumo } from '../api'
import { Selo } from '../componentes/Selo'
import { Cabecalho, Carregando, Cartao } from '../componentes/ui'
import { duracaoEntre, quando, relativo } from '../formato'

function Indicador({ icone, rotulo, valor, detalhe }: { icone: React.ReactNode; rotulo: string; valor: string; detalhe: string }) {
  return (
    <Cartao className="p-5">
      <div className="flex items-center gap-2 text-sm text-slate-500">{icone}{rotulo}</div>
      <div className="mt-2 text-3xl font-semibold tracking-tight text-slate-900">{valor}</div>
      <div className="mt-1 text-xs text-slate-500">{detalhe}</div>
    </Cartao>
  )
}

function Grafico({ dias }: { dias: Resumo['dias'] }) {
  const max = Math.max(1, ...dias.map((d) => d.sucesso + d.parcial + d.falha))
  const semana = new Intl.DateTimeFormat('pt-BR', { weekday: 'short', timeZone: 'UTC' })
  return (
    <div>
      <div className="flex h-40 items-end gap-2">
        {dias.map((d) => {
          const total = d.sucesso + d.parcial + d.falha
          return (
            <div key={d.data} className="group relative flex h-full flex-1 flex-col justify-end">
              <div className="pointer-events-none absolute -top-2 left-1/2 z-10 hidden -translate-x-1/2 -translate-y-full rounded-md bg-slate-900 px-2 py-1 text-[11px] whitespace-nowrap text-white group-hover:block">
                {total} execuções · {d.itens} itens
              </div>
              <div className="flex flex-col-reverse overflow-hidden rounded-md" style={{ height: `${(total / max) * 100}%`, minHeight: total ? 4 : 0 }}>
                <div className="bg-emerald-500" style={{ flex: d.sucesso }} />
                <div className="bg-amber-400" style={{ flex: d.parcial }} />
                <div className="bg-rose-500" style={{ flex: d.falha }} />
              </div>
              {!total && <div className="h-1 rounded bg-slate-100" />}
            </div>
          )
        })}
      </div>
      <div className="mt-2 flex gap-2 text-center text-[11px] text-slate-400">
        {dias.map((d) => (
          <div key={d.data} className="flex-1">{semana.format(new Date(d.data)).replace('.', '')}</div>
        ))}
      </div>
      <div className="mt-3 flex gap-4 text-xs text-slate-500">
        <span className="flex items-center gap-1.5"><span className="size-2.5 rounded-sm bg-emerald-500" />Concluídas</span>
        <span className="flex items-center gap-1.5"><span className="size-2.5 rounded-sm bg-amber-400" />Com falhas</span>
        <span className="flex items-center gap-1.5"><span className="size-2.5 rounded-sm bg-rose-500" />Falharam</span>
      </div>
    </div>
  )
}

export function Inicio() {
  const { data } = useQuery({ queryKey: ['resumo'], queryFn: api.resumo, refetchInterval: 5000 })
  if (!data) return <div className="p-8"><Carregando /></div>
  const horas = data.minutosEconomizados30d >= 60
    ? `${Math.floor(data.minutosEconomizados30d / 60)}h${String(data.minutosEconomizados30d % 60).padStart(2, '0')}`
    : `${data.minutosEconomizados30d} min`
  const reprocessadas = new Set(data.ultimas.map((e) => e.execucaoOrigemId))
  const atencao = data.ultimas.filter((e) => (e.status === 'FALHA' || e.status === 'PARCIAL') && !reprocessadas.has(e.id))

  return (
    <div className="mx-auto max-w-6xl p-8">
      <Cabecalho titulo="Início" subtitulo="O que seus robôs fizeram nos últimos dias" />

      <div className="grid grid-cols-4 gap-4">
        <Indicador icone={<Timer className="size-4" />} rotulo="Trabalho manual poupado" valor={horas} detalhe="nos últimos 30 dias" />
        <Indicador icone={<Layers className="size-4" />} rotulo="Itens processados hoje" valor={String(data.itensHoje)} detalhe={`em ${data.execucoesHoje} execuções`} />
        <Indicador icone={<CircleCheck className="size-4" />} rotulo="Taxa de acerto" valor={`${data.taxaSucesso30d}%`} detalhe={`de ${data.itens30d} itens em 30 dias`} />
        <Indicador icone={<Workflow className="size-4" />} rotulo="Robôs ligados" valor={`${data.robosAtivos}`} detalhe={`de ${data.robosTotal} robôs`} />
      </div>

      <div className="mt-6 grid grid-cols-3 gap-6">
        <Cartao className="col-span-2 p-5">
          <h2 className="mb-5 font-semibold text-slate-900">Execuções nos últimos 14 dias</h2>
          <Grafico dias={data.dias} />
        </Cartao>
        <Cartao className="p-5">
          <h2 className="mb-4 flex items-center gap-2 font-semibold text-slate-900"><CalendarClock className="size-4 text-slate-400" />Próximos agendamentos</h2>
          {data.proximos.length === 0 && <p className="text-sm text-slate-500">Nenhum robô agendado.</p>}
          <ul className="space-y-3">
            {data.proximos.map((p) => (
              <li key={p.roboId}>
                <Link to={`/robos/${p.roboId}`} className="block rounded-lg border border-slate-100 p-3 hover:bg-slate-50">
                  <div className="text-sm font-medium text-slate-800">{p.robo}</div>
                  <div className="mt-0.5 flex items-center gap-1.5 text-xs text-slate-500"><Clock className="size-3" />{quando(p.quando)}</div>
                </Link>
              </li>
            ))}
          </ul>
        </Cartao>
      </div>

      <div className="mt-6 grid grid-cols-3 gap-6">
        <Cartao className="col-span-2">
          <div className="flex items-center justify-between border-b border-slate-100 px-5 py-4">
            <h2 className="font-semibold text-slate-900">Últimas execuções</h2>
            <Link to="/execucoes" className="text-sm font-medium text-marca-600 hover:underline">Ver todas</Link>
          </div>
          <ul className="divide-y divide-slate-100">
            {data.ultimas.map((e) => (
              <li key={e.id}>
                <Link to={`/execucoes/${e.id}`} className="flex items-center gap-4 px-5 py-3 hover:bg-slate-50">
                  <div className="min-w-0 flex-1">
                    <div className="truncate text-sm font-medium text-slate-800">{e.robo}</div>
                    <div className="text-xs text-slate-500">
                      {relativo(e.criadaEm)} · {duracaoEntre(e.iniciadaEm, e.finalizadaEm)}
                      {e.itensTotal > 0 && ` · ${e.itensOk} de ${e.itensTotal} itens`}
                    </div>
                  </div>
                  <Selo status={e.status} />
                  <ChevronRight className="size-4 text-slate-300" />
                </Link>
              </li>
            ))}
            {data.ultimas.length === 0 && <li className="px-5 py-8 text-center text-sm text-slate-500">Nenhuma execução ainda. Abra um robô e clique em Executar.</li>}
          </ul>
        </Cartao>
        <Cartao className="p-5">
          <h2 className="mb-1 font-semibold text-slate-900">Precisa da sua atenção</h2>
          <p className="mb-4 text-xs text-slate-500">Itens que o sistema recusou ou que falharam. Corrija e reprocesse só eles.</p>
          {atencao.length === 0 && (
            <div className="flex items-center gap-2 rounded-lg bg-emerald-50 p-3 text-sm text-emerald-700"><CircleCheck className="size-4" />Tudo em dia</div>
          )}
          <ul className="space-y-2">
            {atencao.slice(0, 4).map((e) => (
              <li key={e.id}>
                <Link to={`/execucoes/${e.id}`} className="block rounded-lg border border-amber-200 bg-amber-50/50 p-3 hover:bg-amber-50">
                  <div className="text-sm font-medium text-slate-800">{e.robo}</div>
                  <div className="mt-0.5 text-xs text-amber-700">{e.erro ?? 'Falhou'} · {relativo(e.criadaEm)}</div>
                </Link>
              </li>
            ))}
          </ul>
        </Cartao>
      </div>
    </div>
  )
}
