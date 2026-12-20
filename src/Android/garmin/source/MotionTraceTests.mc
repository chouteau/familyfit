import Toybox.Lang;
import Toybox.Test;

(:test)
function signedAveragesInSensorOrder(logger as Test.Logger) as Boolean {
    var trace = new MotionTrace();
    var x = [] as Array<Number>;
    var y = [] as Array<Number>;
    var z = [] as Array<Number>;
    var gx = [] as Array<Float>;
    var gy = [] as Array<Float>;
    var gz = [] as Array<Float>;
    for (var i = 0; i < 25; i++) {
        x.add(i - 10);
        y.add(-i);
        z.add(1000);
        gx.add(i + 0.2);
        gy.add(-i - 0.8);
        gz.add(-8.0);
    }
    trace.append([x, y, z], [gx, gy, gz], 42, 1000);
    Test.assertEqual(42, trace.endTime);
    Test.assertEqual(5, trace.sequence);
    Test.assertEqual(30, trace.xyz.size());
    for (var n = 0; n < 5; n++) {
        var mid = n * 5 + 2;
        Test.assertEqual(mid - 10, trace.xyz[n * 6]);
        Test.assertEqual(-mid, trace.xyz[n * 6 + 1]);
        Test.assertEqual(1000, trace.xyz[n * 6 + 2]);
        Test.assertEqual(mid, trace.xyz[n * 6 + 3]);
        Test.assertEqual(-mid - 1, trace.xyz[n * 6 + 4]);
        Test.assertEqual(-8, trace.xyz[n * 6 + 5]);
    }
    return true;
}

(:test)
function rollingTraceWithoutGyroscope(logger as Test.Logger) as Boolean {
    var trace = new MotionTrace();
    for (var second = 1; second <= 5; second++) {
        var axis = [second, second, second, second, second];
        var previous = trace.xyz;
        trace.append([axis, axis, axis], null, 100 + second, 1000 * second);
        Test.assertEqual(30 * (second - 1), previous.size());
    }
    Test.assertEqual(25, trace.sequence);
    Test.assertEqual(105, trace.endTime);
    Test.assertEqual(120, trace.xyz.size());
    Test.assertEqual(2, trace.xyz[0]);
    Test.assertEqual(5, trace.xyz[116]);
    Test.assertEqual(0, trace.xyz[117]);
    Test.assertEqual(0, trace.xyz[118]);
    Test.assertEqual(0, trace.xyz[119]);
    return true;
}

(:test)
function discardsTraceAcrossSensorGaps(logger as Test.Logger) as Boolean {
    var trace = new MotionTrace();
    var axis = [1, 2, 3, 4, 5];
    trace.append([axis, axis, axis], null, 100, 1000);
    trace.append([axis, axis, axis], null, 102, 3000);
    Test.assertEqual(30, trace.xyz.size());
    Test.assertEqual(10, trace.sequence);
    trace.expire(4100);
    Test.assertEqual(30, trace.xyz.size());
    trace.expire(5000);
    Test.assertEqual(0, trace.xyz.size());
    Test.assertEqual(0, trace.endTime);
    trace.append([axis, axis, axis], null, 105, 6000);
    trace.append([axis, [1, 2], axis], null, 106, 7000);
    Test.assertEqual(0, trace.xyz.size());
    Test.assertEqual(15, trace.sequence);
    return true;
}
