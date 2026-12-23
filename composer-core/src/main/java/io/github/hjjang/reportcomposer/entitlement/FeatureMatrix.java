package io.github.hjjang.reportcomposer.entitlement;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * 테넌트별로 허용한 기능 목록.
 *
 * @author hjjang
 */
public class FeatureMatrix implements Entitlements {

    private final Map<String, Set<String>> granted;

    private FeatureMatrix(Map<String, Set<String>> granted) {
        this.granted = granted;
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean allows(String tenantId, String feature) {
        if (feature == null) {
            return true;
        }
        return granted.getOrDefault(tenantId, Set.of()).contains(feature);
    }

    /**
     * @author hjjang
     */
    public static final class Builder {

        private final Map<String, Set<String>> granted = new LinkedHashMap<>();

        public Builder grant(String tenantId, String... features) {
            granted.computeIfAbsent(tenantId, id -> new LinkedHashSet<>()).addAll(Set.of(features));
            return this;
        }

        public FeatureMatrix build() {
            Map<String, Set<String>> copy = new LinkedHashMap<>();
            granted.forEach((tenantId, features) -> copy.put(tenantId, Set.copyOf(features)));
            return new FeatureMatrix(copy);
        }
    }
}
