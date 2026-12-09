import { useMutation, useQuery } from '@tanstack/react-query'
import { ArrowRight } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import { api } from '../api'
import { Icone } from '../componentes/Icone'
import { Botao, Cabecalho, Carregando, Cartao } from '../componentes/ui'

const ICONE_TIPO: Record<string, string> = {
  abrir_pagina: 'globe', digitar: 'keyboard', clicar: 'mouse-pointer-click', selecionar: 'list', conferir: 'badge-check',
  ler_texto: 'scan-text', extrair_tabela: 'table', ler_planilha: 'file-spreadsheet', gravar_planilha: 'file-output',
  guardar_linha: 'notebook-pen', se: 'split', para_cada: 'repeat', tirar_print: 'camera', definir: 'variable', http: 'webhook',
}

export function Modelos() {
  const navegar = useNavigate()
  const { data } = useQuery({ queryKey: ['modelos'], queryFn: api.modelos })
  const usar = useMutation({ mutationFn: (id: string) => api.usarModelo(id), onSuccess: (r) => navegar(`/robos/${r.id}`) })
  return (
    <div className="mx-auto max-w-5xl p-8">
      <Cabecalho titulo="Modelos prontos" subtitulo="Robôs para tarefas comuns de escritório. Use um modelo e ajuste para o seu sistema." />
      {!data ? <Carregando /> : (
        <div className="grid grid-cols-2 gap-5">
          {data.map((m) => (
            <Cartao key={m.id} className="flex flex-col p-5">
              <span className="w-fit rounded-full bg-slate-100 px-2 py-0.5 text-xs font-medium text-slate-600">{m.categoria}</span>
              <h3 className="mt-3 font-semibold text-slate-900">{m.nome}</h3>
              <p className="mt-1.5 flex-1 text-sm text-slate-500">{m.descricao}</p>
              <div className="mt-4 flex flex-wrap gap-1.5">
                {m.tipos.filter((t) => ICONE_TIPO[t]).map((t) => (
                  <span key={t} className="rounded-md bg-slate-50 p-1.5 text-slate-500 ring-1 ring-slate-100"><Icone nome={ICONE_TIPO[t]} className="size-3.5" /></span>
                ))}
              </div>
              <div className="mt-4 flex items-center justify-between border-t border-slate-100 pt-4">
                <span className="text-xs text-slate-500">{m.blocos} blocos</span>
                <Botao variante="primario" onClick={() => usar.mutate(m.id)} disabled={usar.isPending}>Usar este modelo<ArrowRight className="size-4" /></Botao>
              </div>
            </Cartao>
          ))}
        </div>
      )}
    </div>
  )
}
