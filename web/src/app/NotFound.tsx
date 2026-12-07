// 404 화면 — __root의 notFoundComponent이자 /404(→ 404.html). 셸 밖에서도 그려지므로 홈으로 가는 길을 스스로 갖는다.
import { L10n } from '../core/settings/l10n.ts'
import { AppLink, useLocale } from './nav.tsx'
import s from './notfound.module.css'

const L = L10n({
  ko: { title: '페이지를 찾을 수 없어요', body: '주소가 바뀌었거나 없는 페이지예요.', home: '메인으로' },
  en: { title: 'Page not found', body: "This page moved or doesn't exist.", home: 'Go to Home' },
})

export function NotFound() {
  const t = L.t(useLocale())
  return (
    <main className={s.page}>
      <p className={`t-display ${s.code}`}>404</p>
      <h1 className="t-heading">{t('title')}</h1>
      <p className={`t-body ${s.body}`}>{t('body')}</p>
      <AppLink to="/home" className={`t-label ${s.home}`}>
        {t('home')}
      </AppLink>
    </main>
  )
}
