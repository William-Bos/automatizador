import { useQuery } from '@tanstack/react-query'
import { Braces, Info, RotateCcw, Trash2 } from 'lucide-react'
import { api, type Campo, type DefinicaoBloco } from '../api'
import { COR_CATEGORIA, Icone } from '../componentes/Icone'
import { Botao } from '../componentes/ui'
import type { DadosBloco } from './NoBloco'

const ENTRADA = 'w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm outline-none focus:border-marca-500 focus:ring-2 focus:ring-marca-100'

function CampoConfig({ campo, valor, aoMudar }: { campo: Campo; valor: unknown; aoMudar: (v: unknown) => void }) {
  const { data: arquivos } = useQuery({ queryKey: ['arquivos'], queryFn: api.arquivos, enabled: campo.tipo === 'arquivo' })
  const texto = valor === undefined || valor === null ? '' : String(valor)
  const id = `campo-${campo.nome}`
  let entrada: React.ReactNode
  switch (campo.tipo) {
    case 'selecao':
      entrada = (
        <select id={id} className={ENTRADA} value={texto || String(campo.padrao ?? '')} onChange={(e) => aoMudar(e.target.value)}>
          {campo.opcoes.map((o) => <option key={o.valor} value={o.valor}>{o.rotulo}</option>)}
        </select>
      )
      break
    case 'multilinha':
      entrada = <textarea id={id} rows={5} className={`${ENTRADA} font-mono text-xs`} value={texto} onChange={(e) => aoMudar(e.target.value)} />
      break
    case 'numero':
      entrada = <input id={id} type="number" min={0} className={ENTRADA} value={texto} placeholder={String(campo.padrao ?? '')} onChange={(e) => aoMudar(e.target.value === '' ? undefined : Number(e.target.value))} />
      break
    case 'hora':
      entrada = <input id={id} type="time" className={ENTRADA} value={texto || String(campo.padrao ?? '')} onChange={(e) => aoMudar(e.target.value)} />
      break
    case 'booleano':
      entrada = (
        <label className="flex items-center gap-2 text-sm text-slate-700">
          <input id={id} type="checkbox" checked={valor === true || texto === 'true'} onChange={(e) => aoMudar(e.target.checked)} className="size-4 rounded" />
          Sim
        </label>
      )
      break
    case 'arquivo': {
      const nomes = [...new Set((arquivos ?? []).filter((a) => a.origem === 'ENTRADA').map((a) => a.nome))]
      entrada = (
        <>
          <input id={id} list={`${id}-lista`} className={ENTRADA} value={texto} onChange={(e) => aoMudar(e.target.value)} placeholder="clientes.xlsx" />
          <datalist id={`${id}-lista`}>{nomes.map((n) => <option key={n} value={n} />)}</datalist>
        </>
      )
      break
    }
    default:
      entrada = (
        <input
          id={id}
          type="text"
          className={`${ENTRADA} ${campo.tipo === 'variavel' ? 'font-mono' : ''}`}
          value={texto}
          onChange={(e) => aoMudar(e.target.value)}
          placeholder={campo.tipo === 'alvo' ? 'Como aparece na tela' : ''}
        />
      )
  }
  return (
    <div>
      <label htmlFor={id} className="mb-1 block text-xs font-semibold text-slate-600">{campo.rotulo}{campo.obrigatorio && <span className="text-rose-500"> *</span>}</label>
      {entrada}
      {campo.ajuda && <p className="mt-1 text-[11px] leading-snug text-slate-400">{campo.ajuda}</p>}
    </div>
  )
}

export function PainelConfig({ no, def, variaveis, aoMudar, aoApagar }: {
  no: { id: string; data: DadosBloco }
  def: DefinicaoBloco
  variaveis: string[]
  aoMudar: (dados: Partial<DadosBloco>) => void
  aoApagar: () => void
}) {
  const cor = COR_CATEGORIA[def.categoria] ?? COR_CATEGORIA.Navegador
  const mudarConfig = (campo: string, valor: unknown) => aoMudar({ config: { ...no.data.config, [campo]: valor } })
  const tipoGatilho = String(no.data.config.tipo ?? 'MANUAL')
  const campos = def.campos.filter((c) => def.tipo !== 'gatilho' || c.nome === 'tipo' || (tipoGatilho === 'AGENDADO' &&
    (c.nome !== 'intervaloHoras' || no.data.config.frequencia === 'a_cada_horas')))

  return (
    <aside className="flex w-80 shrink-0 flex-col border-l border-slate-200 bg-white">
      <div className="flex items-start gap-3 border-b border-slate-100 p-4">
        <div className={`rounded-lg p-2 ${cor.fundo} ${cor.texto}`}><Icone nome={def.icone} className="size-5" /></div>
        <div className="min-w-0">
          <div className="text-[11px] font-semibold tracking-wide text-slate-400 uppercase">{def.nome}</div>
          <p className="text-xs leading-snug text-slate-500">{def.descricao}</p>
        </div>
      </div>
      <div className="flex-1 space-y-4 overflow-y-auto p-4">
        <div>
          <label htmlFor="rotulo" className="mb-1 block text-xs font-semibold text-slate-600">Nome do passo</label>
          <input id="rotulo" className={ENTRADA} value={no.data.rotulo} onChange={(e) => aoMudar({ rotulo: e.target.value })} />
        </div>
        {campos.map((c) => (
          <CampoConfig key={c.nome} campo={c} valor={no.data.config[c.nome]} aoMudar={(v) => mudarConfig(c.nome, v)} />
        ))}
        {def.tipo !== 'gatilho' && def.tipo !== 'para_cada' && def.tipo !== 'se' && (
          <div className="rounded-lg bg-slate-50 p-3">
            <label htmlFor="tentativas" className="mb-1 flex items-center gap-1.5 text-xs font-semibold text-slate-600"><RotateCcw className="size-3.5" />Tentativas se der erro</label>
            <input id="tentativas" type="number" min={1} max={5} className={ENTRADA} placeholder={String(def.tentativasPadrao)}
              value={no.data.config.tentativas === undefined ? '' : String(no.data.config.tentativas)}
              onChange={(e) => mudarConfig('tentativas', e.target.value === '' ? undefined : Number(e.target.value))} />
            <p className="mt-1 text-[11px] text-slate-400">Se o site estiver lento ou fora do ar, o robô espera um pouco e tenta de novo.</p>
          </div>
        )}
        {variaveis.length > 0 && def.tipo !== 'gatilho' && (
          <div>
            <div className="mb-1.5 flex items-center gap-1.5 text-xs font-semibold text-slate-600"><Braces className="size-3.5" />Dados que você pode usar</div>
            <div className="flex flex-wrap gap-1.5">
              {variaveis.map((v) => (
                <button key={v} type="button" title="Copiar" onClick={() => navigator.clipboard?.writeText(`{{${v}}}`)}
                  className="rounded-md bg-marca-50 px-1.5 py-0.5 font-mono text-[11px] text-marca-700 hover:bg-marca-100">{`{{${v}}}`}</button>
              ))}
            </div>
            <p className="mt-1.5 flex gap-1 text-[11px] text-slate-400"><Info className="mt-px size-3 shrink-0" />Clique para copiar. Para uma coluna da planilha use o nome dela, ex.: {'{{cliente.Nome}}'}.</p>
          </div>
        )}
      </div>
      {def.tipo !== 'gatilho' && (
        <div className="border-t border-slate-100 p-4">
          <Botao variante="perigo" className="w-full" onClick={aoApagar}><Trash2 className="size-4" />Remover bloco</Botao>
        </div>
      )}
    </aside>
  )
}
