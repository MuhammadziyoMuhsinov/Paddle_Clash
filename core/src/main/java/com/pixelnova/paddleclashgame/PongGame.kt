package com.pixelnova.paddleclashgame

import com.badlogic.gdx.Game

class PongGame : Game() {
    lateinit var assets: Assets

    override fun create() {
        assets = Assets().also { it.load() }
        setScreen(MainMenuScreen(this))
    }


    override fun dispose() {
        screen?.dispose()
        assets.dispose()
    }
}
