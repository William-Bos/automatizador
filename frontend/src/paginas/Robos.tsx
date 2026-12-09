import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { CalendarClock, Copy, Hand, LayoutTemplate, Pencil, Play, Plus, Trash2, Webhook, Workflow } from 'lucide-react'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api, type Gatilho, type RoboResumo } from '../api'
import { Selo } from '../componentes/Selo'
import { Botao, Cabecalho, Carregando, Cartao, Interruptor, Modal, Vazio } from '../componentes/ui'
import { descreverGatilho, quando, relativo } from '../formato'

export function IconeGatilho({ gatilho, className = 'size-4' }: { gatilho: Gatilho; className?: string }) {
  if (gatilho === 'AGENDADO') return <CalendarClock className={className} />
  if (gatilho === 'WEBHOOK') return <Webhook className={className} />
  return <Hand className={className} />
}

function CartaoRobo({ robo }: { robo: RoboResumo }) {
  const cliente = useQueryClient()
  const navegar = useNavigate()
  const atualizar = () => cliente.invalidateQueries()
  const ativar = useMutation({ mutationFn: (v: boolean) => api.ativar(robo.id, v), onSuccess: atualizar })
  const executar = useMutation({ mutationFn: () => api.executar(robo.id), onSuccess: (r) => navegar(`/execucoes/${r.execucaoId}`) })
  const duplicar = useMutation({ mutationFn: () => api.duplicar(robo.id), onSuccess: atualizar })
  const apagar = useMutation({ mutationFn: () => api.apagarRobo(robo.id), onSuccess: atualizar })
  const u = robo.ultimaExecucao

  return (
    <Cartao className={`flex flex-col p-5 transition hover:shadow-md ${robo.ativo ? '' : 'opacity-70'}`}>
      <div className="flex items-start justify-between gap-3">
        <Link to={`/robos/${robo.id}`} className="min-w-0">
          <h3 className="font-semibold text-slate-900 hover:text-marca-700">{robo.nome}</h3>
        </Link>
        <Interruptor ligado={robo.ativo} aoMudar={(v) => ativar.mutate(v)} titulo={robo.ativo ? 'Ligado: clique para pausar' : 'Pausado: clique para ligar'} />
      </div>
      <p className="mt-1.5 line-clamp-2 text-sm text-slate-500">{robo.descricao}</p>
      <div className="mt-4 flex flex-wrap items-center gap-x-4 gap-y-2 text-xs text-slate-600">
        <span className="flex items-center gap-1.5"><IconeGatilho gatilho={robo.gatilho} className="size-3.5 text-slate-400" />{descreverGatilho(robo.gatilho, robo.agendaCron)}</span>
        <span className="flex items-center gap-1.5"><Workflow className="size-3.5 text-slate-400" />{robo.blocos} blocos</span>
      </div>
      <div className="mt-4 flex min-h-10 items-center justify-between rounded-lg bg-slate-50 px-3 py-2 text-xs">
        {u ? (
          <Link to={`/execucoes/${u.id}`} className="flex items-center gap-2 hover:underline">
            <Selo status={u.status} />
            <span className="text-slate-500">{relativo(u.criadaEm)}</span>
          </Link>
        ) : <span className="text-slate-400">Nunca executado</span>}
        {robo.proximaExecucao && <span className="text-slate-500">Próxima: {quando(robo.proximaExecucao)}</span>}
      </div>
      <div className="mt-4 flex items-center gap-2 border-t border-slate-100 pt-4">
        <Botao variante="primario" onClick={() => executar.mutate()} disabled={executar.isPending}><Play className="size-4" />Executar</Botao>
        <Botao onClick={() => navegar(`/robos/${robo.id}`)}><Pencil className="size-4" />Editar</Botao>
        <div className="ml-auto flex">
          <Botao variante="fantasma" title="Duplicar" onClick={() => duplicar.mutate()}><Copy className="size-4" /></Botao>
          <Botao variante="fantasma" title="Apagar" onClick={() => confirm(`Apagar o robô "${robo.nome}" e o histórico dele?`) && apagar.mutate()}>
            <Trash2 className="size-4" />
          </Botao>
        </div>
      </div>
    </Cartao>
  )
}

export function Robos() {
  const { data } = useQuery({ queryKey: ['robos'], queryFn: api.robos, refetchInterval: 5000 })
  const navegar = useNavigate()
  const [novo, setNovo] = useState(false)
  const [nome, setNome] = useState('')
  const criar = useMutation({
    mutationFn: () => api.criarRobo({ nome }),
    onSuccess: (r) => navegar(`/robos/${r.id}`),
  })

  return (
    <div className="mx-auto max-w-6xl p-8">
      <Cabecalho
        titulo="Robôs"
        subtitulo="Cada robô faz uma tarefa repetitiva do começo ao fim, do jeito que uma pessoa faria no computador."
        acoes={<>
          <Botao onClick={() => navegar('/modelos')}><LayoutTemplate className="size-4" />Usar modelo pronto</Botao>
          <Botao variante="primario" onClick={() => setNovo(true)}><Plus className="size-4" />Novo robô</Botao>
        </>}
      />
      {!data ? <Carregando /> : data.length === 0 ? (
        <Cartao><Vazio icone={<Workflow className="size-6" />} titulo="Nenhum robô ainda" texto="Comece por um modelo pronto ou monte o seu do zero." /></Cartao>
      ) : (
        <div className="grid grid-cols-2 gap-5">
          {data.map((r) => <CartaoRobo key={r.id} robo={r} />)}
        </div>
      )}
      <Modal titulo="Novo robô" aberto={novo} aoFechar={() => setNovo(false)} largura="max-w-md">
        <form className="p-5" onSubmit={(e) => { e.preventDefault(); if (nome.trim()) criar.mutate() }}>
          <label className="mb-1.5 block text-sm font-medium text-slate-700" htmlFor="nome-robo">Nome do robô</label>
          <input
            id="nome-robo"
            autoFocus
            value={nome}
            onChange={(e) => setNome(e.target.value)}
            placeholder="Ex.: Lançar notas no sistema da contabilidade"
            className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-marca-500 focus:ring-2 focus:ring-marca-100"
          />
          <p className="mt-2 text-xs text-slate-500">Depois você monta o passo a passo arrastando os blocos.</p>
          <div className="mt-5 flex justify-end gap-2">
            <Botao type="button" onClick={() => setNovo(false)}>Cancelar</Botao>
            <Botao type="submit" variante="primario" disabled={!nome.trim() || criar.isPending}>Criar e montar</Botao>
          </div>
        </form>
      </Modal>
    </div>
  )
}
