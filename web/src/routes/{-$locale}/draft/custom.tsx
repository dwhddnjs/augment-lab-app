import { createFileRoute } from '@tanstack/react-router'
import { toLocale } from '../../../core/data/locale.ts'
import { headFor } from '../../../seo/head.ts'
import { CustomPage } from '../../../features/custom/CustomPage.tsx'
import { parseCustomSearch } from '../../../features/custom/search.ts'

export const Route = createFileRoute('/{-$locale}/draft/custom')({
  ssr: false,
  validateSearch: parseCustomSearch,
  head: ({ params }) => headFor('draft-custom', { locale: toLocale(params.locale) }),
  component: function Page() {
    return <CustomPage search={Route.useSearch()} />
  },
})
