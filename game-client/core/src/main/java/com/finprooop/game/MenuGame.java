package com.finprooop.game;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Screen;

import com.finprooop.game.screens.MenuScreens;
import com.finprooop.game.selection.SelectionData;

public class MenuGame extends Game {

    public final SelectionData selection =
        new SelectionData();

    @Override
    public void create() {
        navigate(new MenuScreens.CoverScreen(this));
    }

    public void navigate(Screen nextScreen) {

        Screen previousScreen = getScreen();

        setScreen(nextScreen);

        if (previousScreen != null
            && previousScreen != nextScreen) {

            previousScreen.dispose();
        }
    }

    @Override
    public void dispose() {

        if (getScreen() != null) {
            getScreen().hide();
            getScreen().dispose();
        }
    }
}
