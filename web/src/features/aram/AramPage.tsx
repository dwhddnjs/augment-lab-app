import type { AramSearch } from './search.ts'

// 스텁(W-25b가 채운다). 라우트 파일이 이 컴포넌트를 import 한다 — 이름과 props는 바꾸지 않는다.
export function AramPage(props: { search: AramSearch }) {
  void props
  return (
    <main>
      <h1>칼바람 드래프트</h1>
      <p>W-25b 스텁</p>
    </main>
  )
}
