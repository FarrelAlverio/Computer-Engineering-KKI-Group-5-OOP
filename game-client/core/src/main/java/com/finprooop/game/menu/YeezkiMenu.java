package com.finprooop.game.menu;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Menu controller, independent of Main and Player. All dimensions are virtual pixels. */
public final class YeezkiMenu extends Game {
    private static final float W = 1280, H = 720, FPS = 15f;
    private static final String COVER = "opening_v2/frames";
    private static final String BG = "menu_hd/frames";
    private static final String UI = "menu_hd/";
    private static final Color GOLD = Color.valueOf("FFE0A0");
    private static final Color WHITE = Color.valueOf("FFF7F5");
    private static final Color INK = Color.valueOf("281B42");
    private static final Color SOFT = Color.valueOf("E9CFE7");
    private final Supplier<? extends ApplicationListener> gameplayFactory;
    public final MenuSelection selection = new MenuSelection();
    private Music music;
    private float elapsed;
    private boolean ranked;
    private boolean menuActive = true;

    public YeezkiMenu(Supplier<? extends ApplicationListener> gameplayFactory) {
        this.gameplayFactory = gameplayFactory;
    }
    @Override public void create() {
        menuActive = true;
        elapsed = 0;
        selection.reset();
        ranked = false;
        if (Gdx.files.internal("opening_v2/title.mp3").exists()) {
            music = Gdx.audio.newMusic(Gdx.files.internal("opening_v2/title.mp3"));
            music.setLooping(true); music.setVolume(.75f); music.play();
        }
        navigate(new CoverPage());
    }
    @Override public void render() {
        if (menuActive) elapsed += Gdx.graphics.getDeltaTime();
        super.render();
    }
    private float clock() { return music != null && music.isPlaying() ? music.getPosition() : elapsed; }
    private void navigate(Screen next) {
        Screen old = getScreen();
        setScreen(next);
        if (old != null) old.dispose();
    }
    private void startGame() {
        if (!selection.allReady()) return;
        com.finprooop.game.StageVisuals.configure(
            selection.playerCount(),
            selection.characterIndex(0),
            selection.playerCount() == 2 ? selection.characterIndex(1) : 0
        );
        Gdx.app.log("YEEZKI", "Players: " + selection.playerCount() + ", P1: " + selection.characterName(0) + (selection.playerCount()==2 ? ", P2: " + selection.characterName(1) : ""));
        menuActive = false;
        if (music != null) { music.stop(); music.dispose(); music = null; }
        navigate(new GameplayBridge());
    }
    @Override public void pause() { if (music != null) music.pause(); super.pause(); }
    @Override public void resume() { if (music != null && menuActive) music.play(); super.resume(); }
    @Override public void dispose() {
        Screen old = getScreen(); setScreen(null); if (old != null) old.dispose();
        if (music != null) { music.dispose(); music = null; }
    }

    private abstract class Page extends ScreenAdapter {
        final Stage stage = new Stage(new FitViewport(W, H));
        final BitmapFont font = new BitmapFont(Gdx.files.internal(UI+"menu_font.fnt"));
        final Map<String,Texture> textures = new HashMap<>();
        final FileHandle[] frames;
        Image movie;
        Texture frame;
        int frameIndex = -1;
        boolean disposed;

        Page(String folder) {
            font.setUseIntegerPositions(false);
            font.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear,Texture.TextureFilter.Linear);
            frames = Gdx.files.internal(folder).list("jpg");
            Arrays.sort(frames, Comparator.comparing(FileHandle::name));
            if (frames.length == 0) throw new IllegalStateException("Missing animation: " + folder);
            updateFrame();
        }
        void updateFrame() {
            int index = Math.floorMod((int)(clock()*FPS),frames.length);
            if(index==frameIndex) return;
            Texture next = new Texture(frames[index]);
            next.setFilter(Texture.TextureFilter.Linear,Texture.TextureFilter.Linear);
            if(movie!=null) movie.setDrawable(new TextureRegionDrawable(new TextureRegion(next)));
            if(frame!=null) frame.dispose();
            frame=next; frameIndex=index;
        }
        void resetLayout() {
            stage.clear();
            movie=new Image(new TextureRegion(frame)); movie.setScaling(Scaling.stretch);
            movie.setBounds(0,0,W,H); movie.setTouchable(Touchable.disabled); stage.addActor(movie);
        }
        Texture texture(String path) {
            if (!Gdx.files.internal(path).exists()) return null;
            Texture t=textures.get(path);
            if(t==null) {
                t=new Texture(Gdx.files.internal(path));
                Texture.TextureFilter f=path.startsWith("characters/")?Texture.TextureFilter.Nearest:Texture.TextureFilter.Linear;
                t.setFilter(f,f); textures.put(path,t);
            }
            return t;
        }
        Image picture(String path,float x,float y,float w,float h,boolean stretch) {
            Texture t=texture(path); if(t==null)return null;
            Image a=new Image(t); a.setScaling(stretch?Scaling.stretch:Scaling.fit);
            a.setBounds(x,y,w,h); a.setTouchable(Touchable.disabled); stage.addActor(a); return a;
        }
        Label text(String value,float x,float y,float w,float h,Color color,float scale) {
            Label a=new Label(value,new Label.LabelStyle(font,color));
            a.setFontScale(scale); a.setAlignment(Align.center); a.setBounds(x,y,w,h);
            a.setTouchable(Touchable.disabled); stage.addActor(a); return a;
        }
        void action(Actor a,Runnable callback) {
            a.setTouchable(Touchable.enabled);
            a.addListener(new ClickListener(){
                @Override public void clicked(InputEvent e,float x,float y) {
                    Gdx.app.postRunnable(()->{if(!disposed&&getScreen()==Page.this) callback.run();});
                }
            });
        }
        void hit(float x,float y,float w,float h,Runnable callback) {
            Actor a=new Actor(); a.setBounds(x,y,w,h); stage.addActor(a); action(a,callback);
        }
        void button(String caption,String style,float x,float y,float w,float h,float scale,Runnable callback) {
            Image a=picture(UI+style+".png",x,y,w,h,true);
            text(caption,x,y+3,w,h,style.equals("gold")?INK:WHITE,scale);
            if(callback!=null) hit(x,y,w,h,callback);
        }
        void heading(String title,String subtitle) {
            text(title,120,624,1040,67,GOLD,1.03f);
            text(subtitle,120,590,1040,35,WHITE,.40f);
        }
        @Override public void show(){Gdx.input.setInputProcessor(stage);}
        @Override public void resize(int w,int h){stage.getViewport().update(w,h,true);}
        @Override public void render(float delta){
            updateFrame(); ScreenUtils.clear(.07f,.04f,.13f,1);
            stage.getViewport().apply(); stage.act(delta); stage.draw();
        }
        @Override public void hide(){if(Gdx.input.getInputProcessor()==stage)Gdx.input.setInputProcessor(null);}
        @Override public void dispose(){
            disposed=true; stage.dispose(); font.dispose();
            if(frame!=null)frame.dispose(); for(Texture t:textures.values())t.dispose(); textures.clear();
        }
    }
    private final class CoverPage extends Page {
        CoverPage(){super(COVER);resetLayout();
            // The real START button is baked into the video. No duplicate image button.
            hit(455,0,370,118,this::advance);
        }
        void advance(){selection.reset();navigate(new ModePage());}
        @Override public void render(float delta){
            if(Gdx.input.isKeyJustPressed(Input.Keys.ENTER)){advance();return;}
            super.render(delta);
        }
    }
    private final class ModePage extends Page {
        ModePage(){super(BG);resetLayout(); heading("SELECT GAME MODE","CHOOSE YOUR CHRISTMAS ADVENTURE");
            modeCard(95,"01","SINGLE PLAYER","SOLO ADVENTURE","gold",1);
            modeCard(665,"02","MULTIPLAYER","LOCAL TWO-PLAYER","rose",2);
            button("BACK","nav",40,30,170,58,.44f,()->navigate(new CoverPage()));
        }
        void modeCard(float x,String count,String name,String desc,String style,int players){
            picture(UI+"panel.png",x,170,520,370,true);
            text(count,x,390,520,100,GOLD,1.40f);
            text(desc,x,335,520,45,SOFT,.43f);
            button(name,style,x+40,220,440,95,.59f,()->choose(players));
        }
        void choose(int players){selection.reset();selection.setPlayerCount(players);navigate(new SelectPage());}
    }
    private final class SelectPage extends Page {
        SelectPage(){super(BG);rebuild();}
        void rebuild(){
            resetLayout(); heading("CHARACTER SELECT",selection.playerCount()==1?"CHOOSE YOUR COSTUME":"CHOOSE A COSTUME FOR EACH PLAYER");
            if(selection.playerCount()==1)panel(0,360);else{panel(0,55);panel(1,665);}
            button("BACK","nav",40,29,165,56,.42f,()->navigate(new ModePage()));
            boolean ready=selection.allReady();
            button(ranked?"RANKED ON":"RANKED OFF","nav",910,29,270,56,.42f,()->{ranked=!ranked;rebuild();});
            button("START GAME",ready?"rose":"muted",445,19,390,80,.64f,ready?YeezkiMenu.this::startGame:null);
            text(ready?"ALL READY":"CONFIRM TO START",850,29,385,55,WHITE,.37f);
        }
        void panel(int p,float x){
            boolean ready=selection.characterConfirmed(p);
            picture(UI+"panel.png",x,110,560,467,true);
            text("PLAYER "+(p+1),x,515,560,50,GOLD,.65f);
            picture(UI+(ready?"portrait_ready.png":"portrait.png"),x+155,258,250,250,true);
            picture(selection.characterAsset(p),x+181,277,198,211,false);
            if(!ready){
                arrow(p,-1,x+48,345);arrow(p,1,x+446,345);
            }
            text(selection.characterName(p).toUpperCase(java.util.Locale.ROOT),x+20,207,520,45,WHITE,.51f);
            text(String.format("%02d / 05",selection.characterIndex(p)+1),x+20,181,520,28,SOFT,.32f);
            button(ready?"READY":"YES",ready?"gold":"rose",x+91,124,190,55,.46f,ready?null:()->{selection.confirmCharacter(p);rebuild();});
            button("NO","nav",x+295,124,170,55,.46f,()->{selection.unlockCharacter(p);rebuild();});
        }
        void arrow(int p,int direction,float x,float y){
            Image a=picture(direction<0?"buttons/arrow_left.png":"buttons/arrow_right.png",x,y,66,68,false);
            if(a==null)text(direction<0?"<":">",x,y,66,68,GOLD,.9f);
            hit(x,y,66,68,()->{selection.moveCharacter(p,direction);rebuild();});
        }
    }
    /** Delegate lifecycle to the original gameplay, without editing Main.java. */
    private final class GameplayBridge extends ScreenAdapter {
        private ApplicationListener gameplay;
        @Override public void show(){gameplay=gameplayFactory.get();
            if (gameplay instanceof com.finprooop.game.Main main) {
                main.setExitToMenu(YeezkiMenu.this::create);
                main.setRanked(ranked);
            }
            gameplay.create();}
        @Override public void render(float delta){gameplay.render();}
        @Override public void resize(int w,int h){if(gameplay!=null)gameplay.resize(w,h);}
        @Override public void pause(){if(gameplay!=null)gameplay.pause();}
        @Override public void resume(){if(gameplay!=null)gameplay.resume();}
        @Override public void dispose(){if(gameplay!=null){gameplay.dispose();gameplay=null;}}
    }
}
