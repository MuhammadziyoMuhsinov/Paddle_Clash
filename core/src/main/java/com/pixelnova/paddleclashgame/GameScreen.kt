package com.pixelnova.paddleclashgame

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.Preferences
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.math.Intersector
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.viewport.FitViewport
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin

private const val WORLD_W = 1920f
private const val WORLD_H = 1080f
private val hitSound = Gdx.audio.newSound(Gdx.files.internal("pong_sound.wav"))

class GameScreen(private val game: PongGame) : com.badlogic.gdx.Screen {

    private val cam = OrthographicCamera()
    private val viewport = FitViewport(WORLD_W, WORLD_H, cam)
    private val batch = com.badlogic.gdx.graphics.g2d.SpriteBatch()
    private val prefs: Preferences = Gdx.app.getPreferences("pong_prefs")

    private val bg = game.assets.tex("bg.png")
    private val divider = game.assets.tex("divider.png")
    private val paddleTex = game.assets.tex("paddle.png")
    private val ballTex = game.assets.tex("ball.png")
    private val btnPlay = game.assets.tex("btn_play.png")
    private val btnPause = game.assets.tex("btn_pause.png")
    private val btnRestart = game.assets.tex("btn_restart.png")
    private val btnSoundOn = game.assets.tex("btn_sound_on.png")
    private val btnSoundOff = game.assets.tex("btn_sound_off.png")
    private val hudPanel = game.assets.tex("hud_panel.png")

    private val fontHud = game.assets.fontHud
    private val fontUi = game.assets.fontUi
    private val layout = GlyphLayout()

    // Game state
    private var paused = false
    private var soundOn = prefs.getBoolean("soundOn", true)
    private var mode = GameMode.valueOf(prefs.getString("mode", GameMode.AI.name))

    private var leftScore = 0
    private var rightScore = 0
    private var winningScore = prefs.getInteger("winningScore", 11) // ← from Settings

    // Entities
    private val paddleW = 24f
    private val paddleH = 160f
    private val ballSize = 24f

    private val leftPaddle = RectEntity(96f, WORLD_H / 2f - paddleH / 2f, paddleW, paddleH)
    private val rightPaddle = RectEntity(WORLD_W - 96f - paddleW, WORLD_H / 2f - paddleH / 2f, paddleW, paddleH)
    private val ball = Ball(WORLD_W / 2f - ballSize / 2f, WORLD_H / 2f - ballSize / 2f, ballSize, ballSize)

    private var ballSpeed = 780f
    private var ballMaxSpeed = 1400f
    private var aiSpeed = 900f
    private var paddleSpeed = 1400f

    // Buttons (world coords)
    private val btnSize = 128f
    private val margin = 24f
    private val btnPausePlayRect = Rectangle(margin, WORLD_H - margin - btnSize, btnSize, btnSize)
    private val btnRestartRect = Rectangle(margin + btnSize + 16f, WORLD_H - margin - btnSize, btnSize, btnSize)
    private val btnSoundRect = Rectangle(WORLD_W - margin - btnSize, WORLD_H - margin - btnSize, btnSize, btnSize)

    // "Menu" text button under Pause/Restart
    private val btnMenuRect = Rectangle(margin, WORLD_H - margin - btnSize - 12f - 64f, 160f, 64f)

    // Mode toggle (text button)
    private val modeToggleRect = Rectangle(WORLD_W - margin - btnSize - 160f, WORLD_H - margin - 80f, 140f, 64f)

    // HUD
    private val hudRect = Rectangle(WORLD_W / 2f - 240f, WORLD_H - 140f, 480f, 120f)

    // Touch control (multi-touch)
    private var leftPointer: Int? = null
    private var rightPointer: Int? = null
    private var leftTargetY = leftPaddle.centerY()
    private var rightTargetY = rightPaddle.centerY()

    // Serve direction: -1 -> to left player, +1 -> to right player
    private var serveDir = if (Math.random() < 0.5) -1 else 1

    init {
        resetBall(serveDir)
        Gdx.input.inputProcessor = object : InputAdapter() {

            override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
                val world = viewport.unproject(Vector2(screenX.toFloat(), screenY.toFloat()))
                // Prioritize UI buttons
                when {
                    btnPausePlayRect.contains(world) -> { paused = !paused; return true }
                    btnRestartRect.contains(world) -> { restartMatch(); return true }
                    btnSoundRect.contains(world) -> { soundOn = !soundOn; prefs.putBoolean("soundOn", soundOn).flush(); return true }
                    btnMenuRect.contains(world) -> { game.screen = MainMenuScreen(game); return true }
                    modeToggleRect.contains(world) -> {
                        mode = if (mode == GameMode.AI) GameMode.PVP else GameMode.AI
                        prefs.putString("mode", mode.name).flush()
                        return true
                    }
                }
                // Gameplay touch
                if (world.x < WORLD_W * 0.5f && leftPointer == null) {
                    leftPointer = pointer
                    leftTargetY = world.y
                    leftPaddle.moveCenterYTo(world.y)
                } else if (mode == GameMode.PVP && world.x >= WORLD_W * 0.5f && rightPointer == null) {
                    rightPointer = pointer
                    rightTargetY = world.y
                    rightPaddle.moveCenterYTo(world.y)
                }
                return true
            }

            override fun touchDragged(screenX: Int, screenY: Int, pointer: Int): Boolean {
                val world = viewport.unproject(Vector2(screenX.toFloat(), screenY.toFloat()))
                if (pointer == leftPointer) leftTargetY = world.y
                if (pointer == rightPointer) rightTargetY = world.y
                return true
            }

            override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
                if (pointer == leftPointer) leftPointer = null
                if (pointer == rightPointer) rightPointer = null
                return true
            }
        }
    }

    override fun show() {
        // Refresh settings when returning from Settings screen
        winningScore = prefs.getInteger("winningScore", 11)
        mode = GameMode.valueOf(prefs.getString("mode", GameMode.AI.name))
        soundOn = prefs.getBoolean("soundOn", true)
    }

    override fun render(delta: Float) {
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)

        val dt = min(delta, 1 / 30f) // clamp to avoid jumps when app resumes

        update(dt)

        batch.projectionMatrix = cam.combined
        batch.begin()

        // Background & center divider
        batch.draw(bg, 0f, 0f, WORLD_W, WORLD_H)
        batch.draw(divider, WORLD_W / 2f - divider.width / 2f, 0f)

        // Paddles & ball
        batch.draw(paddleTex, leftPaddle.x, leftPaddle.y, leftPaddle.w, leftPaddle.h)
        batch.draw(paddleTex, rightPaddle.x, rightPaddle.y, rightPaddle.w, rightPaddle.h)
        batch.draw(ballTex, ball.x, ball.y, ball.w, ball.h)

        // HUD panel & score
        batch.draw(hudPanel, hudRect.x, hudRect.y, hudRect.width, hudRect.height)
        val scoreText = "${leftScore} : ${rightScore}"
        layout.setText(fontHud, scoreText)
        fontHud.color = Color.WHITE
        fontHud.draw(batch, scoreText, WORLD_W / 2f - layout.width / 2f, hudRect.y + hudRect.height * 0.68f)

        // Small hint: playing to X
        val toX = "Playing to $winningScore"
        layout.setText(fontUi, toX)
        fontUi.color = Color(1f, 1f, 1f, 0.85f)
        fontUi.draw(batch, toX, WORLD_W/2f - layout.width/2f, hudRect.y + 28f)

        // Buttons (play/pause, restart, sound)
        batch.draw(if (paused) btnPlay else btnPause,
            btnPausePlayRect.x, btnPausePlayRect.y, btnPausePlayRect.width, btnPausePlayRect.height)
        batch.draw(btnRestart, btnRestartRect.x, btnRestartRect.y, btnRestartRect.width, btnRestartRect.height)
        batch.draw(if (soundOn) btnSoundOn else btnSoundOff,
            btnSoundRect.x, btnSoundRect.y, btnSoundRect.width, btnSoundRect.height)

        // "Menu" text button (hud panel + label)
        batch.draw(hudPanel, btnMenuRect.x, btnMenuRect.y, btnMenuRect.width, btnMenuRect.height)
        layout.setText(fontUi, "Menu")
        fontUi.color = Color.WHITE
        fontUi.draw(batch, "Menu",
            btnMenuRect.x + (btnMenuRect.width - layout.width) / 2f,
            btnMenuRect.y + (btnMenuRect.height + layout.height) / 2f)

        // Mode toggle text button (top-right)
        val modeText = if (mode == GameMode.AI) "Mode: AI" else "Mode: 2P"
        layout.setText(fontUi, modeText)
        val tx = modeToggleRect.x + (modeToggleRect.width - layout.width) / 2f
        val ty = modeToggleRect.y + (modeToggleRect.height + layout.height) / 2f
        fontUi.color = Color.WHITE
        fontUi.draw(batch, modeText, tx, ty)

        // Win banner
        if (isMatchOver()) {
            val winner = if (leftScore >= winningScore) "Left Wins!" else "Right Wins!"
            layout.setText(fontHud, winner)
            fontHud.color = Color.YELLOW
            fontHud.draw(batch, winner, WORLD_W / 2f - layout.width / 2f, WORLD_H / 2f + 100f)
            val hint = "Tap Restart"
            layout.setText(fontUi, hint)
            fontUi.color = Color.LIGHT_GRAY
            fontUi.draw(batch, hint, WORLD_W / 2f - layout.width / 2f, WORLD_H / 2f - 20f)
        }

        batch.end()
    }

    private fun update(dt: Float) {
        cam.update()
        if (paused || isMatchOver()) return

        // Smooth paddle follow for touch pointers
        fun smoothMove(entity: RectEntity, targetY: Float) {
            val dy = targetY - entity.centerY()
            val step = paddleSpeed * dt
            when {
                abs(dy) <= step -> entity.moveCenterYTo(targetY)
                dy > 0 -> entity.moveCenterYTo(entity.centerY() + step)
                else -> entity.moveCenterYTo(entity.centerY() - step)
            }
            entity.clampY(0f, WORLD_H)
        }

        leftPointer?.let { smoothMove(leftPaddle, leftTargetY) }

        if (mode == GameMode.PVP) {
            rightPointer?.let { smoothMove(rightPaddle, rightTargetY) }
        } else {
            // Simple AI: chase ball with capped speed
            val target = ball.centerY()
            val dy = target - rightPaddle.centerY()
            val step = aiSpeed * dt
            val move = when {
                abs(dy) <= step -> dy
                dy > 0 -> step
                else -> -step
            }
            rightPaddle.moveCenterYTo(rightPaddle.centerY() + move)
            rightPaddle.clampY(0f, WORLD_H)
        }

        // Move ball
        ball.x += ball.vx * dt
        ball.y += ball.vy * dt

        // Top/bottom bounce
        if (ball.y <= 0f) {
            ball.y = 0f
            ball.vy = abs(ball.vy)
            if (soundOn) hitSound.play(0.6f)   // ← play sound
        }
        if (ball.y + ball.h >= WORLD_H) {
            ball.y = WORLD_H - ball.h
            ball.vy = -abs(ball.vy)
            if (soundOn) hitSound.play(0.6f)
        }

        // Paddle collisions (rectangle overlap)
        val ballRect = Rectangle(ball.x, ball.y, ball.w, ball.h)
        val lRect = Rectangle(leftPaddle.x, leftPaddle.y, leftPaddle.w, leftPaddle.h)
        val rRect = Rectangle(rightPaddle.x, rightPaddle.y, rightPaddle.w, rightPaddle.h)

        if (Intersector.overlaps(ballRect, lRect) && ball.vx < 0) {
            resolvePaddleBounce(leftPaddle, +1)
            if (soundOn) hitSound.play(0.6f)
        } else if (Intersector.overlaps(ballRect, rRect) && ball.vx > 0) {
            resolvePaddleBounce(rightPaddle, -1)
            if (soundOn) hitSound.play(0.6f)
        }

        // Scoring
        if (ball.x + ball.w < 0f) { // right scores
            rightScore++
            serveDir = -1
            resetBall(serveDir)
        } else if (ball.x > WORLD_W) { // left scores
            leftScore++
            serveDir = +1
            resetBall(serveDir)
        }
    }

    private fun resolvePaddleBounce(paddle: RectEntity, dir: Int) {
        // Place ball just outside the paddle to avoid sticking
        if (dir > 0) ball.x = paddle.x + paddle.w else ball.x = paddle.x - ball.w

        val relative = (ball.centerY() - paddle.centerY()) / (paddle.h / 2f) // -1..1
        val clamped = max(-1f, min(1f, relative))
        val maxAngle = Math.toRadians(75.0) // narrow to wide bounce range
        val angle = clamped * maxAngle

        val speed = min(ballSpeed * 1.05f, ballMaxSpeed)
        ballSpeed = speed.toFloat()

        ball.vx = (cos(angle) * speed * dir).toFloat()
        ball.vy = (sin(angle) * speed * sign(if (clamped == 0f) 1f else clamped)).toFloat()
    }

    private fun resetBall(direction: Int) {
        ball.x = WORLD_W / 2f - ball.w / 2f
        ball.y = WORLD_H / 2f - ball.h / 2f
        ballSpeed = 780f
        // Randomize slight vertical angle on serve
        val base = Math.toRadians((10 + Math.random() * 20).toFloat().toDouble())
        ball.vx = (cos(base) * ballSpeed * direction).toFloat()
        ball.vy = (sin(base) * ballSpeed * (if (Math.random() < 0.5) -1 else 1)).toFloat()
    }

    private fun restartMatch() {
        leftScore = 0
        rightScore = 0
        paused = false
        // In case user changed settings before restarting:
        winningScore = prefs.getInteger("winningScore", 11)
        resetBall(if (Math.random() < 0.5) -1 else 1)
    }

    private fun isMatchOver() = leftScore >= winningScore || rightScore >= winningScore

    override fun resize(width: Int, height: Int) { viewport.update(width, height, true) }
    override fun pause() {}
    override fun resume() {}
    override fun hide() {}
    override fun dispose() { batch.dispose()
        hitSound.dispose() }
}

private enum class GameMode { AI, PVP }

private data class RectEntity(var x: Float, var y: Float, var w: Float, var h: Float) {
    fun centerY() = y + h / 2f
    fun moveCenterYTo(cy: Float) { y = cy - h / 2f }
    fun clampY(minY: Float, maxY: Float) {
        if (y < minY) y = minY
        if (y + h > maxY) y = maxY - h
    }
}

private data class Ball(var x: Float, var y: Float, var w: Float, var h: Float, var vx: Float = 0f, var vy: Float = 0f) {
    fun centerY() = y + h / 2f
}
