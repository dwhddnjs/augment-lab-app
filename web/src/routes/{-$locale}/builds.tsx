import { createFileRoute } from '@tanstack/react-router'
import { toLocale } from '../../core/data/locale.ts'
import { headFor } from '../../seo/head.ts'
import { BuildListPage } from '../../features/build-list/BuildListPage.tsx'

export const Route = createFileRoute('/{-$locale}/builds')({
  ssr: false,
  head: ({ params }) => headFor('builds', { locale: toLocale(params.locale) }),
  component: () => <BuildListPage />,
})
