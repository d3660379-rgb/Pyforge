package com.pyforge.app.billing;

import android.content.Context;

/**
 * Tier source. v1.0: there is no paid plan. To add one, verify the purchase here
 * and set FeatureFlags.ENFORCE_TIERS to true.
 */
public final class SubscriptionManager {
    public enum Tier { FREE, PRO }

    private final Context context;

    public SubscriptionManager(Context context) { this.context = context.getApplicationContext(); }

    public Tier currentTier() {
        String saved = context.getSharedPreferences("billing", Context.MODE_PRIVATE).getString("tier", "FREE");
        return "PRO".equals(saved) ? Tier.PRO : Tier.FREE;
    }
}
