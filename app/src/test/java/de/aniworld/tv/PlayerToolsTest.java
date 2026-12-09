package de.aniworld.tv;

import android.app.Activity;
import android.app.Dialog;
import android.content.pm.PackageManager;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.io.File;
import java.nio.file.Files;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;
import static org.junit.Assert.*;


@RunWith(RobolectricTestRunner.class)
@Config(sdk=35,qualifiers="w960dp-h540dp-mdpi")
public class PlayerToolsTest {
    private Activity activity;
    private PlayerTools tools;
    private final List<String> commands=new ArrayList<>();
    private int pipRequests;
    private final PlayerTools.Backend backend=new PlayerTools.Backend() {
        @Override public void command(String action){commands.add(action);}
        @Override public void clearBrowserCache(PlayerTools.Completion completion){completion.done(true);}
        @Override public void pictureInPicture(){pipRequests++;}
    };
    @Before public void setup(){activity=Robolectric.buildActivity(Activity.class).setup().visible().get();tools=new PlayerTools(activity,backend,false);}
    @After public void close(){tools.close();activity.finish();}
    @Test public void remoteKeysDoNotDoubleToggleOnRepeatOrRelease(){
        assertTrue(tools.onMediaKey(new KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)));
        assertTrue(tools.onMediaKey(new KeyEvent(1,2,KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,1)));
        assertTrue(tools.onMediaKey(new KeyEvent(KeyEvent.ACTION_UP,KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)));
        tools.onMediaKey(new KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_MEDIA_FAST_FORWARD));
        tools.onMediaKey(new KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_MEDIA_REWIND));
        assertEquals(java.util.Arrays.asList("toggle","forward","backward"),commands);
        assertFalse(tools.onMediaKey(new KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_DPAD_LEFT)));
    }
    @Test public void sleepTimerPausesAllExactlyOnce(){
        tools.setSleepMinutes(15);((org.robolectric.shadows.ShadowLooper) org.robolectric.shadow.api.Shadow.extract(Looper.getMainLooper())).idleFor(Duration.ofMinutes(14));assertTrue(commands.isEmpty());
        ((org.robolectric.shadows.ShadowLooper) org.robolectric.shadow.api.Shadow.extract(Looper.getMainLooper())).idleFor(Duration.ofMinutes(1));assertEquals(java.util.Collections.singletonList("pauseAll"),commands);
        ((org.robolectric.shadows.ShadowLooper) org.robolectric.shadow.api.Shadow.extract(Looper.getMainLooper())).idleFor(Duration.ofHours(1));assertEquals(1,commands.size());
    }
    @Test public void replacingCancellingAndClosingSleepTimerRemoveOldDeadline(){
        tools.setSleepMinutes(15);tools.setSleepMinutes(30);
        ((org.robolectric.shadows.ShadowLooper) org.robolectric.shadow.api.Shadow.extract(Looper.getMainLooper())).idleFor(Duration.ofMinutes(15));assertTrue(commands.isEmpty());
        tools.setSleepMinutes(0);((org.robolectric.shadows.ShadowLooper) org.robolectric.shadow.api.Shadow.extract(Looper.getMainLooper())).idleFor(Duration.ofMinutes(60));assertTrue(commands.isEmpty());
        tools.setSleepMinutes(15);tools.close();((org.robolectric.shadows.ShadowLooper) org.robolectric.shadow.api.Shadow.extract(Looper.getMainLooper())).idleFor(Duration.ofMinutes(30));assertTrue(commands.isEmpty());
    }
    @Test public void cacheClearPreservesUpdatePackagesAndSiteFiles() throws Exception {
        File root=new File(activity.getCacheDir(),"cache-fixture");assertTrue(root.mkdirs());
        Files.write(new File(root,"thumbnail.tmp").toPath(),new byte[]{1,2,3});
        File updates=new File(root,"app-updates");assertTrue(updates.mkdir());File update=new File(updates,"verified-update.apk");Files.write(update.toPath(),new byte[]{4,5,6,7});
        File siteFile=new File(activity.getFilesDir(),"resume-fixture.json");Files.write(siteFile.toPath(),new byte[]{8,9});
        assertEquals(3,PlayerTools.cacheBytes(root));assertTrue(PlayerTools.clearCacheFiles(root));
        assertFalse(new File(root,"thumbnail.tmp").exists());assertTrue(update.exists());assertTrue(siteFile.exists());
    }
    @Test public void pictureInPictureIsOfferedOnlyOnSupportedSmartphones(){
        ((org.robolectric.shadows.ShadowPackageManager) org.robolectric.shadow.api.Shadow.extract(activity.getPackageManager())).setSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE,true);
        tools.show();Dialog dialog=ShadowDialog.getLatestDialog();assertNull(find(dialog.getWindow().getDecorView(),activity.getString(R.string.player_pip)));
        tools.close();tools=new PlayerTools(activity,backend,true);tools.show();dialog=ShadowDialog.getLatestDialog();
        TextView pip=find(dialog.getWindow().getDecorView(),activity.getString(R.string.player_pip));assertNotNull(pip);pip.performClick();assertEquals(1,pipRequests);
    }
    private static TextView find(View view,String text){
        if(view instanceof TextView&&text.contentEquals(((TextView)view).getText()))return (TextView)view;
        if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++){TextView result=find(group.getChildAt(i),text);if(result!=null)return result;}}
        return null;
    }
}
