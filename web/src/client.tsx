// 클라이언트 엔트리: 경로 로케일의 데이터 청크를 받은 뒤 hydrate 한다(렌더 중 gameData()가 동기로 읽힌다).
import { StartClient } from '@tanstack/react-start/client'
import { StrictMode, startTransition } from 'react'
import { hydrateRoot } from 'react-dom/client'
import { loadGameData } from './core/data/load.ts'
import { toLocale } from './core/data/locale.ts'
import { reloadOnStaleChunk } from './app/staleChunk.ts'

reloadOnStaleChunk(window)

// 404.html은 없는 주소 어디에나 같은 파일로 나간다. 없는 챔피언·증강(/tierlist/nope)은 라우터가 hydrate 뒤에야 notFound를 알아
// 첫 hydrate가 서버 HTML과 어긋날 수 있고(타이밍에 따라 — CI의 WebKit에서 재현), React가 루트를 다시 그려 화면은 같다.
// 그 복구 보고(React 오류 418)만 404 페이지에서 삼킨다.
// ponytail: 404 페이지의 다른 복구 오류도 같이 삼킨다. 404 화면이 복잡해지면 오류 종류로 거를 것
const servedNotFound = document.title.startsWith('404')

const hydrate = () =>
  startTransition(() => {
    hydrateRoot(
      document,
      <StrictMode>
        <StartClient />
      </StrictMode>,
      servedNotFound ? { onRecoverableError: () => {} } : undefined,
    )
  })

loadGameData(toLocale(location.pathname.split('/')[1])).then(hydrate, hydrate)
