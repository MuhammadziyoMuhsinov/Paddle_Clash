package com.pixelnova.paddleclashgame

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.assets.AssetManager
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator

class Assets {
    val manager = AssetManager()
    lateinit var fontHud: BitmapFont
    lateinit var fontUi: BitmapFont

    fun maybeLoad(path: String) {
        if (Gdx.files.internal(path).exists()) manager.load(path, Texture::class.java)
    }

    fun load() {
        listOf(
            "bg.png",
            "divider.png",
            "paddle.png",
            "ball.png",
            "btn_play.png",
            "btn_pause.png",
            "btn_restart.png",
            "btn_sound_on.png",
            "btn_sound_off.png",
            "hud_panel.png"
        ).forEach { maybeLoad(it) }
        manager.finishLoading()
        buildFonts()
    }

    private fun buildFonts() {
        val ttfPath = "gameFont.ttf"
        val generator = FreeTypeFontGenerator(Gdx.files.internal(ttfPath))
        val p1 = FreeTypeFontGenerator.FreeTypeFontParameter().apply {
            size = 72
            shadowOffsetX = 2
            shadowOffsetY = 2
            shadowColor = com.badlogic.gdx.graphics.Color(0f,0f,0f,0.35f)
            magFilter = com.badlogic.gdx.graphics.Texture.TextureFilter.Linear
            minFilter = com.badlogic.gdx.graphics.Texture.TextureFilter.Linear
        }
        val p2 = FreeTypeFontGenerator.FreeTypeFontParameter().apply {
            size = 36
            shadowOffsetX = 2
            shadowOffsetY = 2
            shadowColor = com.badlogic.gdx.graphics.Color(0f,0f,0f,0.35f)
            magFilter = com.badlogic.gdx.graphics.Texture.TextureFilter.Linear
            minFilter = com.badlogic.gdx.graphics.Texture.TextureFilter.Linear
        }
        fontHud = generator.generateFont(p1)
        fontUi = generator.generateFont(p2)
        generator.dispose()
    }

    fun tex(name: String) = manager.get(name, Texture::class.java)

    fun dispose() {
        fontHud.dispose()
        fontUi.dispose()
        manager.dispose()
    }
}
