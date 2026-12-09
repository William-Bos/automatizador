import type { DefinicaoBloco } from '../api'
import { COR_CATEGORIA, Icone } from '../componentes/Icone'

export function Paleta({ blocos, aoAdicionar }: { blocos: DefinicaoBloco[]; aoAdicionar: (tipo: string) => void }) {
  const categorias = [...new Set(blocos.filter((b) => b.tipo !== 'gatilho').map((b) => b.categoria))]
  return (
    <aside className="w-64 shrink-0 overflow-y-auto border-r border-slate-200 bg-white">
      <div className="border-b border-slate-100 px-4 py-3">
        <h2 className="text-sm font-semibold text-slate-900">Blocos</h2>
        <p className="text-xs text-slate-500">Arraste para o desenho ou clique para pôr depois do bloco selecionado.</p>
      </div>
      {categorias.map((cat) => {
        const cor = COR_CATEGORIA[cat] ?? COR_CATEGORIA.Navegador
        return (
          <div key={cat} className="px-3 py-3">
            <div className="mb-1.5 flex items-center gap-2 px-1 text-[11px] font-semibold tracking-wide text-slate-400 uppercase">
              <span className="size-2 rounded-full" style={{ background: cor.ponto }} />{cat}
            </div>
            {blocos.filter((b) => b.categoria === cat).map((b) => (
              <button
                key={b.tipo}
                draggable
                onDragStart={(e) => { e.dataTransfer.setData('application/bloco', b.tipo); e.dataTransfer.effectAllowed = 'move' }}
                onClick={() => aoAdicionar(b.tipo)}
                title={b.descricao}
                className="flex w-full cursor-grab items-center gap-2.5 rounded-lg px-2 py-1.5 text-left text-sm text-slate-700 hover:bg-slate-50 active:cursor-grabbing"
              >
                <span className={`rounded-md p-1.5 ${cor.fundo} ${cor.texto}`}><Icone nome={b.icone} className="size-3.5" /></span>
                {b.nome}
              </button>
            ))}
          </div>
        )
      })}
    </aside>
  )
}
