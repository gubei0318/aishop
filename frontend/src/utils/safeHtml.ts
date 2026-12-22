let domPurifyPromise: Promise<any> | null = null

function loadDOMPurify() {
  domPurifyPromise ??= import('dompurify').then((mod) => mod.default ?? mod)
  return domPurifyPromise
}

export async function safeSetHTML(el: HTMLElement | null, html: string) {
  if (!el) return
  const elements = ['p', 'br', 'b', 'i', 'strong', 'em', 'ul', 'ol', 'li', 'h3', 'h4', 'code']
  const attributes: string[] = []

  if ('setHTML' in Element.prototype) {
    ;(el as any).setHTML(html, { sanitizer: { elements, attributes } })
  } else {
    const DOMPurify = await loadDOMPurify()
    el.innerHTML = DOMPurify.sanitize(html, {
      ALLOWED_TAGS: [...elements, '#text'],
      ALLOWED_ATTR: attributes,
      ALLOW_ARIA_ATTR: false,
      ALLOW_DATA_ATTR: false,
      KEEP_CONTENT: false,
    })
  }
}
