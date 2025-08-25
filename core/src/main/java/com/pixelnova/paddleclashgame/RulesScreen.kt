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
import com.badlogic.gdx.utils.Align
import com.badlogic.gdx.utils.viewport.FitViewport

private const val RW = 1920f
private const val RH = 1080f

class RulesScreen(private val game: PongGame) : Screen {

    private val cam = OrthographicCamera()
    private val viewport = FitViewport(RW, RH, cam)
    private val batch = com.badlogic.gdx.graphics.g2d.SpriteBatch()
    private val layout = GlyphLayout()

    private val bg by lazy { game.assets.tex("bg.png") }
    private val hud by lazy { game.assets.tex("hud_panel.png") }
    private val titleF = game.assets.fontHud
    private val textF = game.assets.fontUi
    private val backRect = Rectangle(40f, RH - 140f, 320f, 100f)

    override fun show() {
        Gdx.input.inputProcessor = object : InputAdapter() {
            override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
                val p = viewport.unproject(Vector2(screenX.toFloat(), screenY.toFloat()))
                if (backRect.contains(p)) game.screen = MainMenuScreen(game)
                return true
            }
        }
    }

    override fun render(delta: Float) {
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)

        batch.projectionMatrix = cam.combined
        batch.begin()
        batch.draw(bg, 0f, 0f, RW, RH)

        // Title
        val title = "Rules"
        layout.setText(titleF, title)
        titleF.color = Color.WHITE
        titleF.draw(batch, title, RW/2f - layout.width/2f, RH*0.82f)

        // Back
        batch.draw(hud, backRect.x, backRect.y, backRect.width, backRect.height)
        layout.setText(textF, "Back")
        textF.draw(batch, "Back", backRect.x + 24f, backRect.y + 68f)

        // Rules text
        val body = """
            • First to 11 points wins.
            • Left player: drag on left side to move your paddle.
            • Right player: in 2P mode drag on right side; in AI mode, computer plays.
            • The ball speeds up after each paddle hit.
            • Pause/Restart/Sound toggles are available in-game.
        """.trimIndent()

        val wrapW = RW * 0.75f
        layout.setText(textF, body, Color.WHITE, wrapW, Align.left, true)
        textF.color = Color.WHITE
        textF.draw(batch, layout, RW/2f - wrapW/2f, RH*0.6f)

        batch.end()
    }

    override fun resize(width: Int, height: Int) { viewport.update(width, height, true) }
    override fun pause() {}
    override fun resume() {}
    override fun hide() {}
    override fun dispose() { batch.dispose() }
}
