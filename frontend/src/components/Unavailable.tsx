import { Info } from 'lucide-react'

export function Unavailable({ title, detail }: { title: string; detail: string }) {
  return (
    <div className="rounded-3xl border border-amber-200 bg-amber-50 p-6 text-amber-950">
      <div className="flex gap-3">
        <Info className="mt-0.5 shrink-0" size={20} />
        <div>
          <h3 className="font-bold">{title}</h3>
          <p className="mt-1 text-sm leading-6 text-amber-800">{detail}</p>
        </div>
      </div>
    </div>
  )
}
