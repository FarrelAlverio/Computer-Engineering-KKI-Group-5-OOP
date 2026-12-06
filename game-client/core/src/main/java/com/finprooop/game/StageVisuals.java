package com.finprooop.game;

import com.badlogic.gdx.Gdx;
import com.finprooop.game.menu.MenuSelection;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Disposable;
import java.util.Locale;

/** Gameplay visuals only; no changes to player physics or enemy logic. */
public final class StageVisuals implements Disposable {
    public static int playerCount = 2;
    private static final int[] selected = {0,1};
    private final Texture[] frames = new Texture[12];
    private final Texture[] players = new Texture[2];
    private final ArtActors.PlayerSprite[] animated = new ArtActors.PlayerSprite[2];
    public static int selectedCharacter(int player) { return selected[player]; }
    static int skinIndex(int player) { return selected[player]; }
    private float time;
    private int stage;
    public static void configure(int count,int p1,int p2){playerCount=count==1?1:2; selected[0]=Math.floorMod(p1,MenuSelection.characterCount());selected[1]=Math.floorMod(p2,MenuSelection.characterCount());}
    public StageVisuals(){
        for(int i=0;i<playerCount;i++){players[i]=new Texture(Gdx.files.internal(MenuSelection.characterAssetForIndex(selected[i])));players[i].setFilter(Texture.TextureFilter.Nearest,Texture.TextureFilter.Nearest);
            if(PreviewArt.ON)animated[i]=new ArtActors.PlayerSprite(selected[i]);}
        // Main loads the initial stage.
    }
    public void loadStage(int n){
        stage=n;time=0;
        for(int i=0;i<frames.length;i++){
            if(frames[i]!=null)frames[i].dispose();
            frames[i]=new Texture(Gdx.files.internal(String.format(Locale.ROOT,"stage_animated/stage_%02d/%04d.jpg",n,i)));
            frames[i].setFilter(Texture.TextureFilter.Linear,Texture.TextureFilter.Linear);
        }
    }
    public void update(float delta){time+=Math.max(0,delta);}
    public void background(SpriteBatch batch){
        Texture frame=frames[(int)(time*6)%frames.length];
        float y=-5+3*(float)Math.sin(time*1.1);
        if(stage==5){batch.draw(frame,0,y,480,280);return;}
        float width=480, offset=(time*5)% (2*width);
        int tile=(int)(offset/width);float x=-(offset%width);
        while(x<480){if((tile&1)==0)batch.draw(frame,x,y,width,280);else batch.draw(frame,x+width,y,-width,280);x+=width;tile++;}
    }
    public void player(SpriteBatch batch,Player p,Rectangle bounds,int index){
        if(animated[index]!=null){animated[index].draw(batch,p,bounds,Math.min(Gdx.graphics.getDeltaTime(),0.033f));return;}
        Texture t=players[index]; if(t==null)return;
        float h=36,w=h*t.getWidth()/t.getHeight();float x=bounds.x+(bounds.width-w)/2;
        batch.draw(t,x,bounds.y,w,h,0,0,t.getWidth(),t.getHeight(),!p.isFacingRight(),false);
    }
    @Override public void dispose(){for(Texture t:frames)if(t!=null)t.dispose();for(Texture t:players)if(t!=null)t.dispose();}
}
