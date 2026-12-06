import { createFileRoute } from '@tanstack/react-router'
import { toLocale } from '../../core/data/locale.ts'
import { headFor } from '../../seo/head.ts'
import { LandingPage } from '../../features/landing/LandingPage.tsx'

export const Route = createFileRoute('/{-$locale}/')({
  head: ({ params }) => headFor('landing', { locale: toLocale(params.locale) }),
  component: () => <LandingPage />,
})
