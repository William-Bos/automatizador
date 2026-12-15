import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  ArrowLeft, Camera, ChevronDown, ChevronRight, CircleCheck, CircleX, Download, FileSpreadsheet, Loader, Pencil,
  RotateCcw, Square, Workflow,
} from 'lucide-react'
import { useMemo, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { api, ErroApi, urlArquivo, urlPrint, type ExecucaoDetalhe, type Item, type Passo } from '../api'
import { Icone } from '../componentes/Icone'
import { Selo } from '../componentes/Selo'
import { Botao, Carregando, Cartao, Modal } from '../componentes/ui'
import { dataHora, duracao, duracaoEntre, ROTULO_ORIGEM, tamanho } from '../formato'

const ICONE_TIPO: Record<string, string> = {
  gatilho: 'play', abrir_pagina: 'globe', clicar: 'mouse-pointer-click', digitar: 'keyboard', selecionar: 'list',
  esperar: 'hourglass', conferir: 'badge-check', ler_texto: 'scan-text', extrair_tabela: 'table', baixar_arquivo: 'download',
  tirar_print: 'camera', ler_planilha: 'file-spreadsheet', gravar_planilha: 'file-output', guardar_linha: 'notebook-pen',
  definir: 'variable', http: 'webhook', se: 'split', para_cada: 'repeat',
}

function nomeItem(item?: Item) {
  if (!item) return ''
  const d = item.dados
  if (d && typeof d === 'object') {
    const valores = Object.values(d as Record<string, unknown>).filter((v) => typeof v === 'string' && v.trim())
    return String(valores[0] ?? '')
  }
  return String(d ?? '')
}

function LinhaPasso({ passo, ativo, aoClicar }: { passo: Passo; ativo: boolean; aoClicar: () => void }) {
  return (
    <button onClick={aoClicar} className={`flex w-full items-start gap-3 rounded-lg px-3 py-2 text-left transition ${ativo ? 'bg-marca-50 ring-1 ring-marca-200' : 'hover:bg-slate-50'}`}>
      <span className="mt-0.5">
        {passo.status === 'OK' && <CircleCheck className="size-4 text-emerald-600" />}
        {passo.status === 'FALHA' && <CircleX className="size-4 text-rose-600" />}
        {passo.status === 'RODANDO' && <Loader className="size-4 animate-spin text-marca-600" />}
      </span>
      <span className="min-w-0 flex-1">
        <span className="flex items-center gap-1.5 text-sm font-medium text-slate-800">
          <Icone nome={ICONE_TIPO[passo.tipo] ?? ''} className="size-3.5 text-slate-400" />{passo.rotulo}
          {passo.temPrint && <Camera className="size-3 text-slate-300" />}
        </span>
        <span className={`block truncate text-xs ${passo.status === 'FALHA' ? 'text-rose-600' : 'text-slate-500'}`}>{passo.detalhe ?? '…'}</span>
      </span>
      <span className="shrink-0 text-[11px] text-slate-400">{passo.tentativas > 1 && <span className="mr-1.5 rounded bg-amber-50 px-1 text-amber-700">{passo.tentativas}ª tentativa</span>}{duracao(passo.duracaoMs)}</span>
    </button>
  )
}

type Grupo = { tipo: 'passo'; passo: Passo } | { tipo: 'item'; indice: number; passos: Passo[] }

function agrupar(passos: Passo[]): Grupo[] {
  const grupos: Grupo[] = []
  for (const p of passos) {
    if (p.itemIndice === undefined || p.itemIndice === null) { grupos.push({ tipo: 'passo', passo: p }); continue }
    const ultimo = grupos.at(-1)
    if (ultimo?.tipo === 'item' && ultimo.indice === p.itemIndice) ultimo.passos.push(p)
    else grupos.push({ tipo: 'item', indice: p.itemIndice, passos: [p] })
  }
  return grupos
}

function PassoAPasso({ detalhe }: { detalhe: ExecucaoDetalhe }) {
  const grupos = useMemo(() => agrupar(detalhe.passos), [detalhe.passos])
  const itens = useMemo(() => Object.fromEntries(detalhe.itens.map((i) => [i.indice, i])), [detalhe.itens])
  const [abertos, setAbertos] = useState<Record<number, boolean>>({})
  const [escolhido, setEscolhido] = useState<number | null>(null)
  const rodando = detalhe.execucao.status === 'RODANDO'
  const comPrint = detalhe.passos.filter((p) => p.temPrint)
  const passo = detalhe.passos.find((p) => p.id === escolhido)
    ?? (rodando ? [...comPrint].reverse()[0] : detalhe.passos.find((p) => p.status === 'FALHA' && p.temPrint) ?? comPrint.at(-1))

  return (
    <div className="grid grid-cols-5 gap-5">
      <Cartao className="col-span-2 max-h-[70vh] overflow-y-auto p-2">
        {grupos.map((g) => g.tipo === 'passo' ? (
          <LinhaPasso key={g.passo.id} passo={g.passo} ativo={passo?.id === g.passo.id} aoClicar={() => setEscolhido(g.passo.id)} />
        ) : (
          <div key={`i${g.indice}-${g.passos[0].id}`} className="my-1 rounded-lg border border-slate-100">
            <button className="flex w-full items-center gap-2 px-3 py-2 text-left text-sm" onClick={() => setAbertos((a) => ({ ...a, [g.indice]: !a[g.indice] }))}>
              {abertos[g.indice] ? <ChevronDown className="size-4 text-slate-400" /> : <ChevronRight className="size-4 text-slate-400" />}
              {g.passos.some((p) => p.status === 'FALHA') ? <CircleX className="size-4 text-rose-600" />
                : g.passos.some((p) => p.status === 'RODANDO') ? <Loader className="size-4 animate-spin text-marca-600" />
                : <CircleCheck className="size-4 text-emerald-600" />}
              <span className="font-medium text-slate-700">Item {g.indice + 1}</span>
              <span className="truncate text-slate-500">{nomeItem(itens[g.indice])}</span>
              <span className="ml-auto shrink-0 text-[11px] text-slate-400">{g.passos.length} passos</span>
            </button>
            {abertos[g.indice] && (
              <div className="border-t border-slate-100 p-1 pl-5">
                {g.passos.map((p) => <LinhaPasso key={p.id} passo={p} ativo={passo?.id === p.id} aoClicar={() => setEscolhido(p.id)} />)}
              </div>
            )}
          </div>
        ))}
      </Cartao>
      <div className="col-span-3">
        {passo ? (
          <Cartao className="overflow-hidden">
            <div className="border-b border-slate-100 px-4 py-3">
              <div className="flex items-center gap-2 font-medium text-slate-800">
                {passo.status === 'FALHA' ? <CircleX className="size-4 text-rose-600" /> : <CircleCheck className="size-4 text-emerald-600" />}
                {passo.rotulo}
                {passo.itemIndice !== undefined && passo.itemIndice !== null && <span className="text-sm font-normal text-slate-500">· item {passo.itemIndice + 1}</span>}
              </div>
              <p className={`mt-0.5 text-sm ${passo.status === 'FALHA' ? 'text-rose-600' : 'text-slate-500'}`}>{passo.detalhe}</p>
            </div>
            {passo.temPrint ? (
              <a href={urlPrint(passo.id)} target="_blank" rel="noreferrer" title="Abrir em tamanho real">
                <img src={urlPrint(passo.id)} alt={`Tela no passo ${passo.rotulo}`} className="w-full bg-slate-100" />
              </a>
            ) : (
              <div className="flex flex-col items-center justify-center gap-2 bg-slate-50 py-16 text-sm text-slate-400">
                <Camera className="size-6" />Esse passo não guardou print
              </div>
            )}
            {passo.saida !== undefined && passo.saida !== null && typeof passo.saida === 'object' && (
              <details className="border-t border-slate-100 px-4 py-3 text-sm">
                <summary className="cursor-pointer text-slate-600">Dados que o passo produziu</summary>
                <pre className="mt-2 max-h-56 overflow-auto rounded-lg bg-slate-900 p-3 text-xs text-slate-100">{JSON.stringify(passo.saida, null, 2)}</pre>
              </details>
            )}
          </Cartao>
        ) : (
          <Cartao className="flex items-center justify-center py-24 text-sm text-slate-400">Clique num passo para ver a tela</Cartao>
        )}
      </div>
    </div>
  )
}

function TabelaItens({ detalhe, aoReprocessar }: { detalhe: ExecucaoDetalhe; aoReprocessar: (c: Record<number, unknown>) => void }) {
  const [edicoes, setEdicoes] = useState<Record<number, Record<string, string>>>({})
  const colunas = useMemo(() => {
    const c = new Set<string>()
    detalhe.itens.forEach((i) => { if (i.dados && typeof i.dados === 'object') Object.keys(i.dados as object).forEach((k) => c.add(k)) })
    return [...c].slice(0, 6)
  }, [detalhe.itens])
  const terminou = !['NA_FILA', 'RODANDO'].includes(detalhe.execucao.status)

  return (
    <Cartao className="overflow-hidden">
      {Object.keys(edicoes).length > 0 && (
        <div className="flex items-center gap-3 border-b border-amber-200 bg-amber-50 px-4 py-2.5 text-sm text-amber-800">
          <Pencil className="size-4" />{Object.keys(edicoes).length} item(ns) corrigido(s).
          <Botao variante="primario" className="ml-auto" onClick={() => aoReprocessar(edicoes)}><RotateCcw className="size-4" />Reprocessar com as correções</Botao>
        </div>
      )}
      <div className="overflow-x-auto">
        <table className="w-full text-sm">
          <thead className="bg-slate-50 text-left text-xs font-medium tracking-wide text-slate-500 uppercase">
            <tr>
              <th className="px-4 py-2.5">#</th>
              {colunas.map((c) => <th key={c} className="px-3 py-2.5 whitespace-nowrap">{c}</th>)}
              <th className="px-3 py-2.5">Situação</th>
              <th />
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {detalhe.itens.map((item) => {
              const dados = (item.dados && typeof item.dados === 'object' ? item.dados : { valor: item.dados }) as Record<string, unknown>
              const editando = edicoes[item.id]
              return (
                <tr key={item.id} className={item.status === 'FALHA' ? 'bg-rose-50/40' : ''}>
                  <td className="px-4 py-2 text-slate-400">{item.indice + 1}</td>
                  {colunas.map((c) => (
                    <td key={c} className="px-3 py-2 whitespace-nowrap text-slate-700">
                      {editando ? (
                        <input aria-label={c} className="w-full min-w-28 rounded border border-amber-300 bg-white px-1.5 py-0.5 text-sm" value={editando[c] ?? ''}
                          onChange={(e) => setEdicoes((ed) => ({ ...ed, [item.id]: { ...ed[item.id], [c]: e.target.value } }))} />
                      ) : String(dados[c] ?? '')}
                    </td>
                  ))}
                  <td className="px-3 py-2">
                    {item.status === 'OK' && <span className="inline-flex items-center gap-1 text-emerald-700"><CircleCheck className="size-4" />Feito</span>}
                    {item.status === 'PENDENTE' && <span className="text-slate-400">Aguardando</span>}
                    {item.status === 'FALHA' && <span className="inline-flex items-start gap-1 text-rose-700"><CircleX className="mt-0.5 size-4 shrink-0" />{item.erro}</span>}
                  </td>
                  <td className="px-3 py-2 text-right">
                    {item.status === 'FALHA' && terminou && !editando && (
                      <Botao variante="fantasma" className="!px-2 !py-1 text-xs" onClick={() => setEdicoes((ed) => ({ ...ed, [item.id]: Object.fromEntries(Object.entries(dados).map(([k, v]) => [k, String(v ?? '')])) }))}>
                        <Pencil className="size-3.5" />Corrigir
                      </Botao>
                    )}
                  </td>
                </tr>
              )
            })}
          </tbody>
        </table>
      </div>
    </Cartao>
  )
}

export function Execucao() {
  const { id } = useParams()
  const navegar = useNavigate()
  const cliente = useQueryClient()
  const [aba, setAba] = useState<'passos' | 'itens' | 'arquivos' | 'entrada'>('passos')
  const [previa, setPrevia] = useState<{ id: number; nome: string } | null>(null)
  const { data } = useQuery({
    queryKey: ['execucao', Number(id)],
    queryFn: () => api.execucao(Number(id)),
    refetchInterval: (q) => {
      const s = q.state.data?.execucao.status
      return s && s !== 'NA_FILA' && s !== 'RODANDO' ? false : 1000
    },
  })
  const { data: linhasPrevia } = useQuery({ queryKey: ['previa', previa?.id], queryFn: () => api.previa(previa!.id), enabled: !!previa })
  const reprocessar = useMutation({
    mutationFn: (correcoes?: Record<number, unknown>) => api.reprocessar(Number(id), correcoes),
    onSuccess: (e) => { cliente.invalidateQueries(); navegar(`/execucoes/${e.id}`) },
    onError: (e) => alert(e instanceof ErroApi ? e.message : 'Não consegui reprocessar'),
  })
  const cancelar = useMutation({ mutationFn: () => api.cancelar(Number(id)), onSuccess: () => cliente.invalidateQueries() })

  if (!data) return <div className="p-8"><Carregando /></div>
  const e = data.execucao
  const terminou = !['NA_FILA', 'RODANDO'].includes(e.status)
  const temEntrada = Object.keys(data.entrada ?? {}).length > 0
  const abas = [
    { id: 'passos', rotulo: `Passo a passo (${data.passos.length})` },
    ...(data.itens.length ? [{ id: 'itens', rotulo: `Itens (${data.itens.length})` }] : []),
    { id: 'arquivos', rotulo: `Arquivos (${data.arquivos.length})` },
    ...(temEntrada ? [{ id: 'entrada', rotulo: 'Dados recebidos' }] : []),
  ] as const

  return (
    <div className="mx-auto max-w-7xl p-8">
      <Link to="/execucoes" className="mb-4 inline-flex items-center gap-1.5 text-sm text-slate-500 hover:text-slate-700"><ArrowLeft className="size-4" />Execuções</Link>
      <Cartao className="mb-5 p-5">
        <div className="flex flex-wrap items-start gap-4">
          <div className="min-w-0 flex-1">
            <div className="flex items-center gap-3">
              <h1 className="text-xl font-semibold text-slate-900">{e.robo}</h1>
              <Selo status={e.status} />
            </div>
            <p className="mt-1 text-sm text-slate-500">
              Execução #{e.id} · {ROTULO_ORIGEM[e.origem]} · {dataHora(e.iniciadaEm ?? e.criadaEm)} · {duracaoEntre(e.iniciadaEm, e.finalizadaEm)}
              {e.execucaoOrigemId && <> · reprocesso da <Link className="text-marca-600 hover:underline" to={`/execucoes/${e.execucaoOrigemId}`}>#{e.execucaoOrigemId}</Link></>}
            </p>
            {e.erro && <p className={`mt-2 text-sm ${e.status === 'FALHA' ? 'text-rose-600' : 'text-amber-700'}`}>{e.erro}</p>}
          </div>
          <div className="flex gap-2">
            <Botao onClick={() => navegar(`/robos/${e.roboId}`)}><Workflow className="size-4" />Abrir robô</Botao>
            {!terminou && <Botao variante="perigo" onClick={() => cancelar.mutate()}><Square className="size-4" />Parar</Botao>}
            {terminou && (e.itensFalha > 0 || e.status === 'FALHA') && (
              <Botao variante="primario" onClick={() => reprocessar.mutate(undefined)} disabled={reprocessar.isPending}>
                <RotateCcw className="size-4" />{e.itensFalha > 0 ? `Reprocessar ${e.itensFalha} ${e.itensFalha > 1 ? 'falhas' : 'falha'}` : 'Tentar de novo'}
              </Botao>
            )}
          </div>
        </div>
        {e.itensTotal > 0 && (
          <div className="mt-4">
            <div className="flex h-2 overflow-hidden rounded-full bg-slate-100">
              <div className="bg-emerald-500 transition-all" style={{ width: `${(e.itensOk / e.itensTotal) * 100}%` }} />
              <div className="bg-rose-500 transition-all" style={{ width: `${(e.itensFalha / e.itensTotal) * 100}%` }} />
            </div>
            <div className="mt-1.5 flex gap-4 text-xs text-slate-500">
              <span><b className="text-emerald-700">{e.itensOk}</b> feitos</span>
              {e.itensFalha > 0 && <span><b className="text-rose-600">{e.itensFalha}</b> com falha</span>}
              <span>{e.itensTotal - e.itensOk - e.itensFalha > 0 && `${e.itensTotal - e.itensOk - e.itensFalha} na fila · `}{e.itensTotal} no total</span>
            </div>
          </div>
        )}
      </Cartao>

      <div className="mb-4 flex gap-1 border-b border-slate-200">
        {abas.map((a) => (
          <button key={a.id} onClick={() => setAba(a.id as typeof aba)}
            className={`-mb-px border-b-2 px-4 py-2 text-sm font-medium ${aba === a.id ? 'border-marca-600 text-marca-700' : 'border-transparent text-slate-500 hover:text-slate-700'}`}>
            {a.rotulo}
          </button>
        ))}
      </div>

      {aba === 'passos' && <PassoAPasso detalhe={data} />}
      {aba === 'itens' && <TabelaItens detalhe={data} aoReprocessar={(c) => reprocessar.mutate(c)} />}
      {aba === 'arquivos' && (
        <Cartao>
          {data.arquivos.length === 0 && <p className="p-6 text-sm text-slate-500">Essa execução não gerou nem baixou arquivos.</p>}
          <ul className="divide-y divide-slate-100">
            {data.arquivos.map((a) => (
              <li key={a.id} className="flex items-center gap-3 px-5 py-3">
                <FileSpreadsheet className="size-5 text-emerald-600" />
                <div className="flex-1">
                  <div className="text-sm font-medium text-slate-800">{a.nome}</div>
                  <div className="text-xs text-slate-500">{a.origem === 'BAIXADO' ? 'Baixado do site' : 'Gerado pelo robô'} · {tamanho(a.tamanho)}</div>
                </div>
                <Botao variante="fantasma" onClick={() => setPrevia({ id: a.id, nome: a.nome })}>Ver</Botao>
                <a href={urlArquivo(a.id)}><Botao><Download className="size-4" />Baixar</Botao></a>
              </li>
            ))}
          </ul>
        </Cartao>
      )}
      {aba === 'entrada' && (
        <Cartao className="p-5">
          <p className="mb-2 text-sm text-slate-500">Dados que o outro sistema enviou para o robô (use como {'{{entrada.campo}}'}):</p>
          <pre className="overflow-auto rounded-lg bg-slate-900 p-4 text-xs text-slate-100">{JSON.stringify(data.entrada, null, 2)}</pre>
        </Cartao>
      )}

      <Modal titulo={previa?.nome ?? ''} aberto={!!previa} aoFechar={() => setPrevia(null)} largura="max-w-5xl">
        {!linhasPrevia ? <Carregando /> : <TabelaPrevia linhas={linhasPrevia} />}
      </Modal>
    </div>
  )
}

export function TabelaPrevia({ linhas }: { linhas: Record<string, string>[] }) {
  if (linhas.length === 0) return <p className="p-6 text-sm text-slate-500">Planilha vazia.</p>
  const colunas = Object.keys(linhas[0])
  return (
    <table className="w-full text-sm">
      <thead className="sticky top-0 bg-slate-50 text-left text-xs text-slate-500">
        <tr>{colunas.map((c) => <th key={c} className="border-b border-slate-200 px-3 py-2 whitespace-nowrap">{c}</th>)}</tr>
      </thead>
      <tbody>
        {linhas.map((l, i) => (
          <tr key={i} className="border-b border-slate-100">{colunas.map((c) => <td key={c} className="px-3 py-1.5 whitespace-nowrap text-slate-700">{l[c]}</td>)}</tr>
        ))}
      </tbody>
    </table>
  )
}
