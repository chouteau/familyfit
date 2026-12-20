import Toybox.Lang;
import Toybox.Test;

(:test)
function coachTransitions(logger as Test.Logger) as Boolean {
    var c = new WristCoach();
    var d = {"id"=>1,"mode"=>"reps","sent"=>100,"count"=>8,"until"=>130,"rev"=>0,"adj"=>0};
    Test.assertEqual(1, c.receive(d,100));
    Test.assertEqual(0, c.receive(d,101));
    Test.assert(c.adjust(1));
    Test.assert(c.adjust(1));
    Test.assert(c.adjust(-1));
    Test.assertEqual(9,c.count);
    c.receive(d,102);
    Test.assertEqual(9,c.count);
    d["rev"]=3;
    d["adj"]=1;
    d["count"]=9;
    c.receive(d,103);
    Test.assert(c.edit() == null);
    Test.assertEqual(9,c.count);
    d["mode"]="rest";
    d["until"]=109;
    c.receive(d,104);
    Test.assert(!c.adjust(1));
    Test.assertEqual("0:05",c.clock(104));
    d["until"]=111;
    d["sent"]=106;
    c.receive(d,106);
    Test.assertEqual(0,c.tick(109));
    Test.assertEqual(2,c.tick(111));
    Test.assertEqual(0,c.tick(112));
    d["mode"]="ready";
    d["until"]=0;
    Test.assertEqual(0,c.receive(d,113));
    return true;
}

(:test)
function lostPhone(logger as Test.Logger) as Boolean {
    var c = new WristCoach();
    var d = {"id"=>1,"mode"=>"time","sent"=>100,"count"=>-1,"until"=>105,"rev"=>0,"adj"=>0};
    Test.assertEqual(1,c.receive(d,100));
    Test.assertEqual(3,c.tick(105));
    Test.assertEqual(0,c.tick(106));
    Test.assertEqual(0,c.tick(115));
    Test.assertEqual("idle",c.mode);
    Test.assertEqual(0,c.receive(d,116));
    Test.assertEqual("idle",c.mode);
    return true;
}

(:test)
function wristRemote(logger as Test.Logger) as Boolean {
    var c = new WristCoach();
    var d = {"id"=>1,"mode"=>"ready","sent"=>100,"count"=>-1,"until"=>0,
        "rev"=>0,"adj"=>0,"name"=>"Développé couché","key"=>34};
    c.receive(d,100);
    Test.assertEqual("Développé couché", c.exercise);
    Test.assert(c.press(101));
    Test.assert(!c.press(102));
    Test.assertEqual(34,c.request(102));
    d["mode"]="reps";
    d["key"]=35;
    Test.assertEqual(1,c.receive(d,103));
    Test.assertEqual(0,c.request(103));
    Test.assert(c.press(104));
    Test.assertEqual(35,c.request(104));
    d["mode"]="pause";
    d["key"]=36;
    c.receive(d,105);
    Test.assert(c.press(106));
    Test.assertEqual(36,c.request(107));
    Test.assertEqual(0,c.request(112));
    Test.assert(!c.press(113));
    return true;
}
