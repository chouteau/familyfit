import Toybox.Attention;
import Toybox.Lang;
import Toybox.Time;
import Toybox.WatchUi;

class WristCoach {
    var mode as String = "idle";
    var until as Number = 0;
    var id as Number = 0;
    var count as Number = -1;
    var revision as Number = 0;
    var offset as Number = 0;
    var ack as Number = 0;
    var last as Number = 0;
    var alerted as Boolean = false;
    var exercise as String = "";
    var namedAt as Number = 0;
    var control as Number = 0;
    var pendingUntil as Number = 0;

    function press(now as Number) as Boolean {
        if (control <= 0 || mode.equals("idle") || mode.equals("check") ||
            now - last > 8 || pendingUntil > now) { return false; }
        pendingUntil = now + 6;
        return true;
    }

    function request(now as Number) as Number {
        return pendingUntil > now && !mode.equals("idle") ? control : 0;
    }

    function receive(d as Dictionary, now as Number) as Number {
        if (!(d["sent"] instanceof Number) || !(d["mode"] instanceof String) ||
            !(d["id"] instanceof Number) || !(d["count"] instanceof Number) ||
            !(d["until"] instanceof Number) || !(d["rev"] instanceof Number) ||
            !(d["adj"] instanceof Number)) { return 0; }
        var sent = d["sent"] as Number;
        if (sent < last || sent < now-8 || sent > now+3) { return 0; }
        var next = d["mode"] as String;
        var changed = id != d["id"];
        var start = (next.equals("reps") || next.equals("time")) &&
                    (changed || !mode.equals(next));
        var resume = mode.equals("rest") && next.equals("ready") && !alerted;
        if (changed || !mode.equals(next) || until != d["until"]) { alerted = false; }
        var name = d["name"] instanceof String ? d["name"] as String : "";
        if (changed || !exercise.equals(name)) { namedAt = now; }
        exercise = name;
        var key = d["key"] instanceof Number ? d["key"] as Number : 0;
        if (control != key || changed || !mode.equals(next)) { pendingUntil = 0; }
        control = key;
        last = sent;
        mode = next;
        id = d["id"] as Number;
        until = d["until"] as Number;
        ack = d["rev"] as Number;
        var applied = d["adj"] as Number;
        if (changed || ack >= revision) {
            revision = ack;
            offset = applied;
        }
        count = d["count"] as Number;
        if (revision > ack) {
            count = clamp((count < 0 ? 0 : count) + offset - applied);
        }
        return start ? 1 : (resume ? 2 : 0);
    }

    function tick(now as Number) as Number {
        if (now - last > 12) { mode = "idle"; return 0; }
        if (!alerted && until > 0 && now >= until) {
            alerted = true;
            return mode.equals("rest") ? 2 : 3;
        }
        return 0;
    }

    function clamp(n as Number) as Number {
        return n < 0 ? 0 : (n > 999 ? 999 : n);
    }

    function adjust(step as Number) as Boolean {
        if (!(mode.equals("reps") || mode.equals("check"))) { return false; }
        var before = count < 0 ? 0 : count;
        var after = clamp(before + step);
        if (before != after && offset + step >= -999 && offset + step <= 999) {
            offset += step;
            revision++;
            count = after;
        }
        return true;
    }

    function edit() as Array<Number>? {
        if (revision <= ack || mode.equals("idle")) { return null; }
        return [id, revision, offset];
    }

    function clock(now as Number) as String {
        var left = until > now ? until - now : 0;
        return (left / 60).toString() + ":" + (left % 60).format("%02d");
    }
}

class CoachButtons extends WatchUi.BehaviorDelegate {
    var coach as WristCoach;
    function initialize(state as WristCoach) {
        BehaviorDelegate.initialize();
        coach = state;
    }
    function onKey(event as WatchUi.KeyEvent) as Boolean {
        var key = event.getKey();
        if (key == WatchUi.KEY_ENTER) {
            coach.press(Time.now().value());
            WatchUi.requestUpdate();
            return true;
        }
        if (key == WatchUi.KEY_UP || key == WatchUi.KEY_DOWN) {
            if (coach.adjust(key == WatchUi.KEY_UP ? 1 : -1)) {
                WatchUi.requestUpdate();
                return true;
            }
        }
        return BehaviorDelegate.onKey(event);
    }
}
