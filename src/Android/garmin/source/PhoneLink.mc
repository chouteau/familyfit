import Toybox.Communications;
import Toybox.Lang;
import Toybox.Time;

class PhoneLink extends Communications.ConnectionListener {
    var status as String = "Démarrage";
    private var _pending as Boolean = false;

    function initialize() {
        ConnectionListener.initialize();
    }

    function send(hr as Number, mg as Number, trace as MotionTrace, coach as WristCoach) as Void {
        // Une seule requête en vol. Ne jamais rejouer une mesure en retard.
        if (_pending) {
            status = "En attente";
            return;
        }
        _pending = true;
        try {
            var payload = {
                "v" => 1,
                "ts" => Time.now().value(),
                "hr" => hr,
                "mg" => mg,
                "xyz" => trace.xyz,
                "seq" => trace.sequence,
                "end" => trace.endTime
            };
            payload["coach"] = coach.mode;
            var command = coach.request(Time.now().value());
            if (command > 0) { payload["key"] = command; }
            var edit = coach.edit();
            if (edit != null) { payload["edit"] = edit; }
            Communications.transmit(payload, {}, self);
        } catch (error) {
            onError();
        }
    }

    function onComplete() as Void {
        _pending = false;
        status = "Diffusion";
    }

    function onError() as Void {
        _pending = false;
        status = "Envoi échoué";
    }
}
