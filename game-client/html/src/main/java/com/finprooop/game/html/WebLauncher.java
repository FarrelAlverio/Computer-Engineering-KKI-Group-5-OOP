package com.finprooop.game.html;

import com.finprooop.game.Main;
import com.finprooop.game.menu.YeezkiMenu;
import com.github.xpenatan.gdx.teavm.backends.web.WebApplication;
import com.github.xpenatan.gdx.teavm.backends.web.WebApplicationConfiguration;

public final class WebLauncher {
    public static void main(String[] args) {
        WebApplicationConfiguration configuration = new WebApplicationConfiguration();
        configuration.width = 960;
        configuration.height = 540;
        new WebApplication(new YeezkiMenu(Main::new), configuration);
    }
}
