import type { AramSearch } from './search.ts'
import { AramScreen } from './screen/AramScreen.tsx'

// 라우트 파일이 이 컴포넌트를 import 한다 — 이름과 props는 바꾸지 않는다. 화면은 screen/.
export function AramPage(props: { search: AramSearch }) {
  return <AramScreen search={props.search} />
}
