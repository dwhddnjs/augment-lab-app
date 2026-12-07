import type { CustomSearch } from './search.ts'
import { CustomScreen } from './screen/CustomScreen.tsx'

// 라우트 파일이 이 컴포넌트를 import 한다 — 이름과 props는 바꾸지 않는다. 화면은 screen/.
export function CustomPage(props: { search: CustomSearch }) {
  return <CustomScreen search={props.search} />
}
