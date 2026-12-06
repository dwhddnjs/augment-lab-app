import type { CustomSearch } from './search.ts'

// 스텁(W-29d가 채운다). 라우트 파일이 이 컴포넌트를 import 한다 — 이름과 props는 바꾸지 않는다.
export function CustomPage(props: { search: CustomSearch }) {
  void props
  return (
    <main>
      <h1>커스텀 빌드</h1>
      <p>W-29d 스텁</p>
    </main>
  )
}
