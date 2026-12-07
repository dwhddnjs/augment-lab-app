// 마이페이지(설정) — spec mypage.md §1, iOS MyPageScreen. 웹: 앱 버전 = `web · <커밋 해시>`, 그 아래 앱 다운로드(App Store·Play) 행.
// 테마·언어 Picker는 정적 SettingsRow 위에 투명 <select>를 덮어 행 어디를 눌러도 브라우저 기본 메뉴가 열린다(iOS automatic Picker처럼).
import { useAppNav, useLocale } from '../../app/nav.tsx'
import { gameData } from '../../core/data/load.ts'
import type { Locale } from '../../core/data/locale.ts'
import { L10n } from '../../core/settings/l10n.ts'
import type { ThemePreference } from '../../core/settings/theme.ts'
import { useSetLocale, useThemePreference } from '../../infra/settings/settings.ts'
import { SettingsRow, SettingsSection } from '../../ui/common/Common.tsx'
import type { IconRef } from '../../ui/surface/Glass.tsx'
import s from './mypage.module.css'

const GITHUB_URL = 'https://github.com/dwhddnjs/aram-augment-lab-app'
const PRIVACY_URL = 'https://dwhddnjs.github.io/augment-lab-app/privacy/'
const FEEDBACK_URL = 'mailto:syd1215no@gmail.com' // RN mypage-screen.tsx FEEDBACK_EMAIL 그대로(iOS·Android와 같음)
const APP_STORE_URL = 'https://apps.apple.com/kr/app/id6783073993'
const PLAY_URL = 'https://play.google.com/store/apps/details?id=com.porcana'
// 빌드 때 VITE_COMMIT(짧은 해시)을 넣는다. 없으면(로컬 dev) 'dev'
const COMMIT = (import.meta.env.VITE_COMMIT as string | undefined)?.slice(0, 7) || 'dev'

const L = L10n({
  ko: {
    title: '마이페이지', general: '일반', theme: '테마', system: '시스템', light: '라이트', dark: '다크',
    language: '언어', dataManage: '데이터 관리', info: '정보', version: '앱 버전',
    patch: '패치 버전', appStore: 'App Store에서 받기', play: 'Google Play에서 받기',
    github: 'GitHub', feedback: '피드백 보내기', privacy: '개인정보처리방침',
    disclaimer: '이 앱은 Riot Games가 제작·후원·승인하지 않은 비공식 앱입니다. League of Legends 및 Riot Games는 Riot Games, Inc.의 상표 또는 등록 상표입니다.',
  },
  en: {
    title: 'My Page', general: 'General', theme: 'Theme', system: 'System', light: 'Light', dark: 'Dark',
    language: 'Language', dataManage: 'Manage Data', info: 'About', version: 'App Version',
    patch: 'Game Patch', appStore: 'Get it on the App Store', play: 'Get it on Google Play',
    github: 'GitHub', feedback: 'Send feedback', privacy: 'Privacy Policy',
    disclaimer: 'This app is unofficial and is not endorsed by, sponsored by, or affiliated with Riot Games. League of Legends and Riot Games are trademarks or registered trademarks of Riot Games, Inc.',
  },
})

const LOCALE_NAMES: Record<Locale, string> = { ko: '한국어', en: 'English' }
const ICON = 'var(--text-primary)'
const sf = (name: Extract<IconRef, { kind: 'sf' }>['name']): IconRef => ({ kind: 'sf', name })

/** 정적 행 + 투명 select. 값은 행 오른쪽에 보인다 */
function PickerRow<T extends string>(props: { label: string; icon: IconRef; value: T; options: readonly (readonly [T, string])[]; onChange: (v: T) => void }) {
  const current = props.options.find(([v]) => v === props.value)?.[1]
  return (
    <div className={s.picker}>
      <SettingsRow label={props.label} icon={props.icon} iconColor={ICON} value={current} />
      <select className={s.select} aria-label={props.label} value={props.value} onChange={(e) => props.onChange(e.currentTarget.value as T)}>
        {props.options.map(([v, name]) => (
          <option key={v} value={v}>
            {name}
          </option>
        ))}
      </select>
    </div>
  )
}

export function MypagePage() {
  const locale = useLocale()
  const t = L.t(locale)
  const nav = useAppNav()
  const setLocale = useSetLocale()
  const { preference, setPreference } = useThemePreference()
  const themes = [['system', t('system')], ['light', t('light')], ['dark', t('dark')]] as const satisfies readonly (readonly [ThemePreference, string])[]
  const locales = (['ko', 'en'] as const).map((l) => [l, LOCALE_NAMES[l]] as const)

  return (
    <main className={s.page}>
      <h1 className={`t-title ${s.title}`}>{t('title')}</h1>
      <SettingsSection header={t('general')}>
        <PickerRow label={t('theme')} icon={sf('circle.lefthalf.filled')} value={preference} options={themes} onChange={setPreference} />
        <PickerRow label={t('language')} icon={sf('globe')} value={locale} options={locales} onChange={(l) => void setLocale(l)} />
        <SettingsRow label={t('dataManage')} icon={sf('externaldrive')} iconColor={ICON} onClick={() => void nav.go('/mypage/data')} />
      </SettingsSection>
      <SettingsSection header={t('info')} footer={t('disclaimer')}>
        <SettingsRow label={t('version')} icon={sf('info.circle')} iconColor={ICON} value={`web · ${COMMIT}`} />
        <SettingsRow label={t('appStore')} icon={{ kind: 'mci', name: 'arrow-down-circle-outline' }} iconColor={ICON} href={APP_STORE_URL} />
        <SettingsRow label={t('play')} icon={{ kind: 'mci', name: 'arrow-down-circle-outline' }} iconColor={ICON} href={PLAY_URL} />
        <SettingsRow label={t('patch')} icon={sf('gamecontroller')} iconColor={ICON} value={gameData(locale).version.patch} />
        <SettingsRow label={t('github')} icon={sf('chevron.left.forwardslash.chevron.right')} iconColor={ICON} href={GITHUB_URL} />
        <SettingsRow label={t('feedback')} icon={sf('envelope')} iconColor={ICON} href={FEEDBACK_URL} />
        <SettingsRow label={t('privacy')} icon={sf('hand.raised')} iconColor={ICON} href={locale === 'ko' ? PRIVACY_URL : `${PRIVACY_URL}en/`} />
      </SettingsSection>
    </main>
  )
}
