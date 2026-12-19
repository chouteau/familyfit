package com.example.triduofit.gym

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.triduofit.ui.components.solve2BoneIK
import kotlin.math.*

@Composable
internal fun Movement(machine: Machine, elapsed: Long, modifier: Modifier) {
    Canvas(modifier.semantics { contentDescription = "Mouvement · " + machine.name }) {
        val scale = size.minDimension / 120f
        val id = machine.id
        val period = when (id) { "bike" -> 1100; "ell" -> 1600; "rower" -> 3200; else -> 4000 }
        val angle = 2f * PI.toFloat() * (elapsed % period) / period
        val t = (1f - cos(angle)) / 2f
        val steel = Color(0xff798490)
        val skin = Color(0xffffd6ae)
        val suit = Color(0xfff0f3f5)
        val shadow = Color(0xff8493a4)
        withTransform({
            translate(center.x - 60 * scale, center.y - 60 * scale)
            scale(scale, scale, Offset.Zero)
        }) {
            fun line(a: Offset, b: Offset, color: Color = steel, width: Float = 3f) =
                drawLine(color, a, b, width, StrokeCap.Round)
            fun limb(a: Offset, b: Offset, upper: Float, lower: Float, bend: Boolean, c: Color, d: Color, width: Float) {
                val joint = solve2BoneIK(a, b, upper, lower, bend)
                line(a, joint, c, width)
                line(joint, b, d, width * .83f)
            }
            fun body(hip: Offset, shoulder: Offset, profile: Boolean = true) {
                line(hip, shoulder, Ember, 14f)
                line(hip, hip + (shoulder - hip) * .15f, suit, 13f)
                val head = shoulder + (shoulder - hip) * .39f
                line(shoulder, head, skin, 5f)
                drawCircle(skin, 6.5f, head)
                drawCircle(Color(0xff653e30), 5.7f, head + Offset(-1f,-2.5f))
                if (profile) drawCircle(skin, 4.5f, head + Offset(2.4f,1f))
            }
            line(Offset(10f,110f), Offset(110f,110f), Color(0xff48515a), 1.4f)
            if (id in listOf("pull","dpull","shoulder","rear","pec","chin","dip","tri")) {
                val raised = id == "chin" || id == "dip"
                val hip = Offset(60f, if (raised) 70f - 15*t else 76f)
                val neck = hip - Offset(0f,28f)
                if (!raised) {
                    line(Offset(46f,83f), Offset(74f,83f), steel, 5f)
                    line(Offset(60f,83f), Offset(60f,109f))
                }
                if (id == "chin" || id == "pull") line(Offset(22f,12f), Offset(98f,12f))
                for (s in listOf(-1f,1f)) {
                    val foot = Offset(60f+13*s,hip.y+29f)
                    line(hip + Offset(5*s,0f), foot, suit, 8f)
                    line(foot,foot + Offset(5*s,0f),Ember,4f)
                    val shoulder = neck + Offset(10*s,0f)
                    line(neck, shoulder, Ember, 11f)
                    val hand = when (id) {
                        "chin" -> Offset(60f+23*s,12f)
                        "dip" -> Offset(60f+18*s,63f)
                        "tri" -> Offset(60f+17*s,56f+22*t)
                        "shoulder" -> Offset(60f+(25-9*t)*s,40f-24*t)
                        "rear","pec" -> Offset(60f+(4+39*(if (id=="pec") 1-t else t))*s,neck.y+1)
                        else -> Offset(60f+25*s,17f+29*t)
                    }
                    if (id == "pull") line(Offset(60f,12f),Offset(60f,hand.y))
                    if (id == "pull" || id=="dpull") line(Offset(60f,hand.y),hand)
                    if (id in listOf("rear","pec")) {
                        val elbow = Offset(60f+(14+abs(hand.x-60)*.48f)*s,neck.y+4)
                        line(shoulder,elbow,Ember,7f)
                        line(elbow,hand,skin,6f)
                    } else limb(shoulder,hand,17f,17f,s>0,Ember,skin,7f)
                    line(hand - Offset(3f,0f),hand + Offset(3f,0f),steel,3f)
                }
                body(hip,neck,false)
                return@withTransform
            }
            if (id == "bridge") {
                val hip = Offset(53f,99f-19*t)
                line(Offset(12f,108f), Offset(108f,108f),Ember)
                body(hip,Offset(24f,99f))
                limb(hip,Offset(90f,103f),26f,26f,false,suit,suit,9f)
                line(Offset(25f,99f),Offset(56f,104f),skin,5f)
                return@withTransform
            }
            val hip = when (id) {
                "bike" -> Offset(43f,57f)
                "ell" -> Offset(49f,54f+2*sin(2*angle))
                "squat" -> Offset(55f-17*t,55f+24*t)
                "press" -> Offset(44f-21*t,78f)
                "rower" -> Offset(57f-31*t,85f)
                else -> Offset(42f,75f)
            }
            val lean = when (id) {
                "bike" -> .46f
                "squat" -> .08f+.56f*t
                "rower" -> .36f-.58f*t
                "back" -> .62f*(1-t)
                "abs","ab2" -> .13f+.63f*t
                "press" -> -.25f
                else -> .04f
            }
            val shoulder = hip + Offset(30*sin(lean),-30*cos(lean))
            val hand = when (id) {
                "bike" -> Offset(88f,42f)
                "ell" -> Offset(83f+9*cos(angle),39f)
                "rower" -> shoulder + Offset(32f-24*t,9f+6*t)
                "row","drow" -> Offset(76f-23*t,55f)
                "squat" -> shoulder + Offset(32f,3f)
                "abs","ab2","back" -> shoulder+Offset(4f,7f)
                else -> hip+Offset(12f,-2f)
            }
            when (id) {
                "bike" -> {
                    drawCircle(steel,22f,Offset(78f,84f),style=Stroke(4f))
                    line(Offset(42f,63f),Offset(58f,87f))
                    line(Offset(58f,87f),Offset(87f,61f))
                    line(Offset(87f,87f),hand)
                    line(Offset(34f,63f),Offset(51f,63f),steel,5f)
                    line(Offset(58f,87f),Offset(46f,108f))
                }
                "ell" -> line(Offset(53f,108f),Offset(90f,85f))
                "rower","row","drow" -> {
                    line(Offset(13f,94f),Offset(102f,94f))
                    line(hand,Offset(102f,64f),steel,1.5f)
                    line(Offset(102f,64f),Offset(102f,94f))
                }
                "press" -> {
                    line(Offset(12f,86f),Offset(96f,86f))
                    line(Offset(79f,65f),Offset(79f,83f),steel,5f)
                }
                else -> {
                    line(Offset(20f,83f),Offset(52f,83f),steel,6f)
                    line(Offset(35f,83f),Offset(35f,108f))
                }
            }
            for (far in listOf(true,false)) {
                val a = angle + if (far) PI.toFloat() else 0f
                val foot = when (id) {
                    "bike" -> Offset(58f+13*cos(a),87f+13*sin(a))
                    "ell" -> Offset(58f+18*cos(a),96f+5*sin(a))
                    "press" -> Offset(75f,77f)
                    "rower" -> Offset(80f,84f)
                    "curl" -> Offset(67f+25*cos(t*1.94f),75f+25*sin(t*1.94f))
                    "squat" -> Offset(56f,104f)
                    else -> Offset(69f,102f)
                }
                if (id=="bike") line(Offset(58f,87f),foot)
                if (id=="ell") line(foot,Offset(83f+9*cos(a),39f))
                if (far) body(hip,shoulder)
                val color = if (far) shadow else suit
                limb(hip,foot,25f,25f,false,color,color,9f)
                line(foot-Offset(2f,0f),foot+Offset(8f,1f),if (far) steel else Ember,5f)
                if (id=="curl") drawCircle(steel,4f,foot)
            }
            limb(shoulder,hand,17f,17f,true,Ember,skin,7f)
            drawCircle(skin,3.5f,hand)
        }
    }
}
