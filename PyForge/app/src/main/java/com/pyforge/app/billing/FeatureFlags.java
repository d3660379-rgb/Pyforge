package com.pyforge.app.billing;

/** Single gate for every feature. Core code only asks isEnabled(). */
public final class FeatureFlags {
    public static final boolean ENFORCE_TIERS = false;

    public enum Feature {
        MULTI_PROCESS(SubscriptionManager.Tier.FREE),
        SERVER_24_7(SubscriptionManager.Tier.FREE),
        AUTO_RESTART(SubscriptionManager.Tier.FREE),
        WEB_PREVIEW(SubscriptionManager.Tier.FREE),
        TERMINAL(SubscriptionManager.Tier.FREE),
        TEMPLATES(SubscriptionManager.Tier.FREE),
        EXTENDED_TELEMETRY(SubscriptionManager.Tier.PRO);

        final SubscriptionManager.Tier required;

        Feature(SubscriptionManager.Tier required) { this.required = required; }
    }

    private final SubscriptionManager subscriptions;

    public FeatureFlags(SubscriptionManager subscriptions) { this.subscriptions = subscriptions; }

    public boolean isEnabled(Feature feature) {
        if (!ENFORCE_TIERS) return true;
        return feature.required == SubscriptionManager.Tier.FREE
                || subscriptions.currentTier() == SubscriptionManager.Tier.PRO;
    }
}
