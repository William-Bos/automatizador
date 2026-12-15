import {
  BadgeCheck, Camera, Download, FileOutput, FileSpreadsheet, Globe, Hourglass, Keyboard, List, MousePointerClick,
  NotebookPen, Play, Repeat, ScanText, Split, Table, Variable, Webhook, Square, type LucideIcon,
} from 'lucide-react'

const ICONES: Record<string, LucideIcon> = {
  play: Play,
  globe: Globe,
  'mouse-pointer-click': MousePointerClick,
  keyboard: Keyboard,
  list: List,
  hourglass: Hourglass,
  'scan-text': ScanText,
  'badge-check': BadgeCheck,
  table: Table,
  download: Download,
  camera: Camera,
  'file-spreadsheet': FileSpreadsheet,
  'file-output': FileOutput,
  'notebook-pen': NotebookPen,
  variable: Variable,
  webhook: Webhook,
  split: Split,
  repeat: Repeat,
}

export function Icone({ nome, className }: { nome: string; className?: string }) {
  const C = ICONES[nome] ?? Square
  return <C className={className} />
}

/** Cor de cada categoria de bloco, usada no editor e nas execuções. */
export const COR_CATEGORIA: Record<string, { fundo: string; texto: string; borda: string; ponto: string }> = {
  Início: { fundo: 'bg-emerald-50', texto: 'text-emerald-700', borda: 'border-emerald-300', ponto: '#10b981' },
  Navegador: { fundo: 'bg-marca-50', texto: 'text-marca-700', borda: 'border-marca-200', ponto: '#4f6bff' },
  'Planilhas e dados': { fundo: 'bg-amber-50', texto: 'text-amber-700', borda: 'border-amber-300', ponto: '#f59e0b' },
  Lógica: { fundo: 'bg-fuchsia-50', texto: 'text-fuchsia-700', borda: 'border-fuchsia-300', ponto: '#d946ef' },
}
