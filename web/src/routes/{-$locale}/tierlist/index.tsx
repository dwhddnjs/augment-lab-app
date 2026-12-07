import { createFileRoute } from '@tanstack/react-router'
import { toLocale } from '../../../core/data/locale.ts'
import { headFor } from '../../../seo/head.ts'
import { TierlistPage } from '../../../features/tierlist/list/TierlistPage.tsx'

export const Route = createFileRoute('/{-$locale}/tierlist/')({
  head: ({ params }) => headFor('tierlist', { locale: toLocale(params.locale) }),
  component: () => <TierlistPage />,
})
