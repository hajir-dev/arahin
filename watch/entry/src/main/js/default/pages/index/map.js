// Road map drawn on the watch. Plain ES5 and basic canvas calls only, for Lite Wearable.
// Messages: k "a" = one part of an area, "r" = one part of the route, "p" = position.
var STYLE = {
    w:{width:6,color:'#17506B'}, s:{width:3,color:'#2C444D'}, a:{width:6,color:'#48626C'},
    t:{width:10,color:'#7C949B'}, m:{width:13,color:'#A89468'}
}
var SCALE = 1.25          // Watch pixels per metre.
var GLIDE = 900           // One position arrives per second. Move smoothly between them.

export function decode(text) {
    var out = [], i = 0
    function number() {
        var value = 0, shift = 0, c
        do {
            if (i >= text.length || shift > 30) throw Error('Broken line')
            c = text.charCodeAt(i++)
            if (c === 36) c = 92
            c -= 63
            if (c < 0 || c > 63) throw Error('Broken line')
            value |= (c & 31) << shift
            shift += 5
        } while (c & 32)
        return value & 1 ? ~(value >> 1) : value >> 1
    }
    while (i < text.length) {
        var line = {kind:text.charAt(i++), points:[], name:''}, x = 0, y = 0
        while (i < text.length && text.charAt(i) !== '!') {
            if (text.charAt(i) === ' ' && line.kind === 'n') {
                var end = text.indexOf('!', i)
                if (end < 0) throw Error('Broken name')
                line.name = text.substring(i + 1, end)
                i = end
                break
            }
            x += number(); y += number()
            line.points.push(x, y)
        }
        if (text.charAt(i) !== '!') throw Error('Broken line')
        i++
        out.push(line)
    }
    return out
}

export function createMap() {
    return {area:null, route:[], pose:null, from:null, since:0, wait:{}}
}

function collect(map, m) {
    var w = map.wait[m.k]
    if (!w || w.key !== m.id + '/' + m.s) w = map.wait[m.k] = {key:m.id + '/' + m.s, parts:[], got:0}
    if (typeof w.parts[m.i] !== 'string') { w.parts[m.i] = m.d; w.got++ }
    if (w.got < m.n) return null
    map.wait[m.k] = null
    return decode(w.parts.join(''))
}

// Returns true when the picture changes.
export function feed(map, text, now) {
    var m, lines
    try {
        m = JSON.parse(text)
        if (m.k === 'a' || m.k === 'r') {
            if (!(m.n > 0 && m.n <= 200 && m.i >= 0 && m.i < m.n) || typeof m.d !== 'string') return false
            lines = collect(map, m)
            if (!lines) return false
            if (m.k === 'r') {
                if (!map.area || map.area.id !== m.id) return false
                map.route = lines
                return true
            }
            if (map.area && map.from) {
                // Keep the glide continuous when the local origin moves.
                var k = 111320, east = (map.area.lon - m.lon) * k * Math.cos(m.lat * Math.PI / 180), north = (map.area.lat - m.lat) * k
                map.from = shift(map.from, east, north)
                map.pose = shift(map.pose, east, north)
            }
            map.area = {id:m.id, lat:m.lat, lon:m.lon, lines:lines}
            map.route = []
            return true
        }
        if (m.k !== 'p' || !map.area || m.id !== map.area.id) return false
        if (typeof m.x !== 'number' || typeof m.y !== 'number' || typeof m.h !== 'number' || typeof m.f !== 'number') return false
        var next = {x:m.x, y:m.y, h:m.h, f:m.f, l:m.l ? 1 : 0, g:m.g || null}
        map.from = map.pose ? place(map, now) : next
        if (Math.abs(map.from.x - next.x) + Math.abs(map.from.y - next.y) > 250) map.from = next
        map.pose = next
        map.since = now
        return true
    } catch (e) { return false }
}
function shift(p, x, y) {
    return {x:p.x + x, y:p.y + y, h:p.h, f:p.f, l:p.l, g:p.g ? [p.g[0] + x, p.g[1] + y] : null}
}
function turn(a, b, t) { return a + (((b - a) % 360 + 540) % 360 - 180) * t }

export function moving(map, now) { return !!map.pose && now - map.since < GLIDE }

export function place(map, now) {
    var a = map.from, b = map.pose, t = Math.min(1, Math.max(0, (now - map.since) / GLIDE))
    return {x:a.x + (b.x - a.x) * t, y:a.y + (b.y - a.y) * t, h:turn(a.h, b.h, t), f:turn(a.f, b.f, t), l:a.l + (b.l - a.l) * t, g:b.g}
}

// Cuts the part already travelled: starts at the closest point to the position.
export function ahead(points, x, y) {
    var best = 1e12, at = 0, px = 0, py = 0
    for (var i = 0; i + 3 < points.length; i += 2) {
        var dx = points[i + 2] - points[i], dy = points[i + 3] - points[i + 1], size = dx * dx + dy * dy
        var t = size ? Math.max(0, Math.min(1, ((x - points[i]) * dx + (y - points[i + 1]) * dy) / size)) : 0
        var qx = points[i] + t * dx, qy = points[i + 1] + t * dy, d = (qx - x) * (qx - x) + (qy - y) * (qy - y)
        if (d < best) { best = d; at = i; px = qx; py = qy }
    }
    // Far away: this piece belongs to a later part of the route.
    if (best > 1600) return points
    return [px, py].concat(points.slice(at + 2))
}

export function draw(ctx, map, now, width, height) {
    ctx.fillStyle = '#0B1D24'
    ctx.fillRect(0, 0, width, height)
    if (!map.area || !map.pose) return
    var p = place(map, now), a = p.h * Math.PI / 180, cos = Math.cos(a) * SCALE, sin = Math.sin(a) * SCALE
    var cx = width / 2, cy = height * (.4 + .16 * p.l), reach = Math.sqrt(width * width + height * height) / SCALE
    function sx(x, y) { return cx + (x - p.x) * cos - (y - p.y) * sin }
    function sy(x, y) { return cy - (x - p.x) * sin - (y - p.y) * cos }
    function trace(points) {
        // Skip lines that are clearly outside the screen.
        var l = 1e9, r = -1e9, b = 1e9, t = -1e9, i
        for (i = 0; i < points.length; i += 2) {
            if (points[i] < l) l = points[i]
            if (points[i] > r) r = points[i]
            if (points[i + 1] < b) b = points[i + 1]
            if (points[i + 1] > t) t = points[i + 1]
        }
        if (r < p.x - reach || l > p.x + reach || t < p.y - reach || b > p.y + reach) return
        ctx.moveTo(sx(points[0], points[1]), sy(points[0], points[1]))
        for (i = 2; i < points.length; i += 2) ctx.lineTo(sx(points[i], points[i + 1]), sy(points[i], points[i + 1]))
    }
    ctx.lineCap = 'round'
    ctx.lineJoin = 'round'
    var kinds = 'wsatm', n, i, lines = map.area.lines
    for (n = 0; n < kinds.length; n++) {
        ctx.beginPath()
        for (i = 0; i < lines.length; i++) if (lines[i].kind === kinds.charAt(n)) trace(lines[i].points)
        ctx.lineWidth = STYLE[kinds.charAt(n)].width
        ctx.strokeStyle = STYLE[kinds.charAt(n)].color
        ctx.stroke()
    }
    if (map.route.length) {
        ctx.beginPath()
        for (i = 0; i < map.route.length; i++) trace(i ? map.route[i].points : ahead(map.route[i].points, p.x, p.y))
        ctx.lineWidth = 19; ctx.strokeStyle = '#2516A0'; ctx.stroke()
        ctx.lineWidth = 13; ctx.strokeStyle = '#6A5DFF'; ctx.stroke()
    }
    names(ctx, lines, sx, sy, cx, cy, width, height)
    if (p.g) {
        dot(ctx, sx(p.g[0], p.g[1]), sy(p.g[0], p.g[1]), 16, '#FFFFFF')
        dot(ctx, sx(p.g[0], p.g[1]), sy(p.g[0], p.g[1]), 11, '#E5533A')
    }
    arrow(ctx, cx, cy, (p.f - p.h) * Math.PI / 180)
}
function names(ctx, lines, sx, sy, cx, cy, width, height) {
    var used = [[cx - 40, cy - 40, 80, 80]], shown = 0
    ctx.font = '20px sans-serif'
    for (var i = 0; i < lines.length && shown < 4; i++) {
        if (lines[i].kind !== 'n') continue
        var w = lines[i].name.length * 10 + 8, at = sx(lines[i].points[0], lines[i].points[1]), y = sy(lines[i].points[0], lines[i].points[1]) - 13
        // Stay clear of the rounded corners and the instruction card.
        if (at < 14 || at > width - 14 || y < 56 || y > height - 170) continue
        var x = Math.max(14, Math.min(width - 14 - w, at - w / 2))
        var free = true
        for (var k = 0; k < used.length; k++)
            if (x < used[k][0] + used[k][2] && used[k][0] < x + w && y < used[k][1] + used[k][3] && used[k][1] < y + 26) free = false
        if (!free) continue
        used.push([x, y, w, 26]); shown++
        ctx.fillStyle = '#0B1D24'; ctx.fillRect(x, y, w, 26)
        ctx.fillStyle = '#DCE8EA'; ctx.fillText(lines[i].name, x + 4, y + 20)
    }
}
function dot(ctx, x, y, r, color) {
    ctx.beginPath(); ctx.arc(x, y, r, 0, Math.PI * 2); ctx.fillStyle = color; ctx.fill()
}
function arrow(ctx, x, y, a) {
    var shape = [0, -29, 22, 23, 0, 12, -22, 23], c = Math.cos(a), s = Math.sin(a)
    ctx.beginPath()
    for (var i = 0; i < 8; i += 2) {
        var px = x + shape[i] * c - shape[i + 1] * s, py = y + shape[i] * s + shape[i + 1] * c
        if (i) ctx.lineTo(px, py); else ctx.moveTo(px, py)
    }
    ctx.closePath()
    ctx.lineWidth = 12; ctx.strokeStyle = '#FFFFFF'; ctx.stroke()
    ctx.fillStyle = '#1F7CF2'; ctx.fill()
}
