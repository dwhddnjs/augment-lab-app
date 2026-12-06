import { createFileRoute } from '@tanstack/react-router'
import { toLocale } from '../../../core/data/locale.ts'
import { headFor } from '../../../seo/head.ts'
import { MypagePage } from '../../../features/mypage/MypagePage.tsx'

export const Route = createFileRoute('/{-$locale}/mypage/')({
  ssr: false,
  head: ({ params }) => headFor('mypage', { locale: toLocale(params.locale) }),
  component: () => <MypagePage />,
})
