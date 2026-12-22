import Toybox.Application;
import Toybox.Attention;
import Toybox.Communications;
import Toybox.Lang;
import Toybox.System;
import Toybox.Timer;
import Toybox.WatchUi;

class NavApp extends Application.AppBase {
    private var _frame as Frame?;
    private var _lang as String = "";
    private var _clock as Timer.Timer?;

    function initialize() { AppBase.initialize(); }

    function onStart(state as Dictionary?) as Void {
        Communications.registerForPhoneAppMessages(method(:onPhone));
        _clock = new Timer.Timer();
        _clock.start(method(:onTick), 1000, true);
    }

    function onStop(state as Dictionary?) as Void {
        if (_clock != null) { _clock.stop(); }
    }

    function getInitialView() as [Views] or [Views, InputDelegates] { return [new NavView()]; }

    //! Null while there is nothing valid to show.
    function current() as Frame? {
        var f = _frame;
        return f != null && !f.end && f.fresh() ? f : null;
    }

    function idle() as String { return _frame != null && _frame.end ? say("Finished", "Selesai") : say("Waiting for phone", "Menunggu HP"); }

    //! The language of the phone app once it is known, before that the language of the watch. English is the fallback.
    function say(en as String, id as String) as String {
        if (_lang.length() > 0) { return _lang.equals("id") ? id : en; }
        return System has :LANGUAGE_IND && System.getDeviceSettings().systemLanguage == System.LANGUAGE_IND ? id : en;
    }

    function onPhone(msg as Communications.PhoneAppMessage) as Void {
        var next = Frame.read(_frame, msg.data);
        if (next == null) { return; }
        _frame = next;
        if (next.lang.length() > 0) { _lang = next.lang; }
        if (next.buzz && !next.end && Attention has :vibrate) {
            Attention.vibrate([new Attention.VibeProfile(75, 300)]);
        }
        if (!next.end && Attention has :backlight) {
            // Some screens refuse the light for a while to protect themselves.
            try { Attention.backlight(true); } catch (e) {}
        }
        WatchUi.requestUpdate();
    }

    function onTick() as Void { WatchUi.requestUpdate(); }
}
