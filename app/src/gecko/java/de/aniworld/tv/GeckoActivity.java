package de.aniworld.tv;

import android.app.Activity;
import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;


import org.mozilla.geckoview.AllowOrDeny;
import org.mozilla.geckoview.GeckoResult;
import org.mozilla.geckoview.GeckoRuntime;
import org.mozilla.geckoview.GeckoSession;
import org.mozilla.geckoview.GeckoView;
import org.mozilla.geckoview.WebExtension;
import org.mozilla.geckoview.WebRequestError;
import org.mozilla.geckoview.WebResponse;

import java.util.ArrayList;
import java.util.List;

public final class GeckoActivity extends Activity {
    private static final String HOME = "https://aniworld.to/";
    private static final int BACKGROUND = 0xff10131f;
    private static final String UBO_SETTING = "uBlockOriginEnabled";
    private static final String BROWSER_STATE = "geckoBrowserState";
    private static final int MAX_TABS = 8;

    private final List<Tab> tabs = new ArrayList<>();
    private GeckoRuntime runtime;
    private GeckoView browser;
    private StartupScreen startup;
    private View errorPanel;
    private Button retryButton;
    private RemotePointer pointer;
    private GeckoPrompts prompts;
    private UBlockOrigin uBlock;
    private WebExtension navigationExtension;
    private Tab current;
    private GeckoSession.SessionState restoredState;
    private boolean ready;
    private boolean navigationReady;
    private boolean blockerBusy = true;
    private boolean blockerEnabled;
    private boolean destroyed;
    private boolean mobileLayout;
    private FrameLayout root;
    private Runnable clearMobileBack;
    private MobileDock mobileToolbar;
    private DockBackdrop dockBackdrop;
    private AppUpdates updates;
    private int inputGeneration;

    @Override
    public void onCreate(Bundle saved) {
        super.onCreate(saved);
        mobileLayout = getResources().getBoolean(R.bool.mobile_layout);
        restoredState = saved == null ? null : saved.getParcelable(BROWSER_STATE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        buildView();
        updates = new AppUpdates(this, () -> startup.getVisibility() != View.VISIBLE && (current == null || !current.fullscreen));
        hideSystemBars();
        prompts = new GeckoPrompts(this);
        if (mobileLayout && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            OnBackInvokedCallback callback = this::onBackPressed;
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback);
            clearMobileBack = () -> getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(callback);
        }
        startup.afterFirstFrame(this::startBrowser);
    }

    private void startBrowser() {
        if (!alive()) {
            return;
        }
        runtime = GeckoRuntime.getDefault(getApplicationContext());
        uBlock = new UBlockOrigin(runtime);
        GeckoPageBridge.install(runtime).accept(extension -> {
            if (alive()) {
                navigationExtension = extension;
                navigationReady = true;
                openInitialPage();
            }
        }, error -> {
            if (alive()) {
                Log.e("AniWorld", "Could not start directional navigation", error);
                navigationReady = true;
                openInitialPage();
            }
        });
        boolean desired = mobileLayout || getPreferences(MODE_PRIVATE).getBoolean(UBO_SETTING, true);
        uBlock.initialize(desired).accept(enabled -> initialBlockerResult(enabled, null),
                error -> initialBlockerResult(false, error));
    }

    private void initialBlockerResult(boolean enabled, Throwable error) {
        if (!alive()) {
            return;
        }
        blockerBusy = false;
        blockerEnabled = enabled;
        if (error != null) {
            reportBlockerFailure(error);
        }
        openInitialPage();
    }

    private void openInitialPage() {
        if (ready || blockerBusy || !navigationReady) {
            return;
        }
        ready = true;
        Tab tab = createTab(null);
        tab.session.open(runtime);
        showTab(tab);
        if (restoredState != null) {
            tab.session.restoreState(restoredState);
            restoredState = null;
        } else {
            tab.session.loadUri(HOME);
        }
        if (!mobileLayout && !getPreferences(MODE_PRIVATE).getBoolean("controlsShown", false)) {
            Toast.makeText(this, R.string.remote_hint, Toast.LENGTH_LONG).show();
            getPreferences(MODE_PRIVATE).edit().putBoolean("controlsShown", true).apply();
        }
    }

    private void buildView() {
        root = new FrameLayout(this);
        root.setBackgroundColor(BACKGROUND);
        if (mobileLayout && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowManager.LayoutParams attributes = getWindow().getAttributes();
            attributes.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
            getWindow().setAttributes(attributes);
            root.setOnApplyWindowInsetsListener((view, insets) -> {
                boolean fullscreen = current != null && current.fullscreen;
                Insets padding = fullscreen ? Insets.NONE : insets.getInsets(
                        WindowInsets.Type.ime() | WindowInsets.Type.displayCutout()
                                | WindowInsets.Type.systemBars());
                view.setPadding(padding.left, padding.top, padding.right, padding.bottom);
                return WindowInsets.CONSUMED;
            });
        }
        FrameLayout page = new FrameLayout(this);
        root.addView(page, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        browser = new GeckoView(this);
        browser.setFocusable(true);
        browser.setFocusableInTouchMode(true);
        browser.coverUntilFirstPaint(BACKGROUND);
        page.addView(browser, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (mobileLayout) {
            mobileToolbar = new MobileDock(this, this::goHome, () -> {
                if (current != null) backInHistory(current);
            }, this::forwardInHistory);
            FrameLayout.LayoutParams dock = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(84), Gravity.BOTTOM);
            dock.bottomMargin = dp(8);
            page.addView(mobileToolbar, dock);
            if (Build.VERSION.SDK_INT >= 26) dockBackdrop = new DockBackdrop(browser, mobileToolbar);
        }
        startup = new StartupScreen(this);
        root.addView(startup, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout errors = new LinearLayout(this);
        errors.setOrientation(LinearLayout.VERTICAL);
        errors.setGravity(Gravity.CENTER);
        errors.setPadding(dp(32), dp(24), dp(32), dp(24));
        errors.setBackgroundColor(BACKGROUND);
        TextView message = new TextView(this);
        message.setText(R.string.page_unavailable);
        message.setTextSize(24);
        message.setTextColor(Color.WHITE);
        message.setGravity(Gravity.CENTER);
        errors.addView(message);
        retryButton = new Button(this);
        retryButton.setText(R.string.reload);
        retryButton.setOnClickListener(v -> reload());
        errors.addView(retryButton);
        Button home = new Button(this);
        home.setText(R.string.home);
        home.setOnClickListener(v -> goHome());
        errors.addView(home);
        errorPanel = errors;
        errors.setVisibility(View.GONE);
        FrameLayout.LayoutParams errorLayout = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        errorLayout.bottomMargin = mobileLayout ? dp(56) : 0;
        root.addView(errors, errorLayout);
        pointer = new RemotePointer(this, root);
        pointer.setActive(!mobileLayout);
        root.addView(pointer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);
    }

    private void hideSystemBars() {
        if (mobileLayout && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            boolean fullscreen = current != null && current.fullscreen;
            mobileToolbar.setVisibility(fullscreen ? View.GONE : View.VISIBLE);
            if (dockBackdrop != null) { if (fullscreen) dockBackdrop.pause(); else dockBackdrop.refresh(); }
            if (current != null && current.bridge != null) current.bridge.setToolbarInset(fullscreen ? 0 : 96);
            root.setBackgroundColor(fullscreen ? Color.BLACK : BACKGROUND);
            if (fullscreen) {
                root.setPadding(0, 0, 0, 0);
            }
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller == null) {
                return;
            }
            controller.setSystemBarsAppearance(0,
                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
            controller.setSystemBarsBehavior(
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            if (fullscreen) {
                controller.hide(WindowInsets.Type.systemBars() | WindowInsets.Type.ime());
            } else {
                controller.show(WindowInsets.Type.systemBars());
            }
            root.requestApplyInsets();
            return;
        }
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    private void updateMobileNavigation() {
        if (!mobileLayout || mobileToolbar == null) return;
        mobileToolbar.setNavigation(current != null,
                current != null && (current.canGoBack || current.opener != null),
                current != null && current.canGoForward);
        if (dockBackdrop != null) dockBackdrop.refresh();
    }

    private void forwardInHistory() {
        Tab tab = current;
        if (tab != null && tab.canGoForward && tab.session.isOpen()) {
            clearFullscreen();
            inputGeneration++;
            tab.session.goForward();
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemBars();
        } else if (pointer != null) {
            pointer.stopMotion();
        }
    }

    @Override
    public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
        if (current != null && current.fullscreen) {
            layoutFullscreen(current);
        } else if (mobileLayout) {
            hideSystemBars();
        }
    }

    private Tab createTab(Tab opener) {
        Tab tab = new Tab(opener);
        tabs.add(tab);
        tab.session.setNavigationDelegate(new Navigation(tab));
        tab.session.setContentDelegate(new Content(tab));
        tab.session.setProgressDelegate(new Progress(tab));
        if (mobileLayout) {
            tab.session.setCompositorScrollDelegate(new GeckoSession.CompositorScrollDelegate() {
                @Override public void onScrollChanged(GeckoSession session, GeckoSession.ScrollPositionUpdate position) {
                    boolean compact = tab.dockScroll.update(position.scrollY,
                            position.source == GeckoSession.ScrollPositionUpdate.SOURCE_USER_INTERACTION);
                    if (isCurrent(tab) && !tab.fullscreen) {
                        mobileToolbar.setCompact(compact, true);
                        if (dockBackdrop != null) dockBackdrop.refresh();
                    }
                }
            });
        }
        tab.session.setPromptDelegate(prompts);
        if (navigationExtension != null) {
            tab.bridge = new GeckoPageBridge(tab.session, navigationExtension, mobileLayout ? 96 : 0);
        }
        attachBlocker(tab);
        return tab;
    }

    private void attachBlocker(Tab tab) {
        WebExtension extension = uBlock.extension();
        if (extension == null) {
            return;
        }
        tab.session.getWebExtensionController().setTabDelegate(extension,
                new WebExtension.SessionTabDelegate() {
                    @Override
                    public GeckoResult<AllowOrDeny> onCloseTab(WebExtension source, GeckoSession session) {
                        if (tab.opener != null && tabs.contains(tab)) {
                            closeTab(tab);
                            return GeckoResult.allow();
                        }
                        return GeckoResult.deny();
                    }

                    @Override
                    public GeckoResult<AllowOrDeny> onUpdateTab(WebExtension source, GeckoSession session,
                            WebExtension.UpdateTabDetails details) {
                        if (!tabs.contains(tab) || !canNavigate(details.url)) {
                            return GeckoResult.deny();
                        }
                        if (Boolean.TRUE.equals(details.active) && tab.session.isOpen()) {
                            showTab(tab);
                        }
                        return GeckoResult.allow();
                    }
                });
    }

    private void showTab(Tab tab) {
        if (!isCurrent(tab)) {
            browser.releaseSession();
            current = tab;
            browser.setSession(tab.session);
            prompts.setActiveSession(tab.session);
            tab.pending = false;
            inputGeneration++;
        }
        updateErrorPanel();
        updateMobileNavigation();
        if (mobileToolbar != null) mobileToolbar.setCompact(tab.dockScroll.isCompact(), false);
        hideSystemBars();
        if (!tab.failed) {
            browser.requestFocus();
        }
    }

    private void closeTab(Tab tab) {
        if (!tabs.remove(tab)) {
            return;
        }
        if (isCurrent(tab)) {
            prompts.setActiveSession(null);
            browser.releaseSession();
            current = null;
        }
        if (tab.bridge != null) {
            tab.bridge.close();
        }
        tab.session.close();
        if (current == null && !tabs.isEmpty()) {
            Tab target = tab.opener;
            if (target == null || !tabs.contains(target)) {
                target = tabs.get(0);
            }
            showTab(target);
        }
    }

    private boolean isCurrent(Tab tab) {
        return !destroyed && current == tab;
    }

    private boolean alive() {
        return !destroyed && !isFinishing();
    }

    private void updateErrorPanel() {
        boolean failed = current != null && current.failed;
        boolean wasVisible = errorPanel.getVisibility() == View.VISIBLE;
        errorPanel.setVisibility(failed ? View.VISIBLE : View.GONE);
        if (failed) {
            startup.finish(false);
            retryButton.requestFocus();
        } else if (wasVisible) {
            browser.requestFocus();
        }
    }

    private void goHome() {
        clearFullscreen();
        for (int index = tabs.size() - 1; index > 0; index--) {
            closeTab(tabs.get(index));
        }
        preparePage();
        current.session.loadUri(HOME);
    }

    private void reload() {
        clearFullscreen();
        boolean retry = current.failed;
        preparePage();
        if (retry) {
            current.session.loadUri(current.url);
        } else {
            current.session.reload();
        }
    }

    private void preparePage() {
        inputGeneration++;
        if (!current.session.isOpen()) {
            browser.releaseSession();
            current.session.open(runtime);
            browser.setSession(current.session);
        }
        current.failed = false;
        updateErrorPanel();
    }

    private void showMenu() {
        if (mobileLayout) {
            return;
        }
        String host = current == null ? Uri.parse(HOME).getHost() : Uri.parse(current.url).getHost();
        TvSettingsDialog.show(this, host, blockerEnabled, R.string.ubo_name,
                pointer.getSpeed(),
                action -> {
                    if (action == TvSettingsDialog.TOGGLE_AD_BLOCK) {
                        toggleBlocker();
                    } else if (current != null) {
                        switch (action) {
                            case TvSettingsDialog.HOME:
                                goHome();
                                break;
                            case TvSettingsDialog.RELOAD:
                                reload();
                                break;
                            case TvSettingsDialog.CHECK_UPDATES:
                            updates.check(true);
                            break;
                        case TvSettingsDialog.OPEN_BROWSER:
                                openInBrowser(current.url);
                                break;
                            default:
                                break;
                        }
                    }
                }, pointer::setSpeed);
    }

    private void toggleBlocker() {
        if (blockerBusy) {
            Toast.makeText(this, R.string.ubo_preparing, Toast.LENGTH_SHORT).show();
            return;
        }
        boolean desired = !blockerEnabled;
        blockerBusy = true;
        uBlock.setEnabled(desired).accept(enabled -> {
            if (!alive()) {
                return;
            }
            blockerBusy = false;
            blockerEnabled = enabled;
            if (enabled != desired) {
                reportBlockerFailure(null);
                return;
            }
            getPreferences(MODE_PRIVATE).edit().putBoolean(UBO_SETTING, enabled).apply();
            for (Tab tab : tabs) {
                attachBlocker(tab);
            }
            if (current != null) {
                reload();
            }
        }, error -> {
            if (alive()) {
                blockerBusy = false;
                reportBlockerFailure(error);
            }
        });
    }

    private void reportBlockerFailure(Throwable error) {
        if (error != null) {
            Log.e("AniWorld", "uBlock Origin could not change state", error);
        }
        Toast.makeText(this, R.string.ubo_unavailable, Toast.LENGTH_LONG).show();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int key = event.getKeyCode();
        boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
        if (key == KeyEvent.KEYCODE_MENU) {
            if (mobileLayout) {
                return true;
            }
            if (down && event.getRepeatCount() == 0) {
                pointer.stopMotion();
                showMenu();
            }
            return true;
        }
        if (mobileLayout) {
            return super.dispatchKeyEvent(event);
        }
        String direction = directionFor(key);
        boolean select = key == KeyEvent.KEYCODE_DPAD_CENTER
                || key == KeyEvent.KEYCODE_ENTER || key == KeyEvent.KEYCODE_NUMPAD_ENTER;
        if (direction != null) {
            pointer.onDirectionKey(direction, down, event.getRepeatCount());
            return true;
        }
        if (select) {
            if (down && event.getRepeatCount() == 0) {
                pointer.click();
            }
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    private void call(Tab tab, String command, String argument, GeckoPageBridge.Callback response) {
        if (tab.bridge == null) {
            response.onResult(null);
        } else {
            tab.bridge.call(command, argument, response);
        }
    }

    private static String directionFor(int key) {
        switch (key) {
            case KeyEvent.KEYCODE_DPAD_UP: return "up";
            case KeyEvent.KEYCODE_DPAD_DOWN: return "down";
            case KeyEvent.KEYCODE_DPAD_LEFT: return "left";
            case KeyEvent.KEYCODE_DPAD_RIGHT: return "right";
            default: return null;
        }
    }

    private boolean clearFullscreen() {
        if (current == null || !current.fullscreen) {
            return false;
        }
        current.session.exitFullScreen();
        inputGeneration++;
        return true;
    }

    private void layoutFullscreen(Tab tab) {
        hideSystemBars();
        browser.requestLayout();
        browser.postOnAnimation(() -> {
            if (isCurrent(tab)) {
                root.requestApplyInsets();
                root.requestLayout();
                browser.requestLayout();
            }
        });
    }

    @Override
    // Phone gestures use the OnBackInvokedCallback registered in onCreate. TV uses this entry point.
    @SuppressLint("GestureBackNavigation")
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        pointer.stopMotion();
        if (clearFullscreen()) {
            return;
        }
        Tab tab = current;
        if (tab == null || tab.failed) {
            backInHistory(tab);
            return;
        }
        int generation = inputGeneration;
        call(tab, "dismiss", null, handled -> {
            if (isCurrent(tab) && generation == inputGeneration && !tab.failed
                    && !tab.fullscreen && !Boolean.TRUE.equals(handled)) {
                backInHistory(tab);
            }
        });
    }

    private void backInHistory(Tab tab) {
        if (tab != null && tab.canGoBack && tab.session.isOpen()) {
            inputGeneration++;
            tab.session.goBack();
        } else if (tab != null && tab.opener != null) {
            closeTab(tab);
        } else if (mobileLayout) {
            finish();
        } else {
            super.onBackPressed();
        }
    }

    private void openInBrowser(String url) {
        if (isHttp(url) && !SiteContentFilter.blocks(url)) {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            intent.addCategory(Intent.CATEGORY_BROWSABLE);
            try {
                startActivity(intent);
                return;
            } catch (ActivityNotFoundException ignored) {
                // A TV without a system browser can still use the in-app view.
            }
        }
        Toast.makeText(this, R.string.browser_unavailable, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        Tab tab = current;
        GeckoSession.SessionState sessionState = tab == null ? restoredState : tab.state;
        if (sessionState != null) {
            outState.putParcelable(BROWSER_STATE, sessionState);
        }
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (!prompts.onActivityResult(requestCode, resultCode, data)) {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }

    @Override
    protected void onPause() {
        pointer.stopMotion();
        if (updates != null) updates.pause();
        if (dockBackdrop != null) dockBackdrop.pause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (updates != null) updates.resume();
        if (dockBackdrop != null) dockBackdrop.refresh();
    }

    @Override
    protected void onDestroy() {
        destroyed = true;
        if (updates != null) updates.close();
        if (dockBackdrop != null) dockBackdrop.close();
        if (clearMobileBack != null) {
            clearMobileBack.run();
        }
        prompts.close();
        browser.releaseSession();
        current = null;
        for (Tab tab : tabs) {
            if (tab.bridge != null) {
                tab.bridge.close();
            }
            tab.session.close();
        }
        tabs.clear();
        super.onDestroy();
    }

    private static boolean isHttp(String url) {
        if (url == null) {
            return false;
        }
        String scheme = Uri.parse(url).getScheme();
        return "https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme);
    }

    private static boolean canNavigate(String url) {
        if (url == null) {
            return true;
        }
        return !SiteContentFilter.blocks(url) && (isHttp(url) || "about:blank".equals(url)
                || "moz-extension".equalsIgnoreCase(Uri.parse(url).getScheme()));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static final class Tab {
        final GeckoSession session = new GeckoSession();
        final Tab opener;
        GeckoPageBridge bridge;
        GeckoSession.SessionState state;
        String url = HOME;
        boolean pending;
        final DockScrollState dockScroll = new DockScrollState();
        boolean canGoBack;
        boolean canGoForward;
        boolean fullscreen;
        boolean failed;
        boolean startedWebPage;

        Tab(Tab opener) {
            this.opener = opener;
            pending = opener != null;
        }
    }

    private final class Navigation implements GeckoSession.NavigationDelegate {
        private final Tab tab;

        Navigation(Tab tab) {
            this.tab = tab;
        }

        @Override
        public GeckoResult<AllowOrDeny> onLoadRequest(GeckoSession session, LoadRequest request) {
            if (!canNavigate(request.uri)
                    || (request.target == TARGET_WINDOW_NEW && !request.hasUserGesture)) {
                return GeckoResult.deny();
            }
            return null;
        }

        @Override
        public GeckoResult<GeckoSession> onNewSession(GeckoSession session, String uri) {
            if (!isCurrent(tab) || tabs.size() >= MAX_TABS || !canNavigate(uri)) {
                return null;
            }
            clearFullscreen();
            return GeckoResult.fromValue(createTab(tab).session);
        }

        @Override
        public GeckoResult<AllowOrDeny> onSubframeLoadRequest(
                GeckoSession session, LoadRequest request) {
            return SiteContentFilter.blocks(request.uri) ? GeckoResult.deny() : null;
        }

        @Override
        public void onLocationChange(GeckoSession session, String url,
                List<GeckoSession.PermissionDelegate.ContentPermission> permissions, Boolean hasGesture) {
            if (isHttp(url)) {
                tab.url = url;
                tab.dockScroll.reset();
                if (isCurrent(tab) && mobileToolbar != null) mobileToolbar.setCompact(false, true);
                if (dockBackdrop != null) dockBackdrop.refresh();
            }
            if (tab.pending && url != null && !"about:blank".equals(url) && tabs.contains(tab)) {
                if (isCurrent(tab.opener) && session.isOpen()) {
                    showTab(tab);
                } else {
                    closeTab(tab);
                }
            }
        }

        @Override
        public void onCanGoBack(GeckoSession session, boolean canGoBack) {
            tab.canGoBack = canGoBack;
            if (isCurrent(tab)) updateMobileNavigation();
        }

        @Override
        public void onCanGoForward(GeckoSession session, boolean canGoForward) {
            tab.canGoForward = canGoForward;
            if (isCurrent(tab)) updateMobileNavigation();
        }

        @Override
        public GeckoResult<String> onLoadError(GeckoSession session, String uri, WebRequestError error) {
            if (tab.pending && tabs.contains(tab)) {
                closeTab(tab);
            }
            return null;
        }
    }

    private final class Content implements GeckoSession.ContentDelegate {
        private final Tab tab;

        Content(Tab tab) {
            this.tab = tab;
        }

        @Override
        public void onFirstContentfulPaint(GeckoSession session) {
            if (isCurrent(tab) && tab.startedWebPage && !tab.failed) {
                startup.finish(true);
            }
        }

        @Override
        public void onFullScreen(GeckoSession session, boolean fullscreen) {
            tab.fullscreen = fullscreen;
            if (isCurrent(tab)) {
                inputGeneration++;
                layoutFullscreen(tab);
            }
        }

        @Override
        public void onCloseRequest(GeckoSession session) {
            if (tab.opener != null) {
                closeTab(tab);
            }
        }

        @Override
        public void onCrash(GeckoSession session) {
            tab.failed = true;
            tab.fullscreen = false;
            if (tab.pending) {
                closeTab(tab);
            } else if (isCurrent(tab)) {
                updateErrorPanel();
            }
        }

        @Override
        public void onExternalResponse(GeckoSession session, WebResponse response) {
            if (isCurrent(tab)) {
                openInBrowser(response.uri);
            }
        }
    }

    private final class Progress implements GeckoSession.ProgressDelegate {
        private final Tab tab;

        Progress(Tab tab) {
            this.tab = tab;
        }

        @Override
        public void onPageStart(GeckoSession session, String url) {
            tab.startedWebPage = isHttp(url);
            if (tab.startedWebPage) {
                tab.url = url;
            }
            tab.failed = false;
            if (isCurrent(tab)) {
                inputGeneration++;
                updateErrorPanel();
            }
        }

        @Override
        public void onPageStop(GeckoSession session, boolean success) {
            tab.failed = !success;
            if (isCurrent(tab)) {
                updateErrorPanel();
                if (success && tab.startedWebPage) {
                    startup.finish(true);
                }
            }
        }

        @Override
        public void onSessionStateChange(GeckoSession session, GeckoSession.SessionState state) {
            tab.state = state;
        }
    }
}
