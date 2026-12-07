import { createFileRoute, notFound } from '@tanstack/react-router'
import { gameData } from '../../../core/data/load.ts'
import { toLocale } from '../../../core/data/locale.ts'
import { headFor } from '../../../seo/head.ts'
import { AugmentPage } from '../../../features/augments/AugmentPage.tsx'

export const Route = createFileRoute('/{-$locale}/augments/$id')({
  // 없는 증강은 렌더 전에 notFound — 렌더 중 throw는 콘솔 오류·hydrate 불일치(404.html)를 낸다
  beforeLoad: ({ params }) => {
    if (!gameData(toLocale(params.locale)).augmentPool.some((a) => a.id === params.id)) throw notFound()
  },
  head: ({ params }) => headFor('augment', { locale: toLocale(params.locale), params }),
  component: function Page() {
    const { id } = Route.useParams()
    return <AugmentPage key={id} id={id} />
  },
})
