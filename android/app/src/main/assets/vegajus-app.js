// Roda antes do site, só na origem do app. Cobre o que a WebView do Android não faz sozinha:
// salvar arquivos gerados na página, imprimir e fechar a camada aberta com o botão voltar.
;(() => {
  const native = window.VegaJusNative
  if (!native || window.top !== window) return

  const CHUNK = 384 * 1024 // múltiplo de 3: o base64 de cada pedaço junta sem sobra
  const blobs = new Map()
  const createObjectURL = URL.createObjectURL.bind(URL)
  const revokeObjectURL = URL.revokeObjectURL.bind(URL)
  URL.createObjectURL = (source) => {
    const url = createObjectURL(source)
    if (source instanceof Blob) blobs.set(url, source)
    return url
  }
  URL.revokeObjectURL = (url) => {
    blobs.delete(url)
    revokeObjectURL(url)
  }

  const send = (message) => native.postMessage(JSON.stringify(message))

  const base64 = (blob) =>
    new Promise((resolve, reject) => {
      const reader = new FileReader()
      reader.onload = () => resolve(String(reader.result).split(',')[1] ?? '')
      reader.onerror = () => reject(reader.error)
      reader.readAsDataURL(blob)
    })

  let sequence = 0
  const saveBlob = async (blob, name) => {
    const id = `${Date.now()}-${++sequence}`
    try {
      send({ type: 'file-start', id, name, mime: blob.type })
      for (let at = 0; at < blob.size; at += CHUNK) {
        send({
          type: 'file-chunk',
          id,
          data: await base64(blob.slice(at, at + CHUNK))
        })
      }
      send({ type: 'file-end', id })
    } catch {
      send({ type: 'file-error', id })
    }
  }

  /** Devolve true quando o app assume o download do link. */
  const download = (anchor) => {
    const url = anchor.href
    const name = anchor.download || ''
    if (/^(blob|data):/.test(url)) {
      const known = blobs.get(url)
      const blob = known
        ? Promise.resolve(known)
        : fetch(url).then((response) => response.blob())
      blob.then(
        (value) => saveBlob(value, name),
        () => send({ type: 'file-error', id: '' })
      )
      return true
    }
    if (/^https?:/.test(url)) {
      send({ type: 'file-url', url, name })
      return true
    }
    return false
  }

  const click = HTMLAnchorElement.prototype.click
  HTMLAnchorElement.prototype.click = function () {
    if (this.hasAttribute('download') && download(this)) return
    click.call(this)
  }
  // Na bolha do window: quem cancelou o clique no React já teve a vez.
  window.addEventListener('click', (event) => {
    const anchor = event.target?.closest?.('a[download]')
    if (!anchor || event.defaultPrevented) return
    if (download(anchor)) event.preventDefault()
  })

  const inlineImages = (copy) =>
    Promise.all(
      [...copy.querySelectorAll('img[src^="blob:"]')].map(async (image) => {
        const blob = blobs.get(image.getAttribute('src'))
        if (blob)
          image.src = `data:${blob.type};base64,${await base64(blob)}`
      })
    )

  const print = async (target) => {
    const copy = target.document.documentElement.cloneNode(true)
    copy.querySelectorAll('script').forEach((script) => script.remove())
    await inlineImages(copy)
    send({
      type: 'print',
      title: target.document.title,
      html: `<!doctype html>${copy.outerHTML}`
    })
  }
  const enablePrint = (target) => {
    try {
      target.print = () => void print(target)
    } catch {
      // Janela de outra origem: imprime pelo próprio site dela.
    }
    return target
  }
  enablePrint(window)

  const open = window.open.bind(window)
  window.open = (...args) => {
    const target = open(...args)
    return target && enablePrint(target)
  }

  const frame = Object.getOwnPropertyDescriptor(
    HTMLIFrameElement.prototype,
    'contentWindow'
  )
  Object.defineProperty(HTMLIFrameElement.prototype, 'contentWindow', {
    ...frame,
    get() {
      const target = frame.get.call(this)
      return target && enablePrint(target)
    }
  })

  // Botão voltar. O app chama antes de sair da tela; true quer dizer que a página já resolveu.
  const LAYERS =
    '[role=dialog],[role=alertdialog],[role=menu],[role=listbox],dialog[open]'
  let stubborn = null
  const isOpen = (layer) => {
    if (layer.closest('[aria-hidden=true]') || !layer.checkVisibility())
      return false
    const { width, height } = layer.getBoundingClientRect()
    return width > 0 && height > 0
  }
  const back = () => {
    const layer = [...document.querySelectorAll(LAYERS)].filter(isOpen).pop()
    // Camada que não fechou no toque anterior não prende a pessoa: o segundo toque volta a tela.
    if (layer && layer !== stubborn) {
      const focused = document.activeElement
      const target = layer.contains(focused) ? focused : layer
      target.dispatchEvent(
        new KeyboardEvent('keydown', {
          key: 'Escape',
          code: 'Escape',
          keyCode: 27,
          bubbles: true,
          cancelable: true
        })
      )
      // Confere depois da animação de saída.
      setTimeout(() => (stubborn = isOpen(layer) ? layer : null), 400)
      return true
    }
    stubborn = null
    // Tela que tem um "voltar" próprio, sem endereço (a conversa aberta no WhatsApp), cancela este evento.
    return !window.dispatchEvent(
      new CustomEvent('vegajus:voltar', { cancelable: true })
    )
  }
  Object.defineProperty(window, '__vegajusVoltar', { value: back })
})()
