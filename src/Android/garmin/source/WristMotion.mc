import Toybox.Lang;
import Toybox.Math;

// Les axes sont en milli-g. Conserver uniquement la somme et le nombre de mesures.
class WristMotion {
    private var _sum as Float = 0.0;
    private var _count as Number = 0;

    function add(xs as Array<Number>, ys as Array<Number>, zs as Array<Number>) as Void {
        var n = xs.size();
        if (ys.size() != n || zs.size() != n) {
            return;
        }
        for (var i = 0; i < n; i++) {
            var x = xs[i].toFloat();
            var y = ys[i].toFloat();
            var z = zs[i].toFloat();
            var norm = Math.sqrt(x*x + y*y + z*z).toFloat();
            _sum += (norm - 1000.0).abs();
        }
        _count += n;
    }

    function take() as Number {
        var mg = _count == 0 ? -1 : Math.round(_sum / _count).toNumber();
        _sum = 0.0;
        _count = 0;
        return mg;
    }
}
