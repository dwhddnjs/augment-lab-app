import { createFileRoute } from '@tanstack/react-router'
import { toLocale } from '../../../core/data/locale.ts'
import { headFor } from '../../../seo/head.ts'
import { AugmentsPage } from '../../../features/augments/AugmentsPage.tsx'

export const Route = createFileRoute('/{-$locale}/augments/')({
  head: ({ params }) => headFor('augments', { locale: toLocale(params.locale) }),
  component: () => <AugmentsPage />,
})
