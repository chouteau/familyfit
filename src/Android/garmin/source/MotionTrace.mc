import Toybox.Lang;
import Toybox.Math;

// Une seconde de capteurs donne 5 groupes [ax, ay, az, gx, gy, gz].
// Les deux dernières secondes se recouvrent d'un envoi au suivant.
class MotionTrace {
    const HZ = 5;
    const WIDTH = 6;
    const HISTORY_SECONDS = 4;

    var xyz as Array<Number> = [];
    var sequence as Number = 0;
    var endTime as Number = 0;
    private var _lastMs as Number = 0;

    function clear() as Void {
        xyz = [];
        endTime = 0;
    }

    // L'horloge Unix ne distingue pas un décalage de quelques ms d'une
    // seconde manquante. Mesurer l'intervalle avec l'horloge monotone.
    function expire(nowMs as Number) as Void {
        if (endTime != 0 && nowMs - _lastMs > 1500) {
            clear();
        }
    }

    function append(accel as Array<Array<Number>>, gyro as Array<Array<Float>>?,
                    seconds as Number, nowMs as Number) as Void {
        if (!valid(accel)) {
            clear();
            return;
        }
        expire(nowMs);
        if (seconds < endTime || seconds - endTime > 2) {
            clear();
        }
        // Ne pas modifier le tableau d'un envoi encore en cours.
        var skip = xyz.size() == HISTORY_SECONDS * HZ * WIDTH ? HZ * WIDTH : 0;
        var next = xyz.slice(skip, null) as Array<Number>;
        if (gyro != null && !valid(gyro)) {
            gyro = null;
        }
        for (var block = 0; block < HZ; block++) {
            for (var axis = 0; axis < 3; axis++) {
                next.add(mean(accel[axis], block));
            }
            for (var axis = 0; axis < 3; axis++) {
                next.add(gyro == null ? 0 : mean(gyro[axis], block));
            }
        }
        xyz = next;
        sequence += HZ;
        endTime = seconds;
        _lastMs = nowMs;
    }

    private function valid(axes as Array<Array<Number>> or Array<Array<Float>>) as Boolean {
        return axes.size() == 3 && axes[0].size() >= HZ &&
            axes[0].size() == axes[1].size() && axes[0].size() == axes[2].size();
    }

    // La fēnix fournit normalement 25 valeurs par axe. Conserver les
    // 5 tranches de 200 ms même si le nombre d'échantillons fluctue.
    private function mean(axis as Array<Number> or Array<Float>, block as Number) as Number {
        var start = block * axis.size() / HZ;
        var stop = (block + 1) * axis.size() / HZ;
        var sum = 0.0;
        for (var i = start; i < stop; i++) {
            sum += axis[i];
        }
        return Math.round(sum / (stop - start)).toNumber();
    }
}
