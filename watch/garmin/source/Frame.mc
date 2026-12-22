import Toybox.Lang;
import Toybox.Time;

//! One message from the phone. Same rules as receiver.js, with times in whole seconds.
class Frame {
    var id as String = "";
    var n as Number = 0;
    var at as Number = 0;
    var end as Boolean = false;
    var test as Boolean = false;
    var buzz as Boolean = false;
    var title as String = "";
    var arrow as String = "";
    var detail as String = "";
    var info as String = "";
    var lang as String = "";
    var glyph as String = "";
    var map as Array = [];

    function initialize() {}

    function until() as Number { return at + (test ? 20 : 90); }
    function fresh() as Boolean { return Time.now().value() < until(); }

    private static function text(data as Dictionary, key as String) as String {
        var value = data[key];
        return value instanceof String ? value : "";
    }

    static function read(previous as Frame?, raw as Object?) as Frame? {
        if (!(raw instanceof Dictionary)) { return null; }
        var data = raw as Dictionary;
        var version = data["v"], number = data["n"], time = data["at"];
        if (!(version instanceof Number) || version != 1 || !(number instanceof Number) || number < 1 || !(time instanceof Number)) { return null; }
        var f = new Frame();
        f.id = text(data, "id");
        f.n = number;
        f.at = time;
        f.end = data["end"] == true;
        f.test = data["test"] == true;
        f.buzz = data["buzz"] == true;
        f.title = text(data, "title");
        f.arrow = text(data, "arrow");
        f.detail = text(data, "detail");
        f.lang = text(data, "lang");
        f.info = text(data, "info");
        f.glyph = text(data, "glyph");
        if (f.glyph.length() != 144) { f.glyph = ""; }
        var points = data["map"];
        if (points instanceof Array && points.size() <= 84 && points.size() % 2 == 0) { f.map = points; }
        var now = Time.now().value();
        if (f.id.length() == 0 || f.at > now + 10 || f.until() <= now) { return null; }
        if (previous != null) {
            if (f.at < previous.at) { return null; }
            var same = f.id.equals(previous.id);
            if (same && (f.n <= previous.n || previous.end)) { return null; }
            if (!same && f.end) { return null; }
            if (f.test && !previous.test && !previous.end && previous.fresh()) { return null; }
        }
        return f;
    }

    //! The distance gets its own line: "Belok kanan · 150 m" becomes 150 m, then the rest.
    function words() as Array<String> {
        var cut = title.find(" · ");
        if (cut != null) {
            var far = title.substring(cut + 3, title.length()) as String;
            var first = far.length() > 0 ? far.substring(0, 1) as String : "";
            if (first.length() > 0 && first.toNumber() != null) {
                var action = title.substring(0, cut) as String;
                return [far, action + (detail.length() > 0 ? " · " + detail : "")];
            }
        }
        return [title, detail];
    }
}
