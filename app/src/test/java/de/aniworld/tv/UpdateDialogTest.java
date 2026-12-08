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
public class UpdateDialogTest {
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
    @Test public void renderUpdateWindow() throws Exception {
        Dialog d=UpdateDialog.offer(activity,new UpdatePolicy.Candidate("webview","de.aniworld.tv",9,"1.0.3",23,"","",3_000_000,"Verbesserte Wiedergabe.\nNeue Funktionen und Fehlerbehebungen."),()->{});
        View decor=d.getWindow().getDecorView();decor.measure(View.MeasureSpec.makeMeasureSpec(350,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(780,View.MeasureSpec.AT_MOST));decor.layout(0,0,350,decor.getMeasuredHeight());
        Bitmap shot=Bitmap.createBitmap(390,844,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(shot);canvas.drawColor(0xff141d2b);canvas.save();canvas.translate(20,(844-decor.getHeight())/2f);decor.draw(canvas);canvas.restore();
        File out=new File("build/reports/glass-update.png");out.getParentFile().mkdirs();try(FileOutputStream s=new FileOutputStream(out)){shot.compress(Bitmap.CompressFormat.PNG,100,s);}d.dismiss();
    }
    private TextView find(View v,String label){if(v instanceof TextView&&label.contentEquals(((TextView)v).getText()))return (TextView)v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){TextView t=find(g.getChildAt(i),label);if(t!=null)return t;}}return null;}
}
