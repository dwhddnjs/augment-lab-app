import { createFileRoute } from '@tanstack/react-router'
import { toLocale } from '../../../core/data/locale.ts'
import { headFor } from '../../../seo/head.ts'
import { ItemSelectPage } from '../../../features/item-select/ItemSelectPage.tsx'
import { useLocation } from '@tanstack/react-router'

export const Route = createFileRoute('/{-$locale}/draft/items')({
  ssr: false,
  head: ({ params }) => headFor('draft-items', { locale: toLocale(params.locale) }),
  component: function Page() {
    const state = useLocation({ select: (l) => l.state.draftItems })
    return <ItemSelectPage state={state} />
  },
})
