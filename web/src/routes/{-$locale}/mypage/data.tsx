import { createFileRoute } from '@tanstack/react-router'
import { toLocale } from '../../../core/data/locale.ts'
import { headFor } from '../../../seo/head.ts'
import { DataManagePage } from '../../../features/data-manage/DataManagePage.tsx'

export const Route = createFileRoute('/{-$locale}/mypage/data')({
  ssr: false,
  head: ({ params }) => headFor('data', { locale: toLocale(params.locale) }),
  component: () => <DataManagePage />,
})
