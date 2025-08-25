package com.pixelnova.paddleclashgame

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.Screen
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.viewport.FitViewport
import kotlin.math.max
import kotlin.math.min

private const val WORLD_W = 1920f
private const val WORLD_H = 1080f

class MainMenuScreen(private val game: PongGame) : Screen {

    private val cam = OrthographicCamera()
    private val viewport = FitViewport(WORLD_W, WORLD_H, cam)
    private val batch = com.badlogic.gdx.graphics.g2d.SpriteBatch()

    // Assets from your pack
    private val bg by lazy { game.assets.tex("bg.png") }
    private val hud by lazy { game.assets.tex("hud_panel.png") }
    private val playIcon by lazy { game.assets.tex("btn_play.png") }

    private val font = game.assets.fontHud
    private val smallFont = game.assets.fontUi
    private val layout = GlyphLayout()

    // Button layout
    private data class Btn(val rect: Rectangle, val label: String, val type: Action, var pressed: Boolean = false)
    private enum class Action { PLAY, SETTINGS, RULES, EXIT }

    private val buttons = mutableListOf<Btn>()

    // Touch tracking
    private var activePointer: Int? = null
    private var activeBtn: Btn? = null

    override fun show() {
        // Build buttons (center column)
        val btnW = 640f
        val btnH = 140f
        val gap = 24f
        val startY = WORLD_H * 0.55f
        val x = WORLD_W / 2f - btnW / 2f

        fun makeBtn(row: Int, text: String, type: Action) =
            Btn(Rectangle(x, startY - row * (btnH + gap), btnW, btnH), text, type)

        buttons.clear()
        buttons += makeBtn(0, "Play",     Action.PLAY)
        buttons += makeBtn(1, "Settings", Action.SETTINGS)
        buttons += makeBtn(2, "Rules",    Action.RULES)
        buttons += makeBtn(3, "Exit",     Action.EXIT)

        // Input
        Gdx.input.inputProcessor = object : InputAdapter() {
            override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
                if (activePointer != null) return false
                val p = viewport.unproject(Vector2(screenX.toFloat(), screenY.toFloat()))
                buttons.firstOrNull { it.rect.contains(p) }?.let {
                    activePointer = pointer
                    activeBtn = it.apply { pressed = true }
                }
                return activeBtn != null
            }

            override fun touchDragged(screenX: Int, screenY: Int, pointer: Int): Boolean {
                if (pointer != activePointer) return false
                val p = viewport.unproject(Vector2(screenX.toFloat(), screenY.toFloat()))
                activeBtn?.pressed = activeBtn?.rect?.contains(p) == true
                return true
            }

            override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
                if (pointer != activePointer) return false
                val p = viewport.unproject(Vector2(screenX.toFloat(), screenY.toFloat()))
                val toFire = activeBtn?.takeIf { it.rect.contains(p) && it.pressed }
                activeBtn?.pressed = false
                activeBtn = null
                activePointer = null
                toFire?.let { fire(it.type) }
                return true
            }
        }
    }

    private fun fire(action: Action) {
        when (action) {
            Action.PLAY -> game.screen = GameScreen(game)
            Action.SETTINGS -> game.screen = SettingsScreen(game)
            Action.RULES -> game.screen = RulesScreen(game)
            Action.EXIT -> Gdx.app.exit()
        }
    }

    override fun render(delta: Float) {
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)

        batch.projectionMatrix = cam.combined
        batch.begin()

        // Background
        batch.draw(bg, 0f, 0f, WORLD_W, WORLD_H)

        // Title
        val title = "Paddle Clash"
        layout.setText(font, title)
        font.color = Color.WHITE
        font.draw(batch, title, WORLD_W/2f - layout.width/2f, WORLD_H * 0.8f)

        // Subtitle
        val sub = "Two paddles. One ball. Reflexes win."
        layout.setText(smallFont, sub)
        smallFont.color = Color(1f,1f,1f,0.9f)
        smallFont.draw(batch, sub, WORLD_W/2f - layout.width/2f, WORLD_H * 0.8f - 60f)

        // Buttons
        buttons.forEach { btn ->
            // Background panel (slight visual feedback when pressed)
            val scale = if (btn.pressed) 0.98f else 1f
            val padX = (1f - scale) * btn.rect.width / 2f
            val padY = (1f - scale) * btn.rect.height / 2f
            val x = btn.rect.x + padX
            val y = btn.rect.y + padY
            val w = btn.rect.width * scale
            val h = btn.rect.height * scale
            batch.draw(hud, x, y, w, h)

            // Optional icon for Play
            if (btn.type == Action.PLAY) {
                val iconSize = min(h * 0.75f, 110f)
                val ix = x + 24f
                val iy = y + (h - iconSize) / 2f
                batch.draw(playIcon, ix, iy, iconSize, iconSize)
            }

            // Label
            val text = btn.label
            layout.setText(font, text)
            font.color = if (btn.pressed) Color(1f, 1f, 0.8f, 1f) else Color.WHITE

            val textX = if (btn.type == Action.PLAY) {
                x + 24f + min(h * 0.75f, 110f) + 28f
            } else {
                x + (w - layout.width) / 2f
            }
            val textY = y + (h + layout.height) / 2f - 6f
            font.draw(batch, text, textX, textY)
        }

        // Footer hint
        val hint = "Mode: ${if (prefsModeIsPvp()) "2 Players" else "AI vs Player"} (change in Settings)"
        layout.setText(smallFont, hint)
        smallFont.color = Color(1f,1f,1f,0.7f)
        smallFont.draw(batch, hint, WORLD_W/2f - layout.width/2f, 64f)

        batch.end()
    }

    private fun prefsModeIsPvp(): Boolean {
        val prefs = Gdx.app.getPreferences("pong_prefs")
        return prefs.getString("mode", "AI") == "PVP"
    }

    override fun resize(width: Int, height: Int) { viewport.update(width, height, true) }
    override fun pause() {}
    override fun resume() {}
    override fun hide() {}
    override fun dispose() { batch.dispose() }
}
