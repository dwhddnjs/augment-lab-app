import { createFileRoute } from '@tanstack/react-router'
import { toLocale } from '../../core/data/locale.ts'
import { headFor } from '../../seo/head.ts'
import { HomePage } from '../../features/home/HomePage.tsx'

export const Route = createFileRoute('/{-$locale}/home')({
  head: ({ params }) => headFor('home', { locale: toLocale(params.locale) }),
  component: () => <HomePage />,
})
