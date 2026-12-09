import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Download, Eye, FileSpreadsheet, FolderOpen, Trash2, Upload } from 'lucide-react'
import { useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { api, ErroApi, urlArquivo, type ArquivoResumo } from '../api'
import { Botao, Cabecalho, Carregando, Cartao, Modal, Vazio } from '../componentes/ui'
import { dataHora, tamanho } from '../formato'
import { TabelaPrevia } from './Execucao'

const ORIGEM: Record<ArquivoResumo['origem'], { texto: string; estilo: string }> = {
  ENTRADA: { texto: 'Enviado por você', estilo: 'bg-slate-100 text-slate-600' },
  GERADO: { texto: 'Gerado pelo robô', estilo: 'bg-emerald-50 text-emerald-700' },
  BAIXADO: { texto: 'Baixado de um site', estilo: 'bg-marca-50 text-marca-700' },
}

export function Arquivos() {
  const cliente = useQueryClient()
  const entrada = useRef<HTMLInputElement>(null)
  const [previa, setPrevia] = useState<ArquivoResumo | null>(null)
  const [erro, setErro] = useState<string | null>(null)
  const { data } = useQuery({ queryKey: ['arquivos'], queryFn: api.arquivos, refetchInterval: 5000 })
  const { data: linhas } = useQuery({ queryKey: ['previa', previa?.id], queryFn: () => api.previa(previa!.id), enabled: !!previa })
  const enviar = useMutation({
    mutationFn: (f: File) => api.enviarArquivo(f),
    onSuccess: () => { setErro(null); cliente.invalidateQueries({ queryKey: ['arquivos'] }) },
    onError: (e) => setErro(e instanceof ErroApi ? e.message : 'Não consegui enviar'),
  })
  const apagar = useMutation({ mutationFn: (id: number) => api.apagarArquivo(id), onSuccess: () => cliente.invalidateQueries({ queryKey: ['arquivos'] }) })

  return (
    <div className="mx-auto max-w-6xl p-8">
      <Cabecalho
        titulo="Arquivos"
        subtitulo="Planilhas que os robôs leem e as que eles geram ou baixam. Ao enviar com o mesmo nome, o robô passa a usar a versão nova."
        acoes={<>
          <input ref={entrada} type="file" accept=".xlsx,.csv" className="hidden" onChange={(e) => { const f = e.target.files?.[0]; if (f) enviar.mutate(f); e.target.value = '' }} />
          <Botao variante="primario" onClick={() => entrada.current?.click()} disabled={enviar.isPending}><Upload className="size-4" />Enviar planilha</Botao>
        </>}
      />
      {erro && <div className="mb-4 rounded-lg bg-rose-50 px-4 py-2 text-sm text-rose-700">{erro}</div>}
      <Cartao className="overflow-hidden">
        {!data ? <Carregando /> : data.length === 0 ? (
          <Vazio icone={<FolderOpen className="size-6" />} titulo="Nenhum arquivo" texto="Envie uma planilha Excel (.xlsx) ou CSV para um robô ler." />
        ) : (
          <table className="w-full text-sm">
            <thead className="bg-slate-50 text-left text-xs font-medium tracking-wide text-slate-500 uppercase">
              <tr><th className="px-5 py-3">Arquivo</th><th className="px-3 py-3">Origem</th><th className="px-3 py-3">Tamanho</th><th className="px-3 py-3">Data</th><th /></tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {data.map((a) => (
                <tr key={a.id} className="hover:bg-slate-50">
                  <td className="px-5 py-3">
                    <div className="flex items-center gap-2.5 font-medium text-slate-800"><FileSpreadsheet className="size-5 text-emerald-600" />{a.nome}</div>
                  </td>
                  <td className="px-3 py-3">
                    <span className={`rounded-full px-2 py-0.5 text-xs font-medium ${ORIGEM[a.origem].estilo}`}>{ORIGEM[a.origem].texto}</span>
                    {a.execucaoId && <Link to={`/execucoes/${a.execucaoId}`} className="ml-2 text-xs text-marca-600 hover:underline">execução #{a.execucaoId}</Link>}
                  </td>
                  <td className="px-3 py-3 text-slate-500">{tamanho(a.tamanho)}</td>
                  <td className="px-3 py-3 text-slate-500">{dataHora(a.criadoEm)}</td>
                  <td className="px-3 py-3">
                    <div className="flex justify-end gap-1">
                      {(a.nome.endsWith('.xlsx') || a.nome.endsWith('.csv')) && <Botao variante="fantasma" title="Ver" onClick={() => setPrevia(a)}><Eye className="size-4" /></Botao>}
                      <a href={urlArquivo(a.id)}><Botao variante="fantasma" title="Baixar"><Download className="size-4" /></Botao></a>
                      <Botao variante="fantasma" title="Apagar" onClick={() => confirm(`Apagar ${a.nome}?`) && apagar.mutate(a.id)}><Trash2 className="size-4" /></Botao>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </Cartao>
      <Modal titulo={previa?.nome ?? ''} aberto={!!previa} aoFechar={() => setPrevia(null)} largura="max-w-5xl">
        {!linhas ? <Carregando /> : <TabelaPrevia linhas={linhas} />}
      </Modal>
    </div>
  )
}
