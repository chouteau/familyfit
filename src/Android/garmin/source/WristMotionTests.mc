import Toybox.Lang;
import Toybox.Test;

(:test)
function distinguishesRestFromMissingData(logger as Test.Logger) as Boolean {
    var motion = new WristMotion();
    motion.add([0, -1000, 600], [0, 0, 800], [1000, 0, 0]);
    Test.assertEqual(0, motion.take());
    Test.assertEqual(-1, motion.take());
    return true;
}

(:test)
function averagesAbsoluteDeviationAcrossBatches(logger as Test.Logger) as Boolean {
    var motion = new WristMotion();
    motion.add([0, 0], [0, 0], [800, 1100]);
    motion.add([1000], [0], [0]);
    Test.assertEqual(100, motion.take());
    return true;
}
