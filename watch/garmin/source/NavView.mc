import Toybox.Application;
import Toybox.Graphics;
import Toybox.Lang;
import Toybox.WatchUi;

class NavView extends WatchUi.View {
    function initialize() { View.initialize(); }

    private function write(dc as Dc, text as String, top as Float, tall as Float, fonts as Array, color as Number) as Void {
        var w = dc.getWidth(), h = dc.getHeight();
        var area = new WatchUi.TextArea({
            :text => text, :color => color, :font => fonts,
            :locX => WatchUi.LAYOUT_HALIGN_CENTER, :locY => (h * top).toNumber(),
            :width => (w * 0.76).toNumber(), :height => (h * tall).toNumber(),
            :justification => Graphics.TEXT_JUSTIFY_CENTER | Graphics.TEXT_JUSTIFY_VCENTER
        });
        area.draw(dc);
    }

    function onUpdate(dc as Dc) as Void {
        dc.setColor(Graphics.COLOR_WHITE, Graphics.COLOR_BLACK);
        dc.clear();
        var app = Application.getApp() as NavApp, frame = app.current();
        var small = [Graphics.FONT_TINY, Graphics.FONT_XTINY];
        if (frame == null) {
            write(dc, app.idle(), 0.35, 0.3, [Graphics.FONT_MEDIUM, Graphics.FONT_SMALL], Graphics.COLOR_WHITE);
            return;
        }
        var size = (dc.getHeight() * 0.28).toNumber();
        dc.setColor(0x55FFAA, Graphics.COLOR_TRANSPARENT);
        Turn.draw(dc, frame, (dc.getWidth() - size) / 2, (dc.getHeight() * 0.09).toNumber(), size);
        var words = frame.words();
        write(dc, words[0], 0.39, 0.18, [Graphics.FONT_LARGE, Graphics.FONT_MEDIUM, Graphics.FONT_SMALL], Graphics.COLOR_WHITE);
        write(dc, words[1], 0.57, 0.22, small, Graphics.COLOR_LT_GRAY);
        write(dc, frame.test ? app.say("SIMULATION", "SIMULASI") : frame.info, 0.79, 0.13, [Graphics.FONT_XTINY], 0x55FFAA);
    }
}
