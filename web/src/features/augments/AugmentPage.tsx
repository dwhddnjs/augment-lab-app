// 스텁(W-42가 채운다). 라우트 파일이 이 컴포넌트를 import 한다 — 이름과 props는 바꾸지 않는다.
export function AugmentPage(props: { id: string }) {
  void props
  return (
    <main>
      <h1>증강</h1>
      <p>W-42 스텁</p>
    </main>
  )
}
