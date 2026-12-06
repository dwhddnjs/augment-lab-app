// 게임 이미지 공용 로더 (spec design-system.md §2.8 RemoteImage·AugmentImage, 앱 Infra/Images).
// - src를 목록으로 주면 실패할 때마다 다음 주소로, 다 실패하면 fallback.
// - width·height 필수: 상자 크기·aspect-ratio가 먼저 잡혀 레이아웃이 밀리지 않는다(CLS 0).
//   반응형으로 쓰려면 style로 width:'100%'·height:'auto'를 주면 비율은 유지된다.
// - 로딩 중 배경 surface.raised, 200ms 페이드(bare면 둘 다 없음 — 증강 아이콘).
// 모서리·테두리는 호출측 style/className(overflow:hidden이라 radius만 주면 잘린다).
import { useEffect, useRef, useState, type CSSProperties, type ReactNode } from 'react'
import { augmentImageUrls, localAugmentIcon } from '../../core/data/cdn.ts'

export type GameImageProps = {
  /** 주소 하나 또는 폴백 체인(앞에서부터 시도). 빈 목록이면 바로 fallback */
  src: string | readonly string[]
  width: number
  height: number
  /** 대체 텍스트. 없으면 장식 이미지(alt="") */
  alt?: string
  /** 기본 cover(RemoteImage), 아이콘은 contain */
  fit?: 'cover' | 'contain'
  /** 체인이 다 실패했을 때 상자 가운데에 그릴 것(보통 <Icon>) */
  fallback?: ReactNode
  /** placeholder 배경·페이드 없이(AugmentImage: 투명 배경, 전환 0) */
  bare?: boolean
  /** 첫 화면 큰 이미지(LCP) — lazy 대신 eager + fetchpriority high */
  priority?: boolean
  className?: string
  style?: CSSProperties
}

export function GameImage(props: GameImageProps) {
  const urls = typeof props.src === 'string' ? [props.src] : props.src
  // 체인이 바뀌면 처음 주소부터 다시(상태를 key로 초기화)
  return <GameImageChain key={urls.join('\n')} {...props} urls={urls} />
}

function GameImageChain({
  urls,
  width,
  height,
  alt = '',
  fit = 'cover',
  fallback,
  bare = false,
  priority = false,
  className,
  style,
}: GameImageProps & { urls: readonly string[] }) {
  const [step, setStep] = useState(0)
  const [loaded, setLoaded] = useState(false)
  const img = useRef<HTMLImageElement>(null)
  const fired = useRef(false)
  const url = urls[step]
  const onLoad = () => ((fired.current = true), setLoaded(true))
  const onError = () => ((fired.current = true), setStep((s) => s + 1))

  // 프리렌더 HTML의 이미지가 hydrate 전에 끝났으면 load·error 이벤트를 놓친다 → 마운트 때 한 번 직접 확인.
  // 이벤트가 한 번이라도 왔으면 건너뛴다(같은 실패를 두 번 세지 않게).
  useEffect(() => {
    const el = img.current
    if (fired.current || !el?.complete) return
    if (el.naturalWidth > 0) onLoad()
    else onError()
  }, [])

  return (
    <span
      className={className}
      style={{
        display: 'inline-flex',
        alignItems: 'center',
        justifyContent: 'center',
        flexShrink: 0,
        overflow: 'hidden',
        width,
        height,
        aspectRatio: `${width} / ${height}`,
        background: bare ? undefined : 'var(--surface-raised)',
        ...style,
      }}
    >
      {url === undefined ? (
        fallback
      ) : (
        <img
          ref={img}
          src={url}
          alt={alt}
          width={width}
          height={height}
          loading={priority ? 'eager' : 'lazy'}
          decoding="async"
          fetchPriority={priority ? 'high' : undefined}
          draggable={false}
          onLoad={onLoad}
          onError={onError}
          style={{
            display: 'block',
            width: '100%',
            height: '100%',
            objectFit: fit,
            opacity: bare || loaded ? 1 : 0,
            transition: bare ? undefined : 'opacity 200ms ease-out',
          }}
        />
      )}
    </span>
  )
}

export type AugmentImageProps = {
  /** 증강의 iconPath(data JSON 그대로) */
  iconPath: string
  size: number
  alt?: string
  /** 아이콘을 끝내 못 받았을 때 — 보통 희귀도 글리프 <Icon size={Math.round(size * 0.62)}> */
  fallback?: ReactNode
  className?: string
  style?: CSSProperties
}

/** 증강 아이콘: 로컬 아이콘 → CDragon large → base → small → fallback. 투명 배경, 전환 0, contain */
export function AugmentImage({ iconPath, size, ...rest }: AugmentImageProps) {
  const src = iconPath ? (localAugmentIcon(iconPath) ?? augmentImageUrls(iconPath)) : []
  return <GameImage {...rest} src={src} width={size} height={size} fit="contain" bare />
}
