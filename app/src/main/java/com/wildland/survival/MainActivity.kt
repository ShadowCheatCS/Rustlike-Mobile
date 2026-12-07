package com.wildland.survival

import android.app.Activity
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import kotlin.math.*
import kotlin.random.Random

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN)
        setContentView(SurvivalView(this))
    }
}

private data class ResourceNode(val x: Float, val y: Float, val kind: Int, var amount: Int = 4)

private class SurvivalView(context: android.content.Context) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val nodes = mutableListOf<ResourceNode>()
    private var px = 1200f
    private var py = 1200f
    private var wood = 0
    private var stone = 0
    private var health = 100
    private var hunger = 100f
    private var thirst = 100f
    private var food = 0
    private var gameTime = 0f
    private var survivalTick = 0f
    private var built = 0
    private var moveX = 0f
    private var moveY = 0f
    private var last = System.currentTimeMillis()
    private var message = "Find trees and rocks. Gather resources!"
    private var messageUntil = 0L
    private val world = 2400f
    private var downX = 0f
    private var downY = 0f
    private var pointer = -1

    init {
        val r = Random(23)
        repeat(95) {
            var x = r.nextFloat() * world
            var y = r.nextFloat() * world
            if (hypot(x - px, y - py) < 150f) x += 260f
            nodes.add(ResourceNode(x, y, if (r.nextInt(100) < 65) 0 else 1))
        }
        isFocusable = true
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat()
        val h = height.toFloat()
        val now = System.currentTimeMillis()
        val dt = ((now - last).coerceAtMost(50L)) / 1000f
        last = now
        gameTime += dt
        survivalTick += dt
        if (survivalTick >= 2f) { survivalTick = 0f; hunger = (hunger - 0.6f).coerceAtLeast(0f); thirst = (thirst - 0.9f).coerceAtLeast(0f); if (hunger <= 0f || thirst <= 0f) health = (health - 1).coerceAtLeast(0) }
        px = (px + moveX * 190f * dt).coerceIn(30f, world - 30f)
        py = (py + moveY * 190f * dt).coerceIn(30f, world - 30f)

        val night = (gameTime % 180f) > 122f
        c.drawColor(if (night) Color.rgb(38, 55, 53) else Color.rgb(83, 112, 67))
        val camX = px - w / 2f
        val camY = py - h / 2f
        p.color = Color.argb(35, 20, 35, 15)
        for (i in 0..22) for (j in 0..14) {
            val x = i * 120f - camX % 120f
            val y = j * 120f - camY % 120f
            c.drawCircle(x, y, 2.5f, p)
        }
        nodes.forEach { n ->
            if (n.amount <= 0) return@forEach
            val x = n.x - camX
            val y = n.y - camY
            if (x < -60 || x > w + 60 || y < -60 || y > h + 60) return@forEach
            if (n.kind == 2) { p.color = Color.rgb(48, 104, 49); c.drawCircle(x, y, 15f, p); p.color = Color.RED; c.drawCircle(x - 5, y - 4, 4f, p); c.drawCircle(x + 6, y + 3, 4f, p)
            } else if (n.kind == 0) {
                p.color = Color.rgb(91, 61, 37)
                c.drawRect(x - 5, y + 8, x + 5, y + 29, p)
                p.color = Color.rgb(31, 92, 48)
                c.drawCircle(x, y, 24f, p)
                p.color = Color.rgb(45, 115, 58)
                c.drawCircle(x - 8, y - 7, 15f, p)
            } else {
                p.color = Color.rgb(111, 115, 108)
                c.drawCircle(x, y + 5, 17f, p)
                p.color = Color.rgb(151, 155, 145)
                c.drawCircle(x - 6, y - 3, 8f, p)
            }
        }
        repeat(built) { i ->
            val bx = w * .5f + (i % 3 - 1) * 55f
            val by = h * .5f + 48f + (i / 3) * 45f
            p.color = Color.rgb(128, 83, 48)
            c.drawRect(bx - 20, by - 15, bx + 20, by + 15, p)
            p.color = Color.rgb(87, 57, 35)
            c.drawRect(bx - 20, by - 15, bx + 20, by - 9, p)
        }
        // Player
        p.color = Color.rgb(35, 45, 52)
        c.drawCircle(w / 2f, h / 2f + 8, 15f, p)
        p.color = Color.rgb(218, 183, 142)
        c.drawCircle(w / 2f, h / 2f - 10, 9f, p)

        drawHud(c, w, h, night)
        if (now < messageUntil) {
            p.color = Color.WHITE; p.textSize = 20f; p.textAlign = Paint.Align.CENTER
            c.drawText(message, w / 2f, h * .19f, p)
        }
        postInvalidateOnAnimation()
    }

    private fun drawHud(c: Canvas, w: Float, h: Float, night: Boolean) {
        p.color = Color.argb(190, 15, 20, 18)
        c.drawRoundRect(RectF(18f, 16f, 270f, 100f), 14f, 14f, p)
        p.color = Color.WHITE; p.textAlign = Paint.Align.LEFT; p.textSize = 19f
        c.drawText("♥ $health  W $wood  S $stone", 32f, 43f, p)
        p.textSize = 13f; p.color = Color.YELLOW
        c.drawText("HUNGER " + hunger.toInt() + " WATER " + thirst.toInt() + " FOOD " + food, 32f, 65f, p)
        p.textSize = 13f; p.color = Color.LTGRAY
        p.textSize = 12f; p.color = Color.LTGRAY
        c.drawText("WILDLAND • DAY " + (1 + (gameTime / 180f).toInt()) + if (night) " NIGHT" else " DAY", 32f, 88f, p)
        // Action buttons
        button(c, w - 148f, h - 78f, "GATHER")
        button(c, w - 148f, h - 142f, "CRAFT")
        button(c, w - 148f, h - 206f, "HIT")
        button(c, w - 148f, h - 270f, "EAT")
        // Movement pad
        p.color = Color.argb(75, 255, 255, 255)
        c.drawCircle(92f, h - 92f, 57f, p)
        p.color = Color.argb(140, 230, 230, 220)
        c.drawCircle(92f + moveX * 27f, h - 92f + moveY * 27f, 22f, p)
    }

    private fun button(c: Canvas, x: Float, y: Float, label: String) {
        p.color = Color.argb(190, 20, 27, 24)
        c.drawRoundRect(x, y, x + 122f, y + 50f, 12f, 12f, p)
        p.color = Color.WHITE; p.textSize = 16f; p.textAlign = Paint.Align.CENTER
        c.drawText(label, x + 61f, y + 31f, p)
    }

    private fun notify(text: String) {
        message = text
        messageUntil = System.currentTimeMillis() + 1800
    }

    private fun gather() {
        val target = nodes.filter { it.amount > 0 && hypot(it.x - px, it.y - py) < 95f }
            .minByOrNull { hypot(it.x - px, it.y - py) }
        if (target == null) { notify("Move closer to a tree or rock"); return }
        target.amount--
        if (target.kind == 0) { wood += 2; notify("+2 wood") }
        else if (target.kind == 1) { stone += 2; notify("+2 stone") }
        else { food++; notify("+1 berry") }
    }

    private fun eat() { if (food > 0) { food--; hunger = (hunger + 30f).coerceAtMost(100f); thirst = (thirst + 5f).coerceAtMost(100f); notify("Ate a berry") } else notify("Find berry bushes first") }

    private fun craft() {
        if (wood >= 8 && stone >= 4) {
            wood -= 8; stone -= 4; built++; notify("Shelter foundation placed!")
        } else notify("Need 8 wood and 4 stone to build")
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val x = e.x
        val y = e.y
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                pointer = e.getPointerId(e.actionIndex)
                downX = x; downY = y
                handleTap(x, y)
                updateMove(x, y)
            }
            MotionEvent.ACTION_MOVE -> {
                val idx = (0 until e.pointerCount).firstOrNull { e.getPointerId(it) == pointer }
                if (idx != null) updateMove(e.getX(idx), e.getY(idx))
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                if (e.getPointerId(e.actionIndex) == pointer) {
                    moveX = 0f; moveY = 0f; pointer = -1
                }
            }
        }
        return true
    }

    private fun updateMove(x: Float, y: Float) {
        if (downX < width * .42f && downY > height * .48f) {
            var dx = x - downX; var dy = y - downY
            val len = hypot(dx, dy).coerceAtLeast(1f)
            moveX = (dx / len).coerceIn(-1f, 1f)
            moveY = (dy / len).coerceIn(-1f, 1f)
        }
    }

    private fun handleTap(x: Float, y: Float) {
        val h = height.toFloat()
        if (x > width - 165f) {
            when {
                y > h - 100f -> gather()
                y > h - 165f -> craft()
                y > h - 230f -> { notify("You swing your tool") }
                y > h - 294f -> eat()
            }
        }
    }
}
