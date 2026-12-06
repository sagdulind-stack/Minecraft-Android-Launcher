package com.minecraft.launcher.core.marketplace;

/**
 * Documents the safe Marketplace boundary. No private Minecraft app storage,
 * DRM keys, encrypted assets or undocumented endpoints are accessed here.
 */
public final class MarketplaceImportPolicy {
    public enum Decision { ALLOW_USER_SELECTED_UNPROTECTED_FILE, REJECT_PROTECTED_OR_INACCESSIBLE_CONTENT }

    private MarketplaceImportPolicy() {}

    public static Decision evaluate(boolean selectedThroughSystemPicker,
                                    boolean readableByThisApp,
                                    boolean publisherAllowsServerTransfer,
                                    boolean protectedOrEncrypted) {
        if (selectedThroughSystemPicker && readableByThisApp && publisherAllowsServerTransfer && !protectedOrEncrypted)
            return Decision.ALLOW_USER_SELECTED_UNPROTECTED_FILE;
        return Decision.REJECT_PROTECTED_OR_INACCESSIBLE_CONTENT;
    }
}
