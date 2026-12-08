package de.aniworld.tv;

import org.mozilla.geckoview.GeckoResult;
import org.mozilla.geckoview.GeckoRuntime;
import org.mozilla.geckoview.WebExtension;
import org.mozilla.geckoview.WebExtensionController;

final class UBlockOrigin {
    private static final String ID = "uBlock0@raymondhill.net";
    private static final String PACKAGE = "resource://android/assets/ublock_origin-1.77.4.xpi";

    private final WebExtensionController extensions;
    private WebExtension installed;

    UBlockOrigin(GeckoRuntime runtime) {
        extensions = runtime.getWebExtensionController();
        extensions.setPromptDelegate(new WebExtensionController.PromptDelegate() {
            @Override
            public GeckoResult<WebExtension.PermissionPromptResponse> onInstallPromptRequest(
                    WebExtension extension, String[] permissions, String[] origins,
                    String[] dataCollectionPermissions) {
                return GeckoResult.fromValue(
                        new WebExtension.PermissionPromptResponse(ID.equals(extension.id), false, false));
            }
        });
    }

    GeckoResult<Boolean> initialize(boolean enabled) {
        return extensions.list().then(available -> {
            installed = null;
            for (WebExtension extension : available) {
                if (ID.equals(extension.id)) {
                    installed = extension;
                    break;
                }
            }
            return setEnabled(enabled);
        });
    }

    GeckoResult<Boolean> setEnabled(boolean enabled) {
        if (installed == null) {
            return enabled ? extensions.install(PACKAGE).map(this::recordState)
                    : GeckoResult.fromValue(false);
        }

        if (isEnabled(installed) == enabled) {
            return GeckoResult.fromValue(enabled);
        }
        int source = WebExtensionController.EnableSource.USER;
        GeckoResult<WebExtension> change = enabled
                ? extensions.enable(installed, source)
                : extensions.disable(installed, source);
        return change.map(this::recordState);
    }

    WebExtension extension() {
        return installed;
    }

    private boolean recordState(WebExtension extension) {
        if (extension == null || !ID.equals(extension.id)) {
            throw new IllegalStateException("GeckoView did not return the uBlock Origin extension");
        }
        installed = extension;
        return isEnabled(extension);
    }

    private static boolean isEnabled(WebExtension extension) {
        return extension.metaData != null && extension.metaData.disabledFlags == 0;
    }
}
