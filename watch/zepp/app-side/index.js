import { BaseSideService } from '@zeppos/zml/base-side'

// Runs inside the Zepp app on the phone. Arahin answers only on this phone and only with the code.
const URL = 'http://127.0.0.1:47931/v1/guide'

AppSideService(
  BaseSideService({
    onInit() {},
    onRun() {},
    onDestroy() {},
    onRequest(req, reply) {
      if (req.method !== 'guide') { reply('unknown'); return }
      const code = (this.settings.getItem('code') || '').trim().toUpperCase()
      if (!code) { reply(null, { state: 'code' }); return }
      fetch({ url: URL, method: 'GET', headers: { 'X-Arahin-Code': code } })
        .then((res) => {
          if (res.status === 403) { reply(null, { state: 'code' }); return }
          // Some models return text, others an object.
          const text = typeof res.body === 'string' ? res.body : JSON.stringify(res.body)
          // Nothing new: keep the Bluetooth message short.
          const same = text === this.last && req.params && req.params.known === true
          this.last = text
          reply(null, same ? { state: 'same' } : { state: 'ok', frame: text })
        })
        .catch(() => reply(null, { state: 'phone' }))
    },
  }),
)
