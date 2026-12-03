YEEZKI UI asset pack
Copy YEEZKI_UI into game-client/assets.
Buttons: PNG RGBA, 960x270; icons 288x288.
Pause backdrop: 912x868; overlay resume/restart/home as separate ImageButtons.
Pause menu preview is not interactive.
Backgrounds are upscaled crops from supplied reference, not native HD.
LibGDX example:
Texture t = new Texture(Gdx.files.internal("YEEZKI_UI/buttons/start.png"));
ImageButton b = new ImageButton(new TextureRegionDrawable(new TextureRegion(t)));
b.addListener(new ClickListener(){ public void clicked(InputEvent event, float x, float y){ /* start game */ }});
Dispose textures when no longer needed.

cover.png is the standalone logo. extras/ contains rectangular reference crops with original backdrop and fixed example text/numbers; use as visual references, not dynamic counters. spritesheet_reference.png is the original reference.
