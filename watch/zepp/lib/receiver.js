// No Huawei dependencies. The phone and watch clocks must agree.
export function receive(previous, input, now) {
    var frame
    try {
        if (typeof input !== 'string' || input.length > 1024) return null
        frame = JSON.parse(input)
    } catch (e) { return null }
    if (!frame || frame.v !== 1 || typeof frame.id !== 'string' || !frame.id.length ||
        typeof frame.n !== 'number' || frame.n < 1 || frame.n % 1 !== 0 ||
        typeof frame.at !== 'number' || frame.at > now + 10000 ||
        typeof frame.end !== 'boolean' || typeof frame.test !== 'boolean') return null
    var until = frame.at + (frame.test ? 20000 : 90000)
    if (until <= now) return null
    if (previous) {
        if (frame.at < previous.at) return null
        if (frame.id === previous.id && (frame.n <= previous.n || previous.end)) return null
        if (frame.id !== previous.id && frame.end) return null
        if (frame.test && !previous.test && !previous.end && previous.until > now) return null
    }
    if (!frame.end) {
        if (typeof frame.title !== 'string' || typeof frame.arrow !== 'string' ||
            typeof frame.detail !== 'string' || typeof frame.info !== 'string') return null
        if (frame.glyph && (typeof frame.glyph !== 'string' || frame.glyph.length !== 144 || !only(frame.glyph, '0123456789abcdef'))) return null
        var path = frame.map || []
        if (!Array.isArray(path) || path.length > 84 || path.length % 2) return null
        for (var i=0;i<path.length;i++) {
            if (typeof path[i] !== 'number' || path[i]<0 || path[i]>100) return null
        }
    }
    frame.until=until
    return frame
}

// Huawei Lite Wearable runs JerryScript without regular expressions, so characters are compared one by one.
function only(text, allowed) {
    for (var i=0;i<text.length;i++) if (allowed.indexOf(text.charAt(i)) < 0) return false
    return true
}

// The distance is what matters most, so it gets its own line: "Belok kanan · 150 m" becomes 150 m, then the rest.
export function words(frame) {
    var cut = frame.title.lastIndexOf(' · '), far = cut < 0 ? '' : frame.title.substring(cut + 3)
    if (!far || !only(far.charAt(0), '0123456789')) return {main:frame.title, rest:frame.detail}
    var action = frame.title.substring(0, cut)
    return {main:far, rest:action + (frame.detail ? ' · ' + frame.detail : '')}
}

// The phone sends the language of its app. Before the first message the language of the watch counts. English is the fallback.
export function say(language, en, id) {
    return language === 'id' || language === 'in' ? id : en
}
