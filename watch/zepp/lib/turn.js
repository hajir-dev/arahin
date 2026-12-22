// Convex pieces in a 100 x 100 box. Watch fonts often lack arrows, so they are drawn. Same picture as Frame.java and Turn.mc.
var ANGLES = {'↑':0, '↗':45, '→':90, '↶':180, '←':270, '↖':315}

export function shape(arrow) {
    var out = [], k, i, a, r
    if (ANGLES[arrow] !== undefined) {
        a = ANGLES[arrow] * Math.PI / 180
        out = [[50,6, 86,48, 14,48], [39,46, 61,46, 61,94, 39,94]]
        for (k = 0; k < out.length; k++) for (i = 0; i < out[k].length; i += 2) {
            var x = out[k][i] - 50, y = out[k][i + 1] - 50
            out[k][i] = 50 + x * Math.cos(a) - y * Math.sin(a)
            out[k][i + 1] = 50 + x * Math.sin(a) + y * Math.cos(a)
        }
        return out
    }
    if (arrow === '⟳') {
        for (k = 0; k < 12; k++) {
            var ring = []
            for (i = 0; i < 4; i++) {
                a = Math.PI / 6 * (k + (i === 1 || i === 2 ? 1 : 0)); r = i < 2 ? 42 : 27
                ring.push(50 + r * Math.sin(a), 50 - r * Math.cos(a))
            }
            out.push(ring)
        }
        return out
    }
    if (arrow === '⚑') return [[26,8, 36,8, 36,94, 26,94], [36,10, 84,29, 36,48]]
    if (arrow === '…') return [[14,43, 28,43, 28,57, 14,57], [43,43, 57,43, 57,57, 43,57], [72,43, 86,43, 86,57, 72,57]]
    return []
}

// Horizontal runs of the 24 x 24 icon as x, y, length. Fewer drawing calls than single dots.
export function runs(glyph) {
    var out = [], y, x, from
    if (!glyph) return out
    for (y = 0; y < 24; y++) for (x = 0, from = -1; x <= 24; x++) {
        var on = x < 24 && (parseInt(glyph.charAt((y * 24 + x) >> 2), 16) & (8 >> (x % 4))) !== 0
        if (on && from < 0) from = x
        if (!on && from >= 0) { out.push([from, y, x - from]); from = -1 }
    }
    return out
}
