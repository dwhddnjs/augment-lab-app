import { createFileRoute, notFound } from '@tanstack/react-router'
import { championSlug } from '../../../app/nav.tsx'
import { gameData } from '../../../core/data/load.ts'
import { toLocale } from '../../../core/data/locale.ts'
import { headFor } from '../../../seo/head.ts'
import { TierlistChampionPage } from '../../../features/tierlist/champion/TierlistChampionPage.tsx'

export const Route = createFileRoute('/{-$locale}/tierlist/$champion')({
  // 없는 챔피언은 렌더 전에 notFound — 렌더 중 throw는 콘솔 오류·hydrate 불일치(404.html)를 낸다
  beforeLoad: ({ params }) => {
    if (!gameData(toLocale(params.locale)).champions.some((c) => championSlug(c.id) === params.champion)) throw notFound()
  },
  head: ({ params }) => headFor('tierlist-champion', { locale: toLocale(params.locale), params }),
  component: function Page() {
    const { champion } = Route.useParams()
    return <TierlistChampionPage key={champion} slug={champion} />
  },
})
