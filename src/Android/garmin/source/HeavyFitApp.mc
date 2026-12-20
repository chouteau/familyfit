import Toybox.Communications;
import Toybox.Attention;
import Toybox.Application;
import Toybox.Graphics;
import Toybox.Lang;
import Toybox.Sensor;
import Toybox.System;
import Toybox.Time;
import Toybox.Timer;
import Toybox.WatchUi;

class HeavyFitApp extends Application.AppBase {
    function initialize() {
        AppBase.initialize();
    }

    function getInitialView() as [WatchUi.Views] or [WatchUi.Views, WatchUi.InputDelegates] {
        var view = new HeavyFitView();
        return [view, new CoachButtons(view.coach)];
    }
}

class HeavyFitView extends WatchUi.View {
    var coach as WristCoach = new WristCoach();
    private var _clock as Timer.Timer = new Timer.Timer();
    private var _timer as Timer.Timer = new Timer.Timer();
    private var _phone as PhoneLink = new PhoneLink();
    private var _motion as WristMotion = new WristMotion();
    private var _trace as MotionTrace = new MotionTrace();
    private var _listening as Boolean = false;
    private var _hr as Number = 0;
    private var _mg as Number = -1;

    function initialize() {
        View.initialize();
    }

    function onShow() as Void {
        _hr = 0;
        _mg = -1;
        _trace = new MotionTrace();
        Sensor.setEnabledSensors([Sensor.SENSOR_HEARTRATE]);
        var maximum = Sensor.getMaxSampleRate();
        if (maximum > 0) {
            var hz = maximum < 25 ? maximum : 25;
            _listening = listen(hz, true);
            if (!_listening) {
                _listening = listen(hz, false);
            }
        }
        Communications.registerForPhoneAppMessages(method(:onPhone));
        _clock.start(method(:refresh), 1000, true);
        _timer.start(method(:onTick), 2000, true);
    }

    function onPhone(message as Communications.PhoneAppMessage) as Void {
        var d = message.data;
        if (d instanceof Dictionary) {
            buzz(coach.receive(d, Time.now().value()));
            WatchUi.requestUpdate();
        }
    }

    function refresh() as Void {
        buzz(coach.tick(Time.now().value()));
        WatchUi.requestUpdate();
    }

    function buzz(code as Number) as Void {
        if (code == 0 || !(Attention has :vibrate)) { return; }
        try {
            if (code == 2) {
                Attention.vibrate([new Attention.VibeProfile(100, 300),
                    new Attention.VibeProfile(0, 180), new Attention.VibeProfile(100, 300)]);
            } else {
                Attention.vibrate([new Attention.VibeProfile(100, code == 1 ? 450 : 160)]);
            }
        } catch (error) {}
    }

    private function listen(hz as Number, withGyro as Boolean) as Boolean {
        try {
            var options = {
                :period => 1,
                :accelerometer => { :enabled => true, :sampleRate => hz }
            };
            if (withGyro) {
                options[:gyroscope] = { :enabled => true, :sampleRate => hz };
            }
            Sensor.registerSensorDataListener(method(:onMotion), options);
            return true;
        } catch (error) {
            // Le cardio reste disponible même si les capteurs de mouvement sont occupés.
            return false;
        }
    }

    function onMotion(data as Sensor.SensorData) as Void {
        var acceleration = data.accelerometerData;
        // A gyroscope-only callback must not discard the accelerometer history.
        // expire() already handles a real interruption of the sensor stream.
        if (acceleration == null) { return; }
        var seconds = Time.now().value();
        var nowMs = System.getTimer();
        var gyro = data.gyroscopeData;
        _motion.add(acceleration.x, acceleration.y, acceleration.z);
        _trace.append([acceleration.x, acceleration.y, acceleration.z],
            gyro == null ? null : [gyro.x, gyro.y, gyro.z], seconds, nowMs);
    }

    function onTick() as Void {
        var rate = Sensor.getInfo().heartRate;
        _hr = rate == null ? 0 : rate;
        _mg = _motion.take();
        _trace.expire(System.getTimer());
        _phone.send(_hr, _mg, _trace, coach);
        WatchUi.requestUpdate();
    }

    function onHide() as Void {
        _timer.stop();
        _clock.stop();
        Communications.registerForPhoneAppMessages(null);
        if (_listening) {
            Sensor.unregisterSensorDataListener();
            _listening = false;
        }
        Sensor.setEnabledSensors([]);
        _motion.take();
    }

    function onUpdate(dc as Graphics.Dc) as Void {
        var centre = dc.getWidth() / 2;
        var h = dc.getHeight();
        var align = Graphics.TEXT_JUSTIFY_CENTER | Graphics.TEXT_JUSTIFY_VCENTER;
        dc.setColor(Graphics.COLOR_ORANGE, Graphics.COLOR_BLACK);
        dc.clear();
        var mode = coach.mode;
        if (!mode.equals("idle")) {
            var rest = mode.equals("rest");
            var reps = mode.equals("reps") || mode.equals("check");
            var now = Time.now().value();
            var title = rest ? (now >= coach.until ? "REPRISE" : "REPOS") :
                (mode.equals("check") ? "CORRIGER" : (reps ? "REPS" :
                (mode.equals("pause") ? "PAUSE" : (mode.equals("ready") ? "PRÊT" : "EFFORT"))));
            dc.drawText(centre, h*11/100, Graphics.FONT_XTINY, title, align);
            var label = coach.exercise;
            var width = dc.getWidth() * 82 / 100;
            var font = Graphics.FONT_TINY;
            var length = dc.getTextWidthInPixels(label, font);
            if (length <= width) {
                dc.drawText(centre, h*24/100, font, label, align);
            } else {
                // Scroll long labels without splitting accented characters.
                var overflow = length - width;
                var steps = (overflow + 19) / 20;
                var frame = (now - coach.namedAt) % (steps + 4);
                var shift = frame < 2 ? 0 : (frame-1) * 20;
                if (shift > overflow) { shift = overflow; }
                dc.setClip(centre-width/2, 0, width, h);
                dc.drawText(centre-width/2-shift, h*24/100, font, label,
                    Graphics.TEXT_JUSTIFY_LEFT | Graphics.TEXT_JUSTIFY_VCENTER);
                dc.clearClip();
            }
            dc.setColor(Graphics.COLOR_WHITE, Graphics.COLOR_BLACK);
            var value = rest || mode.equals("time") ? coach.clock(now) :
                (coach.count >= 0 ? coach.count.toString() : "--");
            dc.drawText(centre, h*43/100, Graphics.FONT_NUMBER_MILD, value, align);
            var hint = mode.equals("check") ? "UP +   DOWN -" :
                (coach.control == 0 ? "Téléphone" :
                (mode.equals("pause") ? "START : reprendre" :
                (rest || mode.equals("ready") ? "START : démarrer" : "START : pause")));
            if (coach.request(now) != 0 || coach.revision > coach.ack) { hint = "Envoi..."; }
            dc.drawText(centre, h*62/100, Graphics.FONT_XTINY, hint, align);
            dc.setColor(Graphics.COLOR_ORANGE, Graphics.COLOR_BLACK);
            dc.drawText(centre, h*75/100, Graphics.FONT_SMALL,
                (_hr > 0 ? _hr.toString() : "--") + " bpm", align);
            if (reps && coach.until == 0 && !mode.equals("check")) {
                dc.drawText(centre, h*88/100, Graphics.FONT_XTINY, "UP +  DOWN -", align);
            }
            if (reps && coach.until > 0) {
                dc.drawText(centre, h*88/100, Graphics.FONT_XTINY, coach.clock(now), align);
            }
            return;
        }
        dc.drawText(centre, h * 11 / 100, Graphics.FONT_XTINY, "HeavyFit 2.16", align);
        dc.setColor(Graphics.COLOR_WHITE, Graphics.COLOR_BLACK);
        dc.drawText(centre, h * 23 / 100, Graphics.FONT_XTINY, "Cardio (bpm)", align);
        dc.drawText(centre, h * 39 / 100, Graphics.FONT_NUMBER_MILD,
            _hr > 0 ? _hr.toString() : "--", align);
        dc.drawText(centre, h * 56 / 100, Graphics.FONT_XTINY, "Poignet (mg)", align);
        dc.drawText(centre, h * 72 / 100, Graphics.FONT_NUMBER_MILD,
            _mg >= 0 ? _mg.toString() : "--", align);
        dc.setColor(Graphics.COLOR_ORANGE, Graphics.COLOR_BLACK);
        dc.drawText(centre, h * 89 / 100, Graphics.FONT_XTINY, _phone.status, align);
    }
}
