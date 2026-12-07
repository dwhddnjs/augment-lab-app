import { createFileRoute } from '@tanstack/react-router'
import { toLocale } from '../../core/data/locale.ts'
import { headFor } from '../../seo/head.ts'
import { BuildDetailPage } from '../../features/build-detail/BuildDetailPage.tsx'


export const Route = createFileRoute('/{-$locale}/build')({
  ssr: false,
  validateSearch: (raw: Record<string, unknown>): { id?: string; saved?: 1 } => ({
    id: typeof raw.id === 'string' && raw.id ? raw.id : undefined,
    saved: raw.saved === 1 || raw.saved === '1' ? 1 : undefined,
  }),
  head: ({ params }) => headFor('build', { locale: toLocale(params.locale) }),
  component: function Page() {
    const { id, saved } = Route.useSearch()
    return <BuildDetailPage key={id} id={id} saved={saved === 1} />
  },
})
