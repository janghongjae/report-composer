package io.github.hjjang.reportcomposer.compose;

import io.github.hjjang.reportcomposer.entitlement.Entitlements;
import io.github.hjjang.reportcomposer.layout.BaseLayout;
import io.github.hjjang.reportcomposer.layout.LayoutOverlay;
import io.github.hjjang.reportcomposer.layout.LayoutResolver;
import io.github.hjjang.reportcomposer.layout.ResolvedLayout;
import io.github.hjjang.reportcomposer.model.ReportDocument;
import io.github.hjjang.reportcomposer.model.Section;
import io.github.hjjang.reportcomposer.section.SectionRegistry;
import io.github.hjjang.reportcomposer.section.SectionSource;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 공통 구성에 테넌트 변형과 권한을 적용해 리포트 한 부를 조립한다.
 *
 * <p>테넌트가 늘어나도 이 클래스와 섹션 구현은 바뀌지 않는다. 바뀌는 것은 변형 설정뿐이다.
 *
 * @param <S> 리포트를 만들 원본 데이터
 *
 * @author hjjang
 */
public class ReportComposer<S> {

    private final SectionRegistry<S> registry;
    private final BaseLayout baseLayout;
    private final Map<String, LayoutOverlay> overlays;
    private final Entitlements entitlements;
    private final SectionFailurePolicy failurePolicy;
    private final LayoutResolver resolver = new LayoutResolver();

    /** 섹션이 터지면 조립 전체를 실패시킨다. 격리가 필요하면 정책을 명시해 쓴다. */
    public ReportComposer(SectionRegistry<S> registry, BaseLayout baseLayout,
                          Map<String, LayoutOverlay> overlays, Entitlements entitlements) {
        this(registry, baseLayout, overlays, entitlements, SectionFailurePolicy.FAIL_FAST);
    }

    public ReportComposer(SectionRegistry<S> registry, BaseLayout baseLayout,
                          Map<String, LayoutOverlay> overlays, Entitlements entitlements,
                          SectionFailurePolicy failurePolicy) {
        this.registry = registry;
        this.baseLayout = baseLayout;
        this.overlays = Map.copyOf(overlays);
        this.entitlements = entitlements;
        this.failurePolicy = failurePolicy;
        verifyEverySectionIsRegistered();
        verifyNoTenantDuplicatesSections();
    }

    /**
     * 구성이 가리키는 섹션이 전부 등록돼 있는지 조립 전에 확인한다.
     *
     * <p>오타 하나로 섹션이 조용히 빠지는 것이 가장 나쁘다. 문서가 만들어지긴 하는데 내용이 하나 비어 있고,
     * 고객사에 나간 뒤에야 발견된다. 그래서 구성 시점에 끊는다.
     */
    private void verifyEverySectionIsRegistered() {
        Set<String> referenced = new LinkedHashSet<>(baseLayout.sectionIds());
        overlays.values().forEach(overlay -> referenced.addAll(overlay.referencedSections()));
        List<String> unknown = referenced.stream()
                .filter(sectionId -> registry.find(sectionId) == null)
                .toList();
        if (!unknown.isEmpty()) {
            throw new IllegalStateException("[composer] 등록되지 않은 섹션을 가리킵니다: " + unknown);
        }
    }

    /**
     * 변형을 얹었을 때 같은 섹션이 두 번 들어오는 테넌트가 없는지 확인한다.
     *
     * <p>치환 대상이 이미 공통에 있는 섹션이거나 순서 재지정에 같은 식별자가 두 번 들어오면
     * 같은 섹션이 두 벌 나간다. 조립기는 앞의 것만 남기지만, 그렇게 조용히 합치면
     * 설정이 틀렸다는 사실이 묻힌다. 섹션 오타와 같은 자리에서 끊는다.
     */
    private void verifyNoTenantDuplicatesSections() {
        overlays.forEach((tenantId, overlay) -> {
            List<String> ids = new ArrayList<>(baseLayout.sectionIds());
            ids.replaceAll(id -> overlay.replaced().getOrDefault(id, id));
            ids.removeIf(overlay.removed()::contains);
            List<String> duplicated = ids.stream()
                    .filter(id -> ids.indexOf(id) != ids.lastIndexOf(id))
                    .distinct()
                    .toList();
            List<String> repeatedOrder = overlay.order().stream()
                    .filter(id -> overlay.order().indexOf(id) != overlay.order().lastIndexOf(id))
                    .distinct()
                    .toList();
            if (!duplicated.isEmpty() || !repeatedOrder.isEmpty()) {
                throw new IllegalStateException(
                        "[composer] 같은 섹션이 두 번 들어오는 구성입니다. tenant=%s 치환 충돌=%s 순서 중복=%s"
                                .formatted(tenantId, duplicated, repeatedOrder));
            }
        });
    }

    public Composition compose(S source, String tenantId, DocumentHeader header) {
        if (!entitlements.knows(tenantId)) {
            throw new IllegalArgumentException(
                    "[composer] 등록되지 않은 테넌트입니다: " + tenantId);
        }
        ResolvedLayout layout = resolver.resolve(
                tenantId, baseLayout, overlays.getOrDefault(tenantId, LayoutOverlay.none()));

        List<Section> sections = new ArrayList<>();
        List<CompositionNote> notes = new ArrayList<>();
        for (String sectionId : layout.sectionIds()) {
            SectionSource<S> sectionSource = registry.find(sectionId);
            String feature = sectionSource.requiredFeature();
            if (!entitlements.allows(tenantId, feature)) {
                notes.add(CompositionNote.omitted(sectionId, "허용되지 않은 기능: " + feature));
                continue;
            }
            Section built;
            try {
                built = sectionSource.build(source);
            } catch (RuntimeException e) {
                // 섹션 하나가 터졌을 때 무엇을 할지는 호출자가 정한다.
                // 기본값은 전체 실패다. 섹션이 빠진 문서가 나가는 쪽이 더 나쁠 수 있기 때문이다.
                if (failurePolicy == SectionFailurePolicy.FAIL_FAST) {
                    throw new IllegalStateException(
                            "[composer] 섹션 조립에 실패했습니다. tenant=%s section=%s"
                                    .formatted(tenantId, sectionId), e);
                }
                notes.add(CompositionNote.failed(sectionId,
                        "조립 중 오류: " + e.getClass().getSimpleName()
                                + (e.getMessage() == null ? "" : " - " + e.getMessage())));
                continue;
            }
            if (built == null) {
                notes.add(CompositionNote.omitted(sectionId, "담을 내용이 없음"));
                continue;
            }
            sections.add(applyTenantWording(built, layout));
            notes.add(CompositionNote.included(sectionId));
        }
        return new Composition(tenantId, layout, document(header, layout, sections), notes);
    }

    private Section applyTenantWording(Section section, ResolvedLayout layout) {
        String overriddenHeading = layout.headings().get(section.id());
        Section headed = overriddenHeading == null ? section : section.withHeading(overriddenHeading);
        return TermSubstitution.apply(headed, layout.terms());
    }

    private ReportDocument document(DocumentHeader header, ResolvedLayout layout, List<Section> sections) {
        // 라벨은 말이므로 바꾸고, 값은 데이터이므로 그대로 둔다.
        // 표지 meta 값에는 대상자 이름처럼 치환되면 안 되는 것이 들어온다.
        Map<String, String> meta = new LinkedHashMap<>();
        header.meta().forEach((label, value) ->
                meta.put(TermSubstitution.apply(label, layout.terms()), value));
        // 부제는 호출자가 넘기는 자유 값이라 말인지 데이터인지 구분할 수 없다. 건드리지 않는다.
        return new ReportDocument(
                TermSubstitution.apply(header.title(), layout.terms()),
                header.subtitle(),
                meta,
                sections);
    }
}
