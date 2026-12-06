import { createFileRoute } from '@tanstack/react-router'
import { toLocale } from '../../../core/data/locale.ts'
import { headFor } from '../../../seo/head.ts'
import { AugmentPage } from '../../../features/augments/AugmentPage.tsx'

export const Route = createFileRoute('/{-$locale}/augments/$id')({
  head: ({ params }) => headFor('augment', { locale: toLocale(params.locale), params }),
  component: function Page() {
    const { id } = Route.useParams()
    return <AugmentPage key={id} id={id} />
  },
})
