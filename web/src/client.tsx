// 클라이언트 엔트리: 경로 로케일의 데이터 청크를 받은 뒤 hydrate 한다(렌더 중 gameData()가 동기로 읽힌다).
import { StartClient } from '@tanstack/react-start/client'
import { StrictMode, startTransition } from 'react'
import { hydrateRoot } from 'react-dom/client'
import { loadGameData } from './core/data/load.ts'
import { toLocale } from './core/data/locale.ts'
import { reloadOnStaleChunk } from './app/staleChunk.ts'

reloadOnStaleChunk(window)

const hydrate = () =>
  startTransition(() => {
    hydrateRoot(
      document,
      <StrictMode>
        <StartClient />
      </StrictMode>,
    )
  })

loadGameData(toLocale(location.pathname.split('/')[1])).then(hydrate, hydrate)
