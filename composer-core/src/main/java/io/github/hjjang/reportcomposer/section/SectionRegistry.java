package io.github.hjjang.reportcomposer.section;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * 쓸 수 있는 섹션의 목록.
 *
 * <p>구성 파일이 가리킬 수 있는 범위가 여기서 정해진다.
 *
 * @author hjjang
 */
public class SectionRegistry<S> {

    private final Map<String, SectionSource<S>> sources = new LinkedHashMap<>();

    @SafeVarargs
    public static <S> SectionRegistry<S> of(SectionSource<S>... sources) {
        SectionRegistry<S> registry = new SectionRegistry<>();
        for (SectionSource<S> source : sources) {
            registry.register(source);
        }
        return registry;
    }

    public SectionRegistry<S> register(SectionSource<S> source) {
        SectionSource<S> existing = sources.putIfAbsent(source.sectionId(), source);
        if (existing != null) {
            throw new IllegalArgumentException(
                    "[composer] 이미 등록된 섹션입니다: " + source.sectionId());
        }
        return this;
    }

    /** 해당 식별자의 섹션. 없으면 {@code null}. */
    public SectionSource<S> find(String sectionId) {
        return sources.get(sectionId);
    }

    public Set<String> sectionIds() {
        return sources.keySet();
    }

    public Collection<SectionSource<S>> sources() {
        return sources.values();
    }
}
