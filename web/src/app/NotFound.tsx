// 스텁(W-06이 채운다): 404 화면. __root의 notFoundComponent.
import { AppLink } from './nav.tsx'

export function NotFound() {
  return (
    <main>
      <h1>404</h1>
      <AppLink to="/">증강 연구소</AppLink>
    </main>
  )
}
