package de.aniworld.tv;

import android.app.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import java.io.*;
import java.util.concurrent.atomic.AtomicBoolean;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35,qualifiers="w390dp-h844dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class GlassUiTest {
    private Activity activity;
    @Before public void setup(){activity=Robolectric.buildActivity(Activity.class).setup().visible().get();}
    @After public void close(){activity.finish();}
    @Test public void laterButtonDoesNotStartDownload(){
        AtomicBoolean clicked=new AtomicBoolean();
        UpdatePolicy.Candidate c=new UpdatePolicy.Candidate("webview","de.aniworld.tv",9,"1.0.3",23,"","",3_000_000,"Verbesserte Wiedergabe und Bedienung.");
        Dialog dialog=UpdateDialog.offer(activity,c,()->clicked.set(true));
        TextView later=find(dialog.getWindow().getDecorView(),"Später");assertNotNull(later);assertTrue(later.isFocusable());assertNotNull(find(dialog.getWindow().getDecorView(),"Installieren"));
        later.performClick();assertFalse(clicked.get());assertFalse(dialog.isShowing());
    }
    @Test public void installRequiresPositiveButton(){
        AtomicBoolean clicked=new AtomicBoolean();Dialog d=UpdateDialog.offer(activity,new UpdatePolicy.Candidate("webview","de.aniworld.tv",9,"1.0.3",23,"","",3_000_000,""),()->clicked.set(true));
        assertFalse(clicked.get());find(d.getWindow().getDecorView(),"Installieren").performClick();assertTrue(clicked.get());assertFalse(d.isShowing());
    }
    @Test public void glassActuallyTransmitsTheBackdrop(){
        GlassUi.Panel panel=new GlassUi.Panel(activity);panel.layout(0,0,248,68);
        Bitmap dark=Bitmap.createBitmap(248,68,Bitmap.Config.ARGB_8888);Canvas a=new Canvas(dark);a.drawColor(Color.BLACK);panel.draw(a);
        Bitmap light=Bitmap.createBitmap(248,68,Bitmap.Config.ARGB_8888);Canvas b=new Canvas(light);b.drawColor(Color.WHITE);panel.draw(b);
        assertTrue(Color.red(light.getPixel(124,34))-Color.red(dark.getPixel(124,34))>25);
    }
    @Test public void renderExpandedAndCompactDock() throws Exception {
        for(boolean compact:new boolean[]{false,true}){
            FrameLayout root=new FrameLayout(activity);root.setBackgroundColor(0xff141d2b);
            File source=new File(System.getProperty("aniworld.uiBackground", "../docs/bilder/app-android.png"));
            if(source.isFile()){ImageView image=new ImageView(activity);image.setScaleType(ImageView.ScaleType.CENTER_CROP);image.setImageBitmap(BitmapFactory.decodeFile(source.getPath()));root.addView(image,new FrameLayout.LayoutParams(-1,-1));}
            root.measure(View.MeasureSpec.makeMeasureSpec(390,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(844,View.MeasureSpec.EXACTLY));root.layout(0,0,390,844);
            Bitmap background=Bitmap.createBitmap(390,844,Bitmap.Config.ARGB_8888);root.draw(new Canvas(background));
            MobileDock dock=new MobileDock(activity,()->{},()->{},()->{});dock.setNavigation(true,true,true);dock.setCompact(compact,false);
            Bitmap strip=Bitmap.createScaledBitmap(Bitmap.createBitmap(background,0,752,390,84),195,42,true);DockBackdrop.blur(strip,5);dock.setBackdrop(strip);
            FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-1,84,Gravity.BOTTOM);lp.bottomMargin=8;root.addView(dock,lp);
            root.measure(View.MeasureSpec.makeMeasureSpec(390,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(844,View.MeasureSpec.EXACTLY));root.layout(0,0,390,844);
            Bitmap shot=Bitmap.createBitmap(390,844,Bitmap.Config.ARGB_8888);root.draw(new Canvas(shot));File out=new File("build/reports/dock-"+(compact?"compact":"expanded")+".png");out.getParentFile().mkdirs();try(FileOutputStream file=new FileOutputStream(out)){shot.compress(Bitmap.CompressFormat.PNG,100,file);}
        }
    }
    @Test public void compactControlsKeepTheirNavigationActions(){
        int[] actions=new int[3];MobileDock dock=new MobileDock(activity,()->actions[0]++,()->actions[1]++,()->actions[2]++);
        dock.setNavigation(true,true,true);dock.setCompact(true,false);
        for(int i=0;i<dock.getChildCount();i++)dock.getChildAt(i).performClick();
        assertArrayEquals(new int[]{1,1,1},actions);
        dock.setNavigation(true,true,false);assertFalse(dock.getChildAt(2).isEnabled());
    }
    @Test public void frostingReducesHighFrequencyDetail(){
        Bitmap b=Bitmap.createBitmap(64,24,Bitmap.Config.ARGB_8888);
        for(int x=0;x<64;x++)for(int y=0;y<24;y++)b.setPixel(x,y,x%2==0?Color.WHITE:Color.BLACK);
        DockBackdrop.blur(b,5);
        assertTrue(Math.abs(Color.red(b.getPixel(30,12))-Color.red(b.getPixel(31,12)))<40);
        Bitmap uniform=Bitmap.createBitmap(10,10,Bitmap.Config.ARGB_8888);uniform.eraseColor(GlassUi.ACCENT);DockBackdrop.blur(uniform,5);assertEquals(GlassUi.ACCENT,uniform.getPixel(5,5));
    }
    @Test public void renderUpdateWindow() throws Exception {
        Dialog d=UpdateDialog.offer(activity,new UpdatePolicy.Candidate("webview","de.aniworld.tv",9,"1.0.3",23,"","",3_000_000,"Verbesserte Wiedergabe.\nNeue Funktionen und Fehlerbehebungen."),()->{});
        View decor=d.getWindow().getDecorView();decor.measure(View.MeasureSpec.makeMeasureSpec(350,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(780,View.MeasureSpec.AT_MOST));decor.layout(0,0,350,decor.getMeasuredHeight());
        Bitmap shot=Bitmap.createBitmap(390,844,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(shot);canvas.drawColor(0xff141d2b);canvas.save();canvas.translate(20,(844-decor.getHeight())/2f);decor.draw(canvas);canvas.restore();
        File out=new File("build/reports/glass-update.png");out.getParentFile().mkdirs();try(FileOutputStream s=new FileOutputStream(out)){shot.compress(Bitmap.CompressFormat.PNG,100,s);}d.dismiss();
    }
    private TextView find(View v,String label){if(v instanceof TextView&&label.contentEquals(((TextView)v).getText()))return (TextView)v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){TextView t=find(g.getChildAt(i),label);if(t!=null)return t;}}return null;}
}
