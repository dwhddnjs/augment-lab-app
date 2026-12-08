// 허용 Origin: 웹 본 주소, 그 프리뷰(https://<무엇>.<웹 호스트>), 개발·테스트에서만 http://localhost:*
export function isAllowedOrigin(origin: string, webOrigin: string, dev: boolean): boolean {
  let o: URL
  try {
    o = new URL(origin)
  } catch {
    return false
  }
  if (o.origin !== origin) return false
  const web = new URL(webOrigin)
  if (origin === web.origin) return true
  if (o.protocol === web.protocol && o.port === web.port && o.hostname.endsWith(`.${web.hostname}`)) return true
  return dev && o.protocol === 'http:' && (o.hostname === 'localhost' || o.hostname === '127.0.0.1')
}
