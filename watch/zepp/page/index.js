import { BasePage } from '@zeppos/zml/base-page'
import { createWidget, widget, prop, align, text_style } from '@zos/ui'
import { getDeviceInfo } from '@zos/device'
import { setPageBrightTime, resetPageBrightTime, pauseDropWristScreenOff, resetDropWristScreenOff } from '@zos/display'
import { Vibrator, VIBRATOR_SCENE_SHORT_STRONG } from '@zos/sensor'
import { getLanguage } from '@zos/settings'
import { receive, words, say } from '../lib/receiver'
import { shape, runs } from '../lib/turn'

const MINT = 0x6af5c5
// English, then Indonesian.
const HINTS = {
  code: ['Enter the code in the Zepp app', 'Isi kode di aplikasi Zepp'],
  phone: ['Open Arahin on the phone', 'Buka Arahin di HP'],
  link: ['Waiting for the Zepp app', 'Menunggu aplikasi Zepp'],
  wait: ['Waiting for directions', 'Menunggu petunjuk'],
  end: ['Finished', 'Selesai'],
}
const INDONESIAN = 8

Page(
  BasePage({
    build() {
      const { width, height } = getDeviceInfo()
      this.size = Math.round(Math.min(width, height) * 0.3)
      const line = (top, tall, size, color) => createWidget(widget.TEXT, {
        x: Math.round(width * 0.1), y: Math.round(height * top), w: Math.round(width * 0.8), h: Math.round(height * tall),
        text_size: Math.round(Math.min(width, height) * size), color, text: '',
        align_h: align.CENTER_H, align_v: align.CENTER_V, text_style: text_style.WRAP,
      })
      this.picture = createWidget(widget.CANVAS, {
        x: Math.round((width - this.size) / 2), y: Math.round(height * 0.1), w: this.size, h: this.size,
      })
      this.heading = line(0.41, 0.18, 0.12, 0xffffff)
      this.street = line(0.59, 0.2, 0.065, 0xd5e6e8)
      this.info = line(0.79, 0.13, 0.05, MINT)
      this.language = getLanguage() === INDONESIAN ? 'id' : 'en'
      this.latest = null
      this.busy = false
      this.view(null, HINTS.link)
      this.clock = setInterval(() => this.poll(), 1000)
      this.poll()
    },
    poll() {
      if (this.latest && !this.latest.end && Date.now() >= this.latest.until) {
        this.latest = null
        this.view(null, HINTS.wait)
      }
      if (this.busy) return
      this.busy = true
      this.request({ method: 'guide', params: { known: this.known === true } }, { timeout: 6000 })
        .then((answer) => { this.busy = false; this.take(answer || {}) })
        .catch(() => { this.busy = false; this.known = false; this.trouble('link') })
    },
    // An instruction that is still valid stays visible while the connection recovers.
    trouble(state) {
      if (!this.latest || this.latest.end) this.view(null, HINTS[state])
    },
    take(answer) {
      if (this.gone || answer.state === 'same') return
      if (answer.state !== 'ok') { this.known = false; this.trouble(answer.state); return }
      this.known = true
      const next = receive(this.latest, answer.frame, Date.now())
      if (!next) {
        if (!this.latest) this.view(null, HINTS.wait)
        return
      }
      this.latest = next
      if (next.lang) this.language = next.lang
      if (next.end) { this.view(null, HINTS.end); return }
      this.view(next)
      if (next.buzz === true) {
        const motor = new Vibrator()
        motor.setMode(VIBRATOR_SCENE_SHORT_STRONG)
        motor.start()
      }
    },
    awake(on) {
      if (on === this.lit) return
      this.lit = on
      if (on) { setPageBrightTime({ brightTime: 7200000 }); pauseDropWristScreenOff({ duration: 7200000 }) }
      else { resetPageBrightTime(); resetDropWristScreenOff() }
    },
    view(frame, hint) {
      const idle = hint ? say(this.language, hint[0], hint[1]) : ''
      const key = frame ? frame.id + '/' + frame.n : idle
      if (key === this.drawn) return
      this.drawn = key
      this.awake(!!frame)
      const text = frame ? words(frame) : { main: idle, rest: '' }
      this.heading.setProperty(prop.MORE, { text: text.main, text_size: Math.round(this.size * (text.main.length > 8 ? 0.27 : 0.42)) })
      this.street.setProperty(prop.TEXT, text.rest)
      this.info.setProperty(prop.TEXT, frame ? (frame.test ? say(this.language, 'SIMULATION', 'SIMULASI') : frame.info) : 'ARAHIN')
      const k = this.size / 100
      this.picture.clear({ x: 0, y: 0, w: this.size, h: this.size })
      if (!frame) return
      const pieces = shape(frame.arrow)
      pieces.forEach((p) => {
        const data = []
        for (let i = 0; i < p.length; i += 2) data.push({ x: Math.round(p[i] * k), y: Math.round(p[i + 1] * k) })
        this.picture.drawPoly({ data_array: data, color: MINT })
      })
      if (pieces.length) return
      if (frame.glyph) {
        const dot = this.size / 24
        runs(frame.glyph).forEach((r) => this.picture.drawRect({
          x: Math.round(r[0] * dot), y: Math.round(r[1] * dot), w: Math.ceil(r[2] * dot), h: Math.ceil(dot), color: MINT,
        }))
        return
      }
      const map = frame.map || []
      this.picture.setPaint({ color: MINT, line_width: 5 })
      for (let i = 0; i + 3 < map.length; i += 2)
        this.picture.drawLine({ x1: Math.round(map[i] * k), y1: Math.round(map[i + 1] * k), x2: Math.round(map[i + 2] * k), y2: Math.round(map[i + 3] * k), color: MINT })
    },
    onDestroy() {
      this.gone = true
      clearInterval(this.clock)
      this.awake(false)
    },
  }),
)
