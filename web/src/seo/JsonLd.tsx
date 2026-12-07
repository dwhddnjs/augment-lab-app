// JSON-LD — 공통 노드는 headFor가 <head>에 넣고, 페이지 전용(FAQPage·ItemList)은 화면이 <JsonLd>로 그린다.
export type JsonLdNode = { '@type': string } & Record<string, unknown>

/** <script> 안에서 닫는 태그가 생기지 않게 '<'를 이스케이프한다 */
const serialize = (node: JsonLdNode) =>
  JSON.stringify({ '@context': 'https://schema.org', ...node }).replace(/</g, '\\u003c')

/** route head()의 scripts 항목 */
export const jsonLdScript = (node: JsonLdNode) => ({ type: 'application/ld+json', children: serialize(node) })

export function JsonLd({ data }: { data: JsonLdNode }) {
  return <script type="application/ld+json" dangerouslySetInnerHTML={{ __html: serialize(data) }} />
}
