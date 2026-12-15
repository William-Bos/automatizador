import { useQuery } from '@tanstack/react-query'
import { ChevronRight, History } from 'lucide-react'
import { Link, useSearchParams } from 'react-router-dom'
import { api, type StatusExecucao } from '../api'
import { Selo } from '../componentes/Selo'
import { Cabecalho, Carregando, Cartao, Vazio } from '../componentes/ui'
import { dataHora, duracaoEntre, ROTULO_ORIGEM, ROTULO_STATUS } from '../formato'

const FILTRO = 'rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm outline-none focus:border-marca-500'

export function Execucoes() {
  const [params, setParams] = useSearchParams()
  const robo = params.get('robo') ? Number(params.get('robo')) : undefined
  const status = params.get('status') ?? ''
  const { data: robos } = useQuery({ queryKey: ['robos'], queryFn: api.robos })
  const { data } = useQuery({
    queryKey: ['execucoes', robo, status],
    queryFn: () => api.execucoes({ robo, status: status || undefined, limite: 100 }),
    refetchInterval: 3000,
  })
  const mudar = (chave: string, valor: string) => {
    const p = new URLSearchParams(params)
    if (valor) p.set(chave, valor); else p.delete(chave)
    setParams(p)
  }

  return (
    <div className="mx-auto max-w-6xl p-8">
      <Cabecalho titulo="Execuções" subtitulo="Tudo o que os robôs fizeram, passo a passo, com prints da tela." />
      <div className="mb-4 flex gap-3">
        <select aria-label="Robô" className={FILTRO} value={robo ?? ''} onChange={(e) => mudar('robo', e.target.value)}>
          <option value="">Todos os robôs</option>
          {robos?.map((r) => <option key={r.id} value={r.id}>{r.nome}</option>)}
        </select>
        <select aria-label="Situação" className={FILTRO} value={status} onChange={(e) => mudar('status', e.target.value)}>
          <option value="">Todas as situações</option>
          {(Object.keys(ROTULO_STATUS) as StatusExecucao[]).map((s) => <option key={s} value={s}>{ROTULO_STATUS[s]}</option>)}
        </select>
      </div>
      <Cartao className="overflow-hidden">
        {!data ? <Carregando /> : data.length === 0 ? (
          <Vazio icone={<History className="size-6" />} titulo="Nenhuma execução encontrada" texto="Quando um robô rodar, o histórico aparece aqui." />
        ) : (
          <table className="w-full text-sm">
            <thead className="bg-slate-50 text-left text-xs font-medium tracking-wide text-slate-500 uppercase">
              <tr>
                <th className="px-5 py-3">Robô</th>
                <th className="px-3 py-3">Situação</th>
                <th className="px-3 py-3">Início</th>
                <th className="px-3 py-3">Duração</th>
                <th className="px-3 py-3">Itens</th>
                <th className="px-3 py-3">Origem</th>
                <th />
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {data.map((e) => (
                <tr key={e.id} className="group hover:bg-slate-50">
                  <td className="px-5 py-3">
                    <Link to={`/execucoes/${e.id}`} className="font-medium text-slate-800 group-hover:text-marca-700">{e.robo}</Link>
                    <div className="text-xs text-slate-400">#{e.id}{e.execucaoOrigemId && ` · reprocesso da #${e.execucaoOrigemId}`}</div>
                  </td>
                  <td className="px-3 py-3"><Selo status={e.status} /></td>
                  <td className="px-3 py-3 text-slate-600">{dataHora(e.iniciadaEm ?? e.criadaEm)}</td>
                  <td className="px-3 py-3 text-slate-600">{duracaoEntre(e.iniciadaEm, e.finalizadaEm)}</td>
                  <td className="px-3 py-3">
                    {e.itensTotal > 0 ? (
                      <span className="text-slate-600"><b className="font-semibold text-emerald-700">{e.itensOk}</b> ok
                        {e.itensFalha > 0 && <> · <b className="font-semibold text-rose-600">{e.itensFalha}</b> falha{e.itensFalha > 1 && 's'}</>}
                      </span>
                    ) : <span className="text-slate-400">—</span>}
                  </td>
                  <td className="px-3 py-3 text-slate-500">{ROTULO_ORIGEM[e.origem]}</td>
                  <td className="pr-4"><Link to={`/execucoes/${e.id}`}><ChevronRight className="size-4 text-slate-300" /></Link></td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </Cartao>
    </div>
  )
}
