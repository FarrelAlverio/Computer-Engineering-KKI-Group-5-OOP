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
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.finprooop.game.cloud.CloudAccountService;
import com.finprooop.game.cloud.GameProgress;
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
    private boolean menuActive = true;

    public YeezkiMenu(Supplier<? extends ApplicationListener> gameplayFactory) {
        this.gameplayFactory = gameplayFactory;
    }
    @Override public void create() {
        menuActive = true;
        elapsed = 0;
        selection.reset();
        if (Gdx.files.internal("opening_v2/title.mp3").exists()) {
            music = Gdx.audio.newMusic(Gdx.files.internal("opening_v2/title.mp3"));
            music.setLooping(true); music.setVolume(.75f); music.play();
        }
        navigate(new CoverPage());
    }
    @Override public void render() {
        CloudAccountService.get().pumpWallet();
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
            stage.setKeyboardFocus(null);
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
        TextureRegionDrawable solidDrawable(String key,Color color) {
            Texture texture=textures.get(key);
            if(texture==null) {
                Pixmap pixel=new Pixmap(1,1,Pixmap.Format.RGBA8888);
                pixel.setColor(color); pixel.fill();
                texture=new Texture(pixel); pixel.dispose();
                textures.put(key,texture);
            }
            return new TextureRegionDrawable(new TextureRegion(texture));
        }
        TextField.TextFieldStyle textFieldStyle() {
            TextField.TextFieldStyle style=new TextField.TextFieldStyle();
            style.font=font;
            style.fontColor=WHITE;
            style.focusedFontColor=WHITE;
            style.background=solidDrawable("field-background",Color.valueOf("382B50"));
            style.focusedBackground=solidDrawable("field-focus-background",Color.valueOf("49365F"));
            style.cursor=solidDrawable("field-cursor",GOLD);
            style.selection=solidDrawable("field-selection",Color.valueOf("84699B"));
            style.messageFont=font;
            style.messageFontColor=SOFT;
            return style;
        }
        TextField textField(String message,float x,float y,float w,float h,boolean password) {
            TextField field=new TextField("",textFieldStyle());
            field.setMessageText(message);
            field.setMaxLength(password ? 128 : 24);
            field.setPasswordMode(password);
            field.setPasswordCharacter('*');
            field.setBounds(x,y,w,h);
            field.setFocusTraversal(true);
            stage.addActor(field);
            return field;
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
            button("LEADERBOARD","nav",925,25,310,64,.46f,()->navigate(new LeaderboardPage()));
        }
        void advance(){selection.reset();navigate(new AccountPage());}
        @Override public void render(float delta){
            if(Gdx.input.isKeyJustPressed(Input.Keys.ENTER)){advance();return;}
            super.render(delta);
        }
    }
    private final class LeaderboardPage extends Page {
        private String mode = "solo";
        private Label scores;
        private int request;
        LeaderboardPage() {
            super(BG);
            resetLayout();
            heading("LEADERBOARD","FASTEST COMPLETED RUNS");
            scores = text("", 260, 110, 760, 400, WHITE, .42f);
            button("SOLO","gold",240,520,235,52,.44f,()->load("solo"));
            button("CO-OP","rose",520,520,235,52,.44f,()->load("coop"));
            button("RETRY","nav",800,520,235,52,.44f,()->load(mode));
            button("BACK","nav",40,29,165,56,.42f,()->navigate(new CoverPage()));
            load(mode);
        }
        private void load(String selected) {
            mode = selected;
            int current = ++request;
            scores.setText("LOADING " + mode.toUpperCase(java.util.Locale.ROOT));
            CloudAccountService.get().loadTimes(mode, result -> {
                if (disposed || getScreen() != this || request != current) return;
                String rows = !result.succeeded() ? "COULD NOT LOAD SCORES. TRY AGAIN"
                    : result.value.isBlank() ? "NO TIMES YET" : result.value;
                scores.setText(mode.toUpperCase(java.util.Locale.ROOT) + "\n\n" + rows);
            });
        }
    }

    private final class AccountPage extends Page {
        private enum Form { NONE, LOGIN, REGISTER }
        private Form form=Form.NONE;
        private Label status;
        private boolean busy;
        private TextField usernameField,passwordField;
        AccountPage(){super(BG);rebuild();}
        void rebuild(){
            resetLayout();
            heading(form==Form.NONE?"CLOUD ACCOUNT":form==Form.LOGIN?"LOGIN":"CREATE ACCOUNT",
                form==Form.NONE?"SIGN IN TO SAVE YOUR GAME PROGRESS ONLINE":"ENTER YOUR ACCOUNT DETAILS");
            status=text(CloudAccountService.get().isSignedIn()
                ? "SIGNED IN AS "+CloudAccountService.get().getUsername()
                : "GUEST PLAY IS AVAILABLE", 180, 527, 920, 44, SOFT, .43f);
            if(form==Form.NONE) {
                button("LOGIN","gold",190,400,390,76,.58f,()->openForm(Form.LOGIN));
                button("REGISTER","rose",700,400,390,76,.58f,()->openForm(Form.REGISTER));
                if (CloudAccountService.get().isSignedIn())
                    button("SIGN OUT","nav",190,298,900,70,.47f,()->{if (!busy) {CloudAccountService.get().signOut();rebuild();}});
                button("RESUME SAVED GAME",CloudAccountService.get().isSignedIn()?"gold":"muted",190,205,430,72,.48f,this::resumeSaved);
                button("NEW GAME / CONTINUE AS GUEST","rose",660,205,430,72,.43f,this::continueToModes);
            } else {
                boolean login = form == Form.LOGIN;
                text("USERNAME",250,450,780,32,SOFT,.38f);
                usernameField=textField("3-24 letters, numbers, or underscores",310,399,660,54,false);
                text("PASSWORD",250,354,780,32,SOFT,.38f);
                passwordField=textField(login ? "Password" : "At least 8 characters",310,303,660,54,true);
                stage.setKeyboardFocus(usernameField);
                button(login ? "SIGN IN" : "CREATE ACCOUNT",login ? "gold" : "rose",330,205,270,64,.43f,
                    login ? this::submitLogin : this::submitRegistration);
                button("CANCEL","nav",680,205,270,64,.47f,this::cancelForm);
            }
            button("BACK","nav",40,30,170,58,.44f,()->{
                if (busy) return;
                if(form!=Form.NONE)cancelForm();
                else navigate(new CoverPage());
            });
        }
        @Override public void render(float delta) {
            if (form == Form.NONE && !busy) {
                String save = CloudAccountService.get().getSaveStatus();
                if (!save.equals(lastSaveStatus)) {
                    lastSaveStatus = save;
                    if (!save.isEmpty()) setStatus(save);
                }
            }
            super.render(delta);
        }
        private String lastSaveStatus = "";
        void setStatus(String value){if(!disposed&&getScreen()==this)status.setText(value);}
        void openForm(Form next){if (!busy) {form=next;rebuild();}}
        void cancelForm(){if (!busy) {form=Form.NONE;rebuild();}}
        void submitLogin(){
            if (busy) return;
            String username=usernameField.getText().trim();
            String password=passwordField.getText();
            if(username.isEmpty()||password.isEmpty()){setStatus("ENTER USERNAME AND PASSWORD");return;}
            busy = true;
            setStatus("SIGNING IN...");
            CloudAccountService.get().login(username,password,result->{
                busy = false;
                if(disposed||getScreen()!=this)return;
                if(result.succeeded()){form=Form.NONE;rebuild();setStatus("SIGNED IN AS "+result.value.username);}
                else setStatus(result.error.toUpperCase(java.util.Locale.ROOT));
            });
        }
        void submitRegistration(){
            if (busy) return;
            String username=usernameField.getText().trim();
            String password=passwordField.getText();
            if(username.isEmpty()||password.isEmpty()){setStatus("ENTER USERNAME AND PASSWORD");return;}
            busy = true;
            setStatus("CREATING ACCOUNT...");
            CloudAccountService.get().register(username,password,result->{
                busy = false;
                if(disposed||getScreen()!=this)return;
                if(result.succeeded()){form=Form.NONE;rebuild();setStatus("ACCOUNT CREATED: "+result.value.username);}
                else setStatus(result.error.toUpperCase(java.util.Locale.ROOT));
            });
        }
        void resumeSaved(){
            if (busy) return;
            if(!CloudAccountService.get().isSignedIn()){setStatus("SIGN IN BEFORE RESUMING SAVED PROGRESS");return;}
            GameProgress progress=CloudAccountService.get().getLoadedProgress();
            if(progress==null){
                busy = true;
                setStatus("LOADING SAVED PROGRESS...");
                CloudAccountService.get().loadProgress(result->{
                    busy = false;
                if(disposed||getScreen()!=this)return;
                    if(result.succeeded())startSavedGame(result.value);
                    else setStatus(result.error.toUpperCase(java.util.Locale.ROOT));
                });
                return;
            }
            startSavedGame(progress);
        }
        void startSavedGame(GameProgress progress){
            int first=MenuSelection.savedSkin(progress,0);
            int second=MenuSelection.savedSkin(progress,1);
            com.finprooop.game.StageVisuals.configure(progress.playerCount,first,second);
            menuActive=false;
            if(music!=null){music.stop();music.dispose();music=null;}
            navigate(new GameplayBridge());
        }
        void continueToModes(){if (busy) return;CloudAccountService.get().clearLoadedProgress();selection.reset();navigate(new ModePage());}
    }
    private final class ModePage extends Page {
        ModePage(){super(BG);resetLayout(); heading("RANKED SPEEDRUN","CHOOSE YOUR CHRISTMAS ADVENTURE");
            modeCard(95,"01","SINGLE PLAYER","SOLO ADVENTURE","gold",1);
            modeCard(665,"02","MULTIPLAYER","LOCAL TWO-PLAYER","rose",2);
            button("BACK","nav",40,30,170,58,.44f,()->navigate(new AccountPage()));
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
        private Label walletLabel;
        private String purchaseMessage = "";
        private int ownedMask;
        SelectPage(){super(BG);rebuild();}
        @Override public void render(float delta) {
            var account = CloudAccountService.get();
            account.pumpWallet();
            int mask = 0;
            for (int i = 2; i < MenuSelection.characterCount(); i++)
                if (account.owns(MenuSelection.skinId(i))) mask |= 1 << i;
            if (mask != ownedMask) { ownedMask = mask; rebuild(); }
            walletLabel.setText(account.isSignedIn() ? "COINS " + account.balance() + "  " + purchaseMessage : "GUEST  |  SIGN IN TO UNLOCK");
            super.render(delta);
        }
        void rebuild(){
            resetLayout(); heading("CHARACTER SELECT",selection.playerCount()==1?"CHOOSE YOUR COSTUME":"CHOOSE A COSTUME FOR EACH PLAYER");
            if(selection.playerCount()==1)panel(0,360);else{panel(0,55);panel(1,665);}
            button("BACK","nav",40,29,165,56,.42f,()->navigate(new ModePage()));
            walletLabel=text("",355,102,570,34,GOLD,.36f);
            boolean ready=selection.allReady();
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
            text(String.format("%02d / %02d",selection.characterIndex(p)+1,MenuSelection.characterCount()),x+20,181,520,28,SOFT,.32f);
            int index = selection.characterIndex(p);
            String skin = MenuSelection.skinId(index);
            int price = MenuSelection.price(index);
            var account = CloudAccountService.get();
            if (price > 0 && !account.owns(skin)) {
                button("UNLOCK " + price,"rose",x+91,124,190,55,.43f,()->account.buySkin(skin,error->{
                    if (disposed || getScreen() != this) return;
                    purchaseMessage = error == null ? "UNLOCKED" : error.toUpperCase(java.util.Locale.ROOT);
                    rebuild();
                }));
            } else {
                button(ready?"READY":"YES",ready?"gold":"rose",x+91,124,190,55,.46f,ready?null:()->{selection.confirmCharacter(p);rebuild();});
            }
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
                main.setCloudProgressToResume(CloudAccountService.get().takeLoadedProgress());
            }
            gameplay.create();}
        @Override public void render(float delta){gameplay.render();}
        @Override public void resize(int w,int h){if(gameplay!=null)gameplay.resize(w,h);}
        @Override public void pause(){if(gameplay!=null)gameplay.pause();}
        @Override public void resume(){if(gameplay!=null)gameplay.resume();}
        @Override public void dispose(){if(gameplay!=null){gameplay.dispose();gameplay=null;}}
    }
}
