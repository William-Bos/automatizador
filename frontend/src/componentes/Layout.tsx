import { CalendarClock, FolderOpen, History, LayoutDashboard, LayoutTemplate, Workflow } from 'lucide-react'
import { NavLink, Outlet } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { api } from '../api'

const MENU = [
  { para: '/', rotulo: 'Início', icone: LayoutDashboard },
  { para: '/robos', rotulo: 'Robôs', icone: Workflow },
  { para: '/execucoes', rotulo: 'Execuções', icone: History },
  { para: '/agenda', rotulo: 'Agenda e gatilhos', icone: CalendarClock },
  { para: '/arquivos', rotulo: 'Arquivos', icone: FolderOpen },
  { para: '/modelos', rotulo: 'Modelos prontos', icone: LayoutTemplate },
]

export function Logo({ claro = false }: { claro?: boolean }) {
  return (
    <div className="flex items-center gap-2.5">
      <img src="/logo.svg" alt="" className="size-8" />
      <span className={`text-[17px] font-semibold tracking-tight ${claro ? 'text-white' : 'text-slate-900'}`}>Automatizador</span>
    </div>
  )
}

export function Layout() {
  const { data } = useQuery({ queryKey: ['resumo'], queryFn: api.resumo, refetchInterval: 5000 })
  const trabalhando = (data?.rodando ?? 0) + (data?.naFila ?? 0)
  return (
    <div className="flex h-full">
      <aside className="flex w-60 shrink-0 flex-col bg-slate-900 text-slate-300">
        <div className="px-5 pt-5 pb-6"><Logo claro /></div>
        <nav className="flex-1 space-y-0.5 px-3">
          {MENU.map(({ para, rotulo, icone: Ic }) => (
            <NavLink
              key={para}
              to={para}
              end={para === '/'}
              className={({ isActive }) =>
                `flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition ${
                  isActive ? 'bg-white/10 text-white' : 'text-slate-400 hover:bg-white/5 hover:text-slate-200'
                }`}
            >
              <Ic className="size-[18px]" />
              {rotulo}
              {para === '/execucoes' && trabalhando > 0 && (
                <span className="ml-auto flex items-center gap-1.5 rounded-full bg-marca-600 px-2 py-0.5 text-[11px] text-white">
                  <span className="size-1.5 animate-pulse rounded-full bg-white" />{trabalhando}
                </span>
              )}
            </NavLink>
          ))}
        </nav>
        <div className="m-3 rounded-lg bg-white/5 p-3 text-xs text-slate-400">
          <div className="flex items-center gap-2 font-medium text-slate-200">
            <span className="size-2 rounded-full bg-emerald-400" /> Robôs prontos
          </div>
          <p className="mt-1">{data ? `${data.robosAtivos} de ${data.robosTotal} ligados` : '…'}</p>
        </div>
      </aside>
      <main className="min-w-0 flex-1 overflow-auto">
        <Outlet />
      </main>
    </div>
  )
}
