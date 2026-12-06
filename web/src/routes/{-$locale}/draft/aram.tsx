import { createFileRoute } from '@tanstack/react-router'
import { toLocale } from '../../../core/data/locale.ts'
import { headFor } from '../../../seo/head.ts'
import { AramPage } from '../../../features/aram/AramPage.tsx'
import { parseAramSearch } from '../../../features/aram/search.ts'

export const Route = createFileRoute('/{-$locale}/draft/aram')({
  ssr: false,
  validateSearch: parseAramSearch,
  head: ({ params }) => headFor('draft-aram', { locale: toLocale(params.locale) }),
  component: function Page() {
    return <AramPage search={Route.useSearch()} />
  },
})
