// 404 화면 — __root의 notFoundComponent이자 /404(→ 404.html). 셸 밖에서도 그려지므로 홈으로 가는 길을 스스로 갖는다.
import type { Locale } from '../core/data/locale.ts'
import { L10n } from '../core/settings/l10n.ts'
import { AppLink, useLocale } from './nav.tsx'
import s from './notfound.module.css'

const L = L10n({
  ko: { head: '404 — 증강 연구소', title: '페이지를 찾을 수 없어요', body: '주소가 바뀌었거나 없는 페이지예요.', home: '메인으로', tierlist: '티어리스트', augments: '증강 도감' },
  en: { head: '404 — Augment Lab', title: 'Page not found', body: "This page moved or doesn't exist.", home: 'Go to Home', tierlist: 'Tier List', augments: 'Augments' },
})

/** 404 head — /404 라우트(404.html)와 클라이언트 notFound(로케일 레이아웃)가 같은 태그를 내야 hydrate가 맞는다 */
export const notFoundHead = (locale: Locale) => ({ meta: [{ title: L.t(locale)('head') }, { name: 'robots', content: 'noindex' }] })

export function NotFound() {
  const t = L.t(useLocale())
  return (
    <main className={s.page}>
      <h1 className={`t-display ${s.code}`}>404</h1>
      <p className="t-heading">{t('title')}</p>
      <p className={`t-body ${s.body}`}>{t('body')}</p>
      {/* 셸 밖이라 상단 바가 없다 — 주요 페이지로 가는 길을 여기서 준다 */}
      <nav className={s.links}>
        <AppLink to="/home" className={`t-label ${s.home}`}>
          {t('home')}
        </AppLink>
        <AppLink to="/tierlist" className={`t-label ${s.secondary}`}>
          {t('tierlist')}
        </AppLink>
        <AppLink to="/augments" className={`t-label ${s.secondary}`}>
          {t('augments')}
        </AppLink>
      </nav>
    </main>
  )
}
