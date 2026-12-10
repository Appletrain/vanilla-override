# HabiTrain Role Book Override API Design

> Date: 2026-07-26  
> Scope: `habitrain_core` and `vanilla_override`  
> Upstream reference: StarRailExpress 4.3.0 / `StarRailExpress-60s`

## 1. Goal

Extend the existing HabiTrain role override API so an integration mod can:

1. provide the complete right-side role-book page set for an active REPLACE;
2. preserve the upstream role book and append modification notes for an active
   MODIFY;
3. make the role-introduction banner, category and faction reflect the effective
   replacement `SRERole`;
4. restore upstream presentation immediately when the override is disabled.

The API does not let providers override banner text, faction text, icon or
colour independently. Those values continue to come from the effective role
instance so presentation cannot disagree with gameplay metadata.

## 2. Upstream Call Chain

`RoleIntroduceScreen` owns two independent presentation paths:

- `renderRightPanel()` renders the banner and calls
  `RoleUtils.getRoleOrModifierOrItemTypeName(selectedRole)`;
- `buildTabs()` constructs the right-side introduction, description, shop,
  initial-item, story, settings and related-object pages.

Consequently, replacing only translation keys or only the tab list cannot fix a
stale faction banner. Core must first resolve `selectedRole` to the currently
effective replacement and then apply provider-owned page changes.

## 3. Public API

Add server-safe page models under `com.habitrain.core.api.role.book`:

- `RoleBookPage(Component title, List<Component> paragraphs)` represents one
  scrollable page and its tab title;
- `RoleBookContent(List<RoleBookPage> pages)` represents the complete page set
  for one replacement role.

Both models defensively copy their lists, reject null elements and reject empty
content. Convenience `of(...)` factories preserve declaration order.

Extend the definition builders:

- `ReplaceRoleDefinition.Builder.roleBookContent(RoleBookContent)` is optional.
  When present and the definition is ACTIVE, these pages replace every upstream
  right-side page. When absent, the effective replacement role uses the normal
  upstream page construction.
- `ModifyRoleDefinition.Builder.roleBookAppendix(RoleBookPage)` appends one
  page.
- `ModifyRoleDefinition.Builder.roleBookAppendices(Collection<RoleBookPage>)`
  appends multiple pages in declaration order.

The stored values are immutable and exposed through
`ReplaceRoleDefinition.roleBookContent()` and
`ModifyRoleDefinition.roleBookAppendices()`.

## 4. Client Integration

Core adds a client-only adapter implementing the upstream
`RoleIntroduceScreen.DetailTab` contract. It wraps paragraphs to the current
content width, supports scrolling and preserves `Component` styling and
translations.

A client mixin performs four operations:

1. before initial filtering, rebuild `availableRoles` through the effective
   role-override filter;
2. before `buildTabs()`, resolve stale original or old replacement instances to
   the currently effective `SRERole`;
3. after `buildTabs()`, either replace all tabs for an active REPLACE with
   `roleBookContent`, or append pages for an active MODIFY;
4. when a synchronized override configuration changes, refresh the role list
   and force the normal selection-change path to rebuild tabs.

Because the banner is rendered from the resolved role instance, a replacement
Mercenary with `setNeutrals(true)` and `setNeutralForKiller(true)` is displayed
as killer-neutral without a separate banner override.

No source change is required in `StarRailExpress-60s`.

## 5. `vanilla_override` Adaptation

Add a focused role-book helper that constructs:

- complete provider-owned content for the six REPLACE roles;
- a final “修改说明” page for each of the six MODIFY roles.

The REPLACE content must describe the effective faction and the mechanics
implemented by this mod. The MODIFY appendices must describe only the deltas
introduced by this mod and must not duplicate the complete upstream
introduction.

All content is declared on the existing `ReplaceRoleDefinition` or
`ModifyRoleDefinition`; no separate event or client entry point is introduced.

## 6. Compatibility and Failure Behaviour

- Book changes apply only to entries in the ACTIVE effective snapshot.
- Conflicting, disabled or invalid definitions do not alter the upstream book.
- A REPLACE without custom content remains backward compatible.
- A MODIFY without appendices remains backward compatible.
- Empty pages/content fail fast during provider initialization.
- A selected role that cannot be resolved falls back to the upstream instance;
  the screen must not crash.
- The integration mod and core must be installed on the client because book
  page declarations and the screen mixin are client-visible.

## 7. Documentation

Update and synchronize:

- `habitrain_core/docs/API参考手册.md`;
- the API project's
  `.claude/skills/using-habitrain-role-override/SKILL.md`;
- the copies of that manual and skill shipped with the `vanilla_override`
  development project.

Documentation must explain the banner/page boundary, lifecycle, opt-in
backward compatibility, page validation and code examples for both REPLACE and
MODIFY.

## 8. Verification

Automated verification:

1. API unit tests cover REPLACE content retention, MODIFY appendix ordering and
   validation of empty/null data.
2. `habitrain_core` tests and full build succeed on Java 21.
3. The freshly built API jar replaces the local dependency in
   `vanilla_override`.
4. `vanilla_override` builds successfully on Java 21.

Manual acceptance:

1. Open the role introduction and select each replaced role.
2. Mercenary is categorized and bannered as killer-neutral.
3. Each REPLACE shows only provider-owned pages.
4. Each MODIFY keeps upstream pages and shows its modification page last.
5. Disable and re-enable entries through Mod Menu while the screen is open;
   pages and the selected effective role refresh without reopening the screen.
