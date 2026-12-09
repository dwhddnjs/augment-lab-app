// 프리렌더 결과(dist/client) 검사 — `npm run build` 뒤 `node scripts/check-dist.ts`. 문제가 있으면 exit 1.
//  1. HTML 집합 = prerenderPages 집합(챔피언 172×2·증강 233×2·정적·앱 셸·404)
//  2. 페이지마다 <html lang>·<title>. 색인 페이지: description·canonical·hreflang 3종·og:title·og:image, noindex 없음. 앱 화면: noindex
//  3. sitemap.xml <loc> 집합 = 색인 페이지 집합
//  4. 게임 데이터 발행(data/v1/manifest.json + 해시 파일 15개)
import { existsSync, readFileSync, readdirSync } from 'node:fs'
import { prerenderPages } from '../src/seo/prerender-pages.ts'
import { absolute } from '../src/seo/site.ts'
import { DATA_FILES, type ReleaseManifest } from './emit-data-release.ts'

const dist = new URL('../dist/client/', import.meta.url)
const errors: string[] = []
const fail = (msg: string) => errors.push(msg)

const fileOf = (path: string) => (path === '/' ? 'index.html' : `${path.slice(1)}.html`)
const htmlFiles = (dir: URL, prefix = ''): string[] =>
  readdirSync(dir, { withFileTypes: true }).flatMap((e) =>
    e.isDirectory()
      ? htmlFiles(new URL(`${e.name}/`, dir), `${prefix}${e.name}/`)
      : e.name.endsWith('.html') ? [`${prefix}${e.name}`] : [],
  )

if (!existsSync(dist)) {
  console.error('check-dist: dist/client 없음 — 먼저 npm run build')
  process.exit(1)
}

const pages = prerenderPages()
const expected = new Set(pages.map((p) => fileOf(p.path)))
const actual = new Set(htmlFiles(dist))
for (const f of expected) if (!actual.has(f)) fail(`HTML 없음: ${f}`)
for (const f of actual) if (!expected.has(f)) fail(`목록에 없는 HTML: ${f}`)

const attr = (head: string, re: RegExp) => re.exec(head)?.[1]
for (const page of pages) {
  const file = fileOf(page.path)
  if (!actual.has(file)) continue
  const html = readFileSync(new URL(file, dist), 'utf8')
  const head = html.slice(0, html.indexOf('</head>'))
  const lang = page.path === '/en' || page.path.startsWith('/en/') ? 'en' : 'ko'
  const where = page.path
  if (attr(html, /<html[^>]*\blang="([^"]+)"/) !== lang) fail(`${where}: <html lang="${lang}"> 아님`)
  if (!attr(head, /<title>([^<]+)<\/title>/)) fail(`${where}: <title> 없음`)
  const noindex = /<meta name="robots" content="[^"]*noindex/.test(head)
  if (page.sitemap?.exclude) {
    if (!noindex) fail(`${where}: 앱 화면인데 noindex 없음`)
    continue
  }
  if (noindex) fail(`${where}: 색인 페이지에 noindex`)
  if (!attr(head, /<meta name="description" content="([^"]+)"/)) fail(`${where}: description 없음`)
  const canonical = attr(head, /<link rel="canonical" href="([^"]+)"/)
  if (canonical !== absolute(page.path)) fail(`${where}: canonical ${canonical ?? '없음'} ≠ ${absolute(page.path)}`)
  for (const ref of page.sitemap?.alternateRefs ?? []) {
    const re = new RegExp(`<link rel="alternate" hreflang="${ref.hreflang}" href="([^"]+)"`, 'i')
    if (attr(head, re) !== ref.href) fail(`${where}: hreflang ${ref.hreflang} ≠ ${ref.href}`)
  }
  if (!/<meta property="og:title"/.test(head)) fail(`${where}: og:title 없음`)
  if (!/<meta property="og:image"/.test(head)) fail(`${where}: og:image 없음`)
}

const sitemapFile = new URL('sitemap.xml', dist)
if (!existsSync(sitemapFile)) fail('sitemap.xml 없음 — vite.config의 tanstackStart({ sitemap: { enabled, host } }) 확인')
else {
  const locs = new Set([...readFileSync(sitemapFile, 'utf8').matchAll(/<loc>([^<]+)<\/loc>/g)].map((m) => m[1]!))
  const want = new Set(pages.filter((p) => !p.sitemap?.exclude).map((p) => absolute(p.path)))
  for (const u of want) if (!locs.has(u)) fail(`sitemap에 없음: ${u}`)
  for (const u of locs) if (!want.has(u)) fail(`sitemap에 남는 주소: ${u}`)
}
for (const f of ['robots.txt', '_redirects', '_headers', 'og/ko.png', 'og/en.png'])
  if (!existsSync(new URL(f, dist))) fail(`${f} 없음`)

const manifestFile = new URL('data/v1/manifest.json', dist)
if (!existsSync(manifestFile)) fail('data/v1/manifest.json 없음 — emit-data-release 확인')
else {
  const m = JSON.parse(readFileSync(manifestFile, 'utf8')) as ReleaseManifest
  for (const name of DATA_FILES) {
    const f = m.files[name]
    if (!f) fail(`매니페스트에 ${name} 없음`)
    else if (!existsSync(new URL(f.path.slice(1), dist))) fail(`발행 파일 없음: ${f.path}`)
  }
}

if (errors.length) {
  console.error(`check-dist: ${errors.length}건\n${errors.slice(0, 50).join('\n')}`)
  process.exit(1)
}
console.log(`check-dist: HTML ${actual.size}장 · 색인 ${pages.filter((p) => !p.sitemap?.exclude).length}장 · 데이터 ${DATA_FILES.length}개 통과`)
