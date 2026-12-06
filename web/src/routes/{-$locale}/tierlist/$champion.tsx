import { createFileRoute } from '@tanstack/react-router'
import { toLocale } from '../../../core/data/locale.ts'
import { headFor } from '../../../seo/head.ts'
import { TierlistChampionPage } from '../../../features/tierlist/champion/TierlistChampionPage.tsx'

export const Route = createFileRoute('/{-$locale}/tierlist/$champion')({
  head: ({ params }) => headFor('tierlist-champion', { locale: toLocale(params.locale), params }),
  component: function Page() {
    const { champion } = Route.useParams()
    return <TierlistChampionPage key={champion} slug={champion} />
  },
})
