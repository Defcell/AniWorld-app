package de.aniworld.tv;

import android.app.Activity;
import android.app.Dialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Switch;
import android.widget.TextView;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35, qualifiers="w960dp-h540dp-mdpi")
public class TvSettingsDialogTest {
    private Activity activity;
    @Before public void setup() { activity=Robolectric.buildActivity(Activity.class).setup().visible().get(); }
    @After public void close() {
        Dialog dialog=ShadowDialog.getLatestDialog();
        if(dialog!=null)dialog.dismiss();
        activity.finish();
    }
    @Test public void fixedFilterHasNoSwitchAndKeepsUpdateAction() {
        AtomicInteger action=new AtomicInteger(-1);
        TvSettingsDialog.showWithFixedFilter(activity,"aniworld.to",RemotePointer.Speed.MEDIUM,action::set,speed->{});
        Dialog dialog=ShadowDialog.getLatestDialog();View root=dialog.getWindow().getDecorView();
        assertEquals(0,countSwitches(root));
        TextView speed=find(root,activity.getString(R.string.settings_pointer_speed_summary,activity.getString(R.string.settings_pointer_speed_medium)));
        assertTrue(speed.isFocusable());
        assertEquals(-1,action.get());
        find(root,activity.getString(R.string.check_updates)).performClick();
        assertEquals(TvSettingsDialog.CHECK_UPDATES,action.get());
        assertFalse(dialog.isShowing());
    }
    @Test public void choosingSpeedReturnsToFixedFilterMenu() {
        AtomicReference<RemotePointer.Speed> selected=new AtomicReference<>();
        TvSettingsDialog.showWithFixedFilter(activity,"aniworld.to",RemotePointer.Speed.MEDIUM,action->{},selected::set);
        Dialog dialog=ShadowDialog.getLatestDialog();
        find(dialog.getWindow().getDecorView(),activity.getString(R.string.settings_pointer_speed_summary,activity.getString(R.string.settings_pointer_speed_medium))).performClick();
        find(dialog.getWindow().getDecorView(),activity.getString(R.string.settings_pointer_speed_fast)).performClick();
        assertEquals(RemotePointer.Speed.FAST,selected.get());
        View root=dialog.getWindow().getDecorView();assertEquals(0,countSwitches(root));
        assertTrue(find(root,activity.getString(R.string.settings_pointer_speed_summary,activity.getString(R.string.settings_pointer_speed_fast))).isFocusable());
    }
    @Test public void webviewStillHasItsFilterSwitch() {
        AtomicInteger action=new AtomicInteger(-1);
        TvSettingsDialog.show(activity,"aniworld.to",true,RemotePointer.Speed.MEDIUM,action::set,speed->{});
        Dialog dialog=ShadowDialog.getLatestDialog();View root=dialog.getWindow().getDecorView();
        assertEquals(1,countSwitches(root));
        Switch control=(Switch)find(root,activity.getString(R.string.settings_ad_block));
        assertTrue(control.isChecked());control.performClick();
        assertEquals(TvSettingsDialog.TOGGLE_AD_BLOCK,action.get());
    }
    private static int countSwitches(View view) {
        int count=view instanceof Switch?1:0;
        if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++)count+=countSwitches(group.getChildAt(i));}
        return count;
    }
    private static TextView find(View view,String text) {
        if(view instanceof TextView&&text.contentEquals(((TextView)view).getText()))return (TextView)view;
        if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++){TextView found=find(group.getChildAt(i),text);if(found!=null)return found;}}
        return null;
    }
}
