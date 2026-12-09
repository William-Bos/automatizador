import { Route, Routes } from 'react-router-dom'
import { Layout } from './componentes/Layout'
import { Editor } from './editor/Editor'
import { Agenda } from './paginas/Agenda'
import { Arquivos } from './paginas/Arquivos'
import { Execucao } from './paginas/Execucao'
import { Execucoes } from './paginas/Execucoes'
import { Inicio } from './paginas/Inicio'
import { Modelos } from './paginas/Modelos'
import { Robos } from './paginas/Robos'

export default function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={<Inicio />} />
        <Route path="robos" element={<Robos />} />
        <Route path="robos/:id" element={<Editor />} />
        <Route path="execucoes" element={<Execucoes />} />
        <Route path="execucoes/:id" element={<Execucao />} />
        <Route path="agenda" element={<Agenda />} />
        <Route path="arquivos" element={<Arquivos />} />
        <Route path="modelos" element={<Modelos />} />
      </Route>
    </Routes>
  )
}
