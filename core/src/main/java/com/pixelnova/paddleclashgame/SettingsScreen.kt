package com.pixelnova.paddleclashgame

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.Screen
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.viewport.FitViewport

private const val SW = 1920f
private const val SH = 1080f

class SettingsScreen(private val game: PongGame) : Screen {

    private val cam = OrthographicCamera()
    private val viewport = FitViewport(SW, SH, cam)
    private val batch = com.badlogic.gdx.graphics.g2d.SpriteBatch()
    private val layout = GlyphLayout()

    private val bg by lazy { game.assets.tex("bg.png") }
    private val hud by lazy { game.assets.tex("hud_panel.png") }
    private val fBig = game.assets.fontHud
    private val fSmall = game.assets.fontUi
    private val prefs = Gdx.app.getPreferences("pong_prefs")

    private val backRect = Rectangle(40f, SH - 140f, 320f, 100f)
    private val modeRect = Rectangle(SW/2f - 500f, SH*0.6f, 1000f, 140f)
    private val soundRect = Rectangle(SW/2f - 500f, SH*0.6f - 180f, 1000f, 140f)
    private val scoreRect = Rectangle(SW/2f - 500f, SH*0.6f - 360f, 1000f, 140f) // NEW

    override fun show() {
        Gdx.input.inputProcessor = object : InputAdapter() {
            override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
                val p = viewport.unproject(Vector2(screenX.toFloat(), screenY.toFloat()))
                when {
                    backRect.contains(p) -> game.screen = MainMenuScreen(game)
                    modeRect.contains(p) -> {
                        val cur = prefs.getString("mode", "AI")
                        val next = if (cur == "AI") "PVP" else "AI"
                        prefs.putString("mode", next).flush()
                    }
                    soundRect.contains(p) -> {
                        val cur = prefs.getBoolean("soundOn", true)
                        prefs.putBoolean("soundOn", !cur).flush()
                    }
                    scoreRect.contains(p) -> {
                        val cur = prefs.getInteger("winningScore", 11)
                        val next = when (cur) {
                            5 -> 11
                            11 -> 21
                            else -> 5
                        }
                        prefs.putInteger("winningScore", next).flush()
                    }
                }
                return true
            }
        }
    }

    override fun render(delta: Float) {
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)

        batch.projectionMatrix = cam.combined
        batch.begin()
        batch.draw(bg, 0f, 0f, SW, SH)

        // Title
        layout.setText(fBig, "Settings")
        fBig.color = Color.WHITE
        fBig.draw(batch, "Settings", SW/2f - layout.width/2f, SH*0.82f)

        // Back
        batch.draw(hud, backRect.x, backRect.y, backRect.width, backRect.height)
        layout.setText(fSmall, "Back")
        fSmall.color = Color.WHITE
        fSmall.draw(batch, "Back", backRect.x + 24f, backRect.y + 68f)

        // Mode toggle
        batch.draw(hud, modeRect.x, modeRect.y, modeRect.width, modeRect.height)
        val mode = prefs.getString("mode", "AI")
        val modeText = "Mode: " + if (mode == "AI") "AI vs Player (tap to switch)" else "2 Players (tap to switch)"
        layout.setText(fSmall, modeText)
        fSmall.draw(batch, modeText, modeRect.x + 24f, modeRect.y + (modeRect.height + layout.height)/2f)

        // Sound toggle
        batch.draw(hud, soundRect.x, soundRect.y, soundRect.width, soundRect.height)
        val sound = prefs.getBoolean("soundOn", true)
        val soundText = "Sound: " + if (sound) "On (tap to toggle)" else "Off (tap to toggle)"
        layout.setText(fSmall, soundText)
        fSmall.draw(batch, soundText, soundRect.x + 24f, soundRect.y + (soundRect.height + layout.height)/2f)

        // Final score option
        batch.draw(hud, scoreRect.x, scoreRect.y, scoreRect.width, scoreRect.height)
        val scoreToWin = prefs.getInteger("winningScore", 11)
        val scoreText = "Final Score: $scoreToWin (tap to change)"
        layout.setText(fSmall, scoreText)
        fSmall.draw(batch, scoreText, scoreRect.x + 24f, scoreRect.y + (scoreRect.height + layout.height)/2f)

        batch.end()
    }

    override fun resize(width: Int, height: Int) { viewport.update(width, height, true) }
    override fun pause() {}
    override fun resume() {}
    override fun hide() {}
    override fun dispose() { batch.dispose() }
}
