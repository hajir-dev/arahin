import Toybox.Graphics;
import Toybox.Lang;
import Toybox.Math;

//! Convex pieces in a 100 x 100 box. Same picture as turn.js. Garmin fonts have no arrows.
module Turn {
    function shape(arrow as String) as Array {
        var symbols = ["↑", "↗", "→", "↶", "←", "↖"];
        var angles = [0, 45, 90, 180, 270, 315];
        for (var k = 0; k < symbols.size(); k++) {
            if (symbols[k].equals(arrow)) {
                return [rotate([[50, 6], [86, 48], [14, 48]], angles[k]),
                        rotate([[39, 46], [61, 46], [61, 94], [39, 94]], angles[k])];
            }
        }
        if (arrow.equals("⟳")) {
            var ring = [];
            for (var k = 0; k < 12; k++) {
                var a = Math.PI / 6 * k, b = Math.PI / 6 * (k + 1);
                ring.add([[50 + 42 * Math.sin(a), 50 - 42 * Math.cos(a)], [50 + 42 * Math.sin(b), 50 - 42 * Math.cos(b)],
                          [50 + 27 * Math.sin(b), 50 - 27 * Math.cos(b)], [50 + 27 * Math.sin(a), 50 - 27 * Math.cos(a)]]);
            }
            return ring;
        }
        if (arrow.equals("⚑")) { return [[[26, 8], [36, 8], [36, 94], [26, 94]], [[36, 10], [84, 29], [36, 48]]]; }
        if (arrow.equals("…")) {
            return [[[14, 43], [28, 43], [28, 57], [14, 57]], [[43, 43], [57, 43], [57, 57], [43, 57]], [[72, 43], [86, 43], [86, 57], [72, 57]]];
        }
        return [];
    }

    function rotate(points as Array, degrees as Number) as Array {
        var a = Math.toRadians(degrees), out = [];
        for (var i = 0; i < points.size(); i++) {
            var x = points[i][0] - 50, y = points[i][1] - 50;
            out.add([50 + x * Math.cos(a) - y * Math.sin(a), 50 + x * Math.sin(a) + y * Math.cos(a)]);
        }
        return out;
    }

    function draw(dc as Dc, frame as Frame, left as Number, top as Number, size as Number) as Void {
        var pieces = shape(frame.arrow), k = size / 100.0;
        for (var i = 0; i < pieces.size(); i++) {
            var out = [];
            for (var j = 0; j < pieces[i].size(); j++) {
                out.add([(left + pieces[i][j][0] * k).toNumber(), (top + pieces[i][j][1] * k).toNumber()]);
            }
            dc.fillPolygon(out);
        }
        if (pieces.size() > 0) { return; }
        if (frame.glyph.length() == 144) {
            var bits = frame.glyph.toCharArray(), dot = size / 24.0;
            for (var i = 0; i < 576; i++) {
                var value = bits[i / 4].toString().toNumberWithBase(16);
                if (value != null && (value & (8 >> (i % 4))) != 0) {
                    dc.fillRectangle((left + (i % 24) * dot).toNumber(), (top + (i / 24) * dot).toNumber(), dot.toNumber() + 1, dot.toNumber() + 1);
                }
            }
            return;
        }
        dc.setPenWidth(4);
        for (var i = 0; i + 3 < frame.map.size(); i += 2) {
            dc.drawLine((left + frame.map[i] * k).toNumber(), (top + frame.map[i + 1] * k).toNumber(),
                        (left + frame.map[i + 2] * k).toNumber(), (top + frame.map[i + 3] * k).toNumber());
        }
    }
}
