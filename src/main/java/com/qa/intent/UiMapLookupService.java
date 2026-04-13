package com.qa.intent;

import java.util.List;
import java.util.Map;

import com.qa.utils.TextUtils;

public class UiMapLookupService {
    private final UiMapRepository repository = new UiMapRepository();

    public UiMapLocator lookupByName(String screenName, String target) {
        String hash = repository.resolveHash(screenName);
        if (hash == null) return null;
        return lookup(hash, target);
    }

    public UiMapLocator lookupByName(String screenName, String target, List<String> aliases) {
        String hash = repository.resolveHash(screenName);
        if (hash == null) return null;
        return lookup(hash, target, aliases);
    }

    public UiMapLocator lookup(String screenHash, String target) {
        return lookup(screenHash, target, List.of());
    }

    public UiMapLocator lookup(String screenHash, String target, List<String> aliases) {
        var entry = resolve(screenHash, target, aliases);
        return entry != null ? entry.getValue() : null;
    }

    public String findResolvedTarget(String screenHash, String target, List<String> aliases) {
        var entry = resolve(screenHash, target, aliases);
        return entry != null ? entry.getKey() : target;
    }

    private Map.Entry<String, UiMapLocator> resolve(String screenHash, String target, List<String> aliases) {
        Map<String, UiMapScreen> screens = repository.loadAll();
        UiMapScreen screen = screens.get(screenHash);
        if (screen == null) {
            screen = repository.resolveByFingerprint(screenHash);
        }
        if (screen == null || screen.getElements() == null) {
            return null;
        }

        String platform = com.qa.utils.GlobalParams.getInstance().getPlatformName();

        // Tier 1: direct key match
        UiMapLocator direct = screen.getElements().get(target);
        if (direct != null) {
            return Map.entry(target, direct.resolveForPlatform(platform));
        }

        // Tier 2: alias key match
        for (String candidate : aliases) {
            UiMapLocator aliasMatch = screen.getElements().get(candidate);
            if (aliasMatch != null) {
                return Map.entry(candidate, aliasMatch.resolveForPlatform(platform));
            }
        }

        // Tier 3: normalized target match
        String normalizedTarget = TextUtils.normalize(target);
        for (Map.Entry<String, UiMapLocator> entry : screen.getElements().entrySet()) {
            if (TextUtils.normalize(entry.getKey()).equals(normalizedTarget)) {
                return Map.entry(entry.getKey(), entry.getValue().resolveForPlatform(platform));
            }
        }

        // Tier 4: normalized alias match
        for (String candidate : aliases) {
            String normalizedAlias = TextUtils.normalize(candidate);
            for (Map.Entry<String, UiMapLocator> entry : screen.getElements().entrySet()) {
                if (TextUtils.normalize(entry.getKey()).equals(normalizedAlias)) {
                    return Map.entry(entry.getKey(), entry.getValue().resolveForPlatform(platform));
                }
            }
        }

        return null;
    }

}
