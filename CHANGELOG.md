# Changelog

SweetCherry'deki kullanıcıya dönük önemli değişiklikler bu dosyada kaydedilir.

## [Unreleased]

- Add a full-screen reading-image preview with annotation, original-tab and close controls; return from annotation to the originating note or gallery.
- Remove the stray snapshot button caused by the ambiguous `button` fragment selector.


- Make URL snapshot menu actions respond to delegated icon/label clicks, place them directly after subtree duplication, and refresh cached action scripts.
- Open inline title editing by clicking the heading or pressing Enter/Space, retaining permission checks and text selection.


- Fix URL-reader title/control wrapping in narrow tree, split and mobile panes; keep snapshot progress and errors visible outside the closed menu.
- Add explicit `URL | Caption` source titles, preserving spaces in file paths and inline icon placeholders while retaining older remote captions.


- Include stored URL notes in URL Contents and show a lightweight stored-text presence column.
- Add confirmed, independent URL snapshot children with source timestamps, copied objects and the copy-of-remote tag, atomically fetching/storing an empty source first.
- Support remote URL title captions in reader headings while retaining raw names in editors, and normalize repeated blank lines before storing imported snapshots.

## [1.16.0] - 2026-12-01

- Added editable Word (.docx) and LibreOffice Writer (.odt) node/branch exports through the shared PDF options wizard, including embedded images and symbols, native tables, bookmarks, linked contents and page options.
- Added CherryTree-compatible italic, underline and strikethrough node-title flags alongside bold, preserving combinations and unknown bits without changing the CTB schema.
- Added independent Any/Yes/No title-style filters to advanced search, saved searches and virtual saved-search branches.
- Added a Shared nodes page and separate superscript ref/orig markers that do not conflict with title styles, tags or inline symbols.
- Added URL Contents discovery and automatic reveal of the selected node in the tree without changing content focus or scroll.
- Added explicit, confirmed Update from URL snapshots for read-only URL nodes, importing static text, PNG-normalized images and native tables with revision checks and atomic replacement.
- Added a configurable Web User-Agent override, defaulting to the requesting browser, and scoped ADMIN localhost/LAN access for explicit URL previews/imports.
- Added root-confined ADMIN local file and directory previews with native Windows/Unix paths, file URLs and a default application working-directory root.
- Strengthened HTTP target validation at the request boundary by binding the request host to immutable checked DNS addresses and rechecking the active access scope; added SSRF regression coverage.
- Grouped gallery menu entries, renamed/repositioned the Tabulator view and added icons to node export actions.
- Preserved the existing patched-Java packaging policy and verified inclusion of the new feature guides in release distributions.

## [1.15.0] - 2026-11-26

- Added in-place plain-text, code, Markdown, HTML and rich-text editors inside the `/tree` content pane.
- Preserved reading preferences and scroll position when returning from editing, with independent split-pane editing and unsaved-change guards.
- Grouped crowded application, view and reader-preference menus into click-to-open sections suitable for keyboard and narrow-screen use.
- Added portable clipboard snapshots of loaded images, tables and codeboxes that paste as fresh objects, including into another rich-text editor.
- Added Delete/Backspace, Cut and paste-over-selection for object-containing selections when Allow object deletion is enabled, sharing text undo/redo history.
- Added confirmed retrieval of public images within pasted HTML while retaining the order of text, images and tables.
- Added local WebP, GIF, BMP, TIFF and WBMP decoding alongside PNG and JPG/JPEG, with new CTB images normalized to static PNG.
- Removed the former 8-image web-import and 10-new-object image caps while retaining byte, pixel and time budgets.
- Updated CI and Windows bundling to require security-patched Java, including the November 2026 CVE-2026-114938 fix.
- Replaced mismatched Maven wrapper scripts with Apache Wrapper 3.3.4 `only-script` launchers and checksum-verified Maven downloads.


## [1.14.0] - 2026-11-25

- Added a remembered reading layout with compact icon buttons and independent visibility controls for the main menu, node title, breadcrumbs, backlinks, node actions and split-pane controls.
- Added independently switchable tree node IDs and dates with configurable zero padding, date formatting and creation/modification timestamps.
- Added quick editing of node names and CherryTree icons with a searchable icon chooser and smaller symbol, save and cancel controls.
- Added clearer shared-node and master-node styling plus clipboard actions for node IDs and node text.
- Added a confirmed Empty Trash action that processes all trash entries together while preserving shared content outside the trash.
- Added an optional DailyTopicTracker bridge for viewing and editing dated topic entries, statuses and notes from linked SweetCherry nodes.
- Added DTT topic descriptions, category/group links, recurrence information, latest completion dates and predicted dates to the node panel.
- Added full and incremental DTT topic imports that preserve the group/category hierarchy and create topic-linked CTB nodes.
- Added tenant-wizard DTT connection settings and separate connection tests for the SweetCherry database and the DTT bridge.
- Made saved searches portable with the application folder and added non-overwriting migration for legacy preference files.
- Updated the Windows launcher to prefer an adjacent runtime and fall back to compatible 64-bit system Java 17 or newer.
- Removed launcher and run-script port overrides so external YAML controls HTTP/HTTPS endpoints, with a desktop protocol/port prompt when no external port is specified.
- Added preserved saved-filters and backup directories, a local launcher build helper and expanded packaging and PowerShell checks.

## [1.13.0] - 2026-11-21

- Added a read-only multi-page Draw.io attachment viewer with page selection, fullscreen, scrolling, zoom, page fit and horizontal fit.
- Improved Draw.io compatibility with generated root/layer IDs, ports and blank pages, and added localized parsing diagnostics.
- Added configurable diagram size, page, cell and XML limits through YAML and System settings.
- Preserved supported label wrapping, alignment, line breaks and foreground/background colors.
- Bundled local stencil and icon libraries with configurable families, including networking, Cabinets and EIP definitions.
- Added meaningful, hideable missing-shape/image labels and optional administrator-provided PNG/JPEG replacements.
- Made wheel zoom follow the pointer, and enabled validated internal-page and external HTTP/HTTPS links.
- Added a filtered picker for Unicode characters, CherryTree icons and installed Font Awesome styles, with copy and insertion actions.
- Added display-only icon markers in node names and rich-text content, including maps, graph labels, lists and PDFs.
- Removed recognized icon markers from generated export filenames while preserving stored CTB names and export contents.
- Added remembered editor text zoom, end-of-content startup and blank writing space below the final line.
- Reorganized rich-text history, alignment, object-safety and other tools into more compact groups.
- Fixed Windows CRLF library tests and binary font resource copying during Maven packaging.
- Added an optional external replacement-folder template, bundled diagram examples and release checks for offline resources and private-file exclusion.

## [1.12.0] - 2026-11-20

- Added attachment text previews with encoding selection and syntax highlighting, paged hex views, and ZIP/TAR/TAR.GZ archive listings.
- Added remembered linked-content views that embed internal-link targets inline, with an option to hide source labels.
- Added title-contains search with selectable node paths and IDs to the internal-link and Move to dialogs.
- Added PDF options for linked-node content and continuous output, with linked content rendered inline without source labels.
- Added automatic readiness detection that reopens SweetCherry after a restart.
- Added persistent, independent confirmation toggles for node creation, duplication and deletion.
- Added configurable node-content backgrounds through YAML, System settings and an instant color picker.
- Localized import file selectors and preserved intentional leading blank lines in rich-text content.
- Added keyboard navigation in the node tree and retained navigation focus after moving a node.
- Added automatic icon filtering when the selected category changes.
- Added in-place node-title editing and reorganized the content toolbar for quicker access.
- Added scheduled-backup status, schedule removal and a button to enable automatic backups for the active database.
- Added split view for reading two nodes side by side.
- Added saved searches as virtual tree branches, enabled by default.
- Added read-only web bookmark nodes with sanitized page previews and an external-open link.
- Added image annotations with shapes, arrows, freehand drawing, undo/redo and confirmed PNG replacement for PNG, JPEG and BMP sources.
- Added confirmed sorting of immediate child nodes by name, creation date or modification date in either direction.
- Added original image dimensions, megapixel counts, source format, color depth and alpha-channel information to the gallery.
- Documented how to build the Windows launcher locally without GitHub Actions.

## [1.11.0] - 2026-11-17

- Add read-only Word (.docx/.doc) and Excel (.xlsx/.xls) attachment previews with bounded text/table/grid rendering and original-file downloads; Excel formulas show saved results without evaluation.
- Group and filter the icon catalogue by editable categories and readable names, preserving CherryTree icon IDs.
- Add Datasources → Database info with metadata statistics and a read-only broken internal-link report for missing targets/anchors and invalid links.
- Show a configurable tag indicator in the node tree, actual tags on hover and selected-node tags in the workspace status bar, including shared nodes.
- Add tag-based Tasks (TODO), open/completed/all filters and guarded completion/reopening through exact `todo`/`done` tags.
- Add node-linked reminders with date/time-zone/note forms, upcoming/overdue lists, search, pagination and guarded completion/cancellation/reopening. Preserve source note content and store records in a protected REMINDERS helper node.
- Add annual recurrence with explicit February 29 handling, occurrence completion and an in-page visual/audio alarm panel with dismissal, ten-minute snooze and browser receipt de-duplication.
- Add reminder, alarm-panel and sound enable/disable settings, all enabled by default, and persist browser mute/stop preferences across navigation. Hide disabled feature controls and preserve stored records.
- Add a text filter to System settings, searching descriptions, YAML keys and values while retaining hidden fields in saved submissions.

## [1.10.0] - 2026-11-15

- Add exact, case-sensitive node-tag filtering to the image gallery, combined with text search and preserved across sorting/pagination.

- Add a read-only codebox gallery with bounded previews, syntax filtering/highlighting, wrapping, copying and complete source downloads.
- Replace attachment BLOB-loaded lists with paginated metadata queries, filename filtering, name/byte-size sorting and source-guarded single-file downloads in desktop/mobile layouts.

- Add a read-only table gallery with lazy previews, a larger source-guarded viewer, plain-text cells, fixed column widths and permanent 1 px borders; expose bounded display settings in YAML and System settings.

- Add a read-only image gallery with paginated metadata search, bounded lazy thumbnails, a responsive keyboard-operated viewer, optional metadata and original downloads guarded against stale database selections.

- Add optional CTBLOGS history for maintained content/property/tag/move/bookmark writes, with daily rotating ledgers, lossless chunked before/after text and embedded-object manifests.
- Add source-guarded history inspection and complete text/source/JSON downloads; audit failures roll back the covered edit. Managed history is protected and excluded from normal recent/search/calendar lists.


- Allow multiple PNG/JPEG files to be selected together in the rich-text editor, inserted vertically at the caret as one undoable edit while retaining upload limits and protected-object checks.


- Add an optional, reversible TRASH BIN that preserves occurrence IDs, content, attachments, bookmarks and shared links without changing the CTB schema.
- Add reviewed restore and separately confirmed permanent deletion, with source/revision checks, streamed content fingerprints for permanent deletion and transactional rollback.


- Make desktop tree rows more compact, with configurable label font size and vertical padding.
- Add parent metadata and database-side sorting to created/modified timelines and parent sorting to advanced search.
- Add reviewed, atomic batch moves and additive single-tag updates for explicit advanced-search selections.


- Add parent names, created/modified dates and server-validated full-result sorting to Tags, defaulting to newest created first. Hide extra columns on mobile and preserve filters during sorting/pagination.
- Add a reusable quick tag editor to Tags rows and the reader toolbar, with explicit shared-master feedback, current-source/CSRF/admin/writable checks, stale-revision protection and tag-only atomic updates. Open advanced Properties/parent links in new tabs.

## [1.9.0] - 2026-11-13

- Remove browser-side XML reparsing from wiki-link preflight; pass serialized XML directly to the hardened server reader and retain encoded-markup regression coverage.

- Resolve rich-text [[name]] / [[name|label]] expressions into ordinary CherryTree internal links on save, with breadcrumb/ID selection for duplicate names, explicit keep-as-text review for unresolved names, persistent escaping and transactional target revalidation. Preserve formatting and embedded-object positions.
- Move Connection Map above Mind Map 1 in the view menu and use the same diagram icon.

- Add an offline, read-only focused connection map using Cytoscape.js: incoming/outgoing internal links, optional hierarchy, shared occurrences, content preview, accessible navigation list and focus history. Keep bounded tenant/view-scoped derived indexes with rescan and partial-result warnings; retain the CTB schema.

- Add an opt-in application-wide dark theme, keeping the existing light appearance by default and preserving authored note colors on light content paper. Configure it through application.yml or the administrator settings form after restart.
- Expose validated language, home activity, initial tree width, calendar/day-preview, folder-export and record-layout settings in the existing safe YAML editor, with localized choices and numeric bounds.

- Allow explicitly confirmed Rich Text conversion to Plain Text, Markdown, HTML or another supported syntax. Preserve readable text, table cells, codebox text and link targets; remove embedded objects atomically, reject stale content and clarify data loss before saving. Improve the Node Properties layout on narrow screens.

- Add a localized daily calendar with chronological responsive note cards, bounded text previews, attachment/image/table/codebox counts, day navigation and existing tag filters/date editing. Configure preview characters/lines and day-entry limits in application.yml; retain metadata-only month/week reads.

## [1.8.1] - 2026-11-13

- Upgrade to Spring Boot 4.1.2 and its compatible Spring Framework, Security, Hibernate, Tomcat and Jackson stack while retaining Java 17. Update reviewed HTTP, logging and expression-library dependencies; preserve older backup manifests and saved filters.
- Harden YAML settings parsing, JDBC driver/URL registration, local SQLite file handling, web-import DNS pinning and redirect checks. Apply a common export-folder boundary to creation, listing, download and deletion; select search ORDER BY clauses from fixed options.
- Sanitize pasted rich text through bundled offline DOMPurify before CTB conversion. Set appropriate HttpOnly, SameSite and transport-dependent Secure attributes on the view preference cookie.
- Add CherryTree-compatible node/subnode search-exclusion properties and show read-only, bookmark and exclusion status icons in content headers and compact tree badges.
- Localize all stale-session overlay messages in English and Turkish. Add SECURITY.md with private vulnerability reporting guidance and include it in application packages.
- Refresh the packaged dependency licence inventory and verify its runtime-JAR hashes before Windows bundling.
- Run the JavaScript regression suite with Node.js 24 in both Windows/Linux CI and the Windows distribution workflow before packaging.

## [1.8.0] - 2026-11-11

- Create an empty SQLite CTB in CTBDATA together with a new tenant connection, with portable filename validation, file/config-reference collision checks, current schema initialization and cleanup on save failure.

- Localize data-source upload and session information pages, including upload outcomes and debug labels, and correct session timestamp formatting; add close controls to both quick mind maps, keeping Markmap close available in page-filling mode.

- Import ZIP folder/file trees through a localized preview/confirm wizard, appending new roots with canonical syntax/icon detection, optional extension removal, bounded binary attachments and oversized-file metadata. Guard writes with tenant/admin checks and one transaction.

- Render HTML-syntax notes with jsoup sanitization and sandboxed readers; add an HTML shortcut in Node Properties and a source/live-preview editor with formatting tools, history and recovery. Preserve original HTML source in CTB storage.

- Import Freeplane/FreeMind MM files through a localized, reviewed upload into a new final root branch; preserve hierarchy, readable notes/details, direct title styling, dates and SweetCherry icon references, with atomic writes and explicit conversion limits.

## [1.7.0]

- Add an optional balanced two-sided Markmap layout using measured subtree geometry; preserve the default rightward layout, readable text, node actions and per-branch folding.

- Localize quick Markmap/Mermaid and quick-content pages; add an optional page-filling Markmap canvas toggle with Escape restoration.
- Stop hyperlink inheritance at the right edge in the rich-text editor, including composition input, and add one-click link dismissal with undo/redo while preserving text and formatting.

- Add hover/focus/touch child creation to Markmap with a name-only dialog, existing guarded quick-note writes, exact shared-occurrence parent IDs and refresh/reveal after confirmed save.

- Refresh bundled demo/quick-start connection defaults and icons; make quick-start examples writable for editing practice. Translate the Turkish rich-text edit menu label as Zengin Metin.


- Publish a Java-free all-OS portable ZIP, Windows x64 setup with Java, clearly named third-party licences ZIP and lowercase checksums; keep build metadata inside the application packages.

- Download custom single-record HTML layouts as offline A4 PDFs with embedded fonts/images, safe print CSS and page totals.

- Add customizable single-record HTML layouts stored as Plain Text nodes under `_views`, bounded text-node placeholders, a configurable server-rendered clock, shared field diagnostics and confirmed example creation. Render sanitized layouts in an isolated frame without changing the CTB schema or existing report routes.

- Unify ordered custom-list fields across HTML list/table, landscape PDF and XLSX; distinguish missing, empty and ambiguous child fields, diagnose repeated definitions, add record search/incomplete filtering and a Today shortcut, and replace blinking markers with static localized statuses. Preserve exact whole-field tag membership and the CTB schema.

- Add localized custom-list setup/help with global and per-connection names, explicit definition status and confirmed missing-node creation; add editor TAB/symbol buttons and trim boundary whitespace/invisible characters from authored node names.

- Add reviewed, atomic database-wide tag rename/removal for ADMIN writable connections, exact token matching, merge de-duplication, Modified tracking and commit-only per-node audit logs.

- Export a selected occurrence/subtree as a UTF-8 text ZIP with nested directories, safe collision handling, bounded temporary-file output and shared-occurrence hierarchy. Preserve code/Markdown source; flatten rich text without binary attachments. Consolidate PDF/CTB/Freeplane/text ZIP under Export in both readers.

## [1.6.0]

- Add consistent full file-based CTB snapshots using the SQLite Online Backup API, integrity checks, SHA-256, record counts, downloads and recovery into a separate read-only working copy; leave source databases unchanged.
- Add opt-in scheduled backups for explicitly selected connections, physical-source alias grouping, sequential jobs and retry backoff. Apply optional retention only after a successful automatic backup; protect manual/legacy backups and working copies.
- Add reviewed single/bulk backup deletion with short-lived, single-use session confirmation and checksum/usage protection; report deleted/skipped files explicitly.
- Add Created/Modified activity lists with styled, clickable occurrence breadcrumbs and configurable minimum counts; open the latest modified node after database selection by default in bundled YAML, with an opt-out.
- Fill desktop editor panes with the available viewport, remove nested writing-area scrolling, keep the rich-text caret visible, compact recovery controls and align Markdown source/preview. Add searchable code-language icons and a Markdown shortcut in Node Properties, retaining syntax locks.
- Resolve PDF translations through Spring messages and fall back to a generic code icon when a language-specific resource is missing.

## [1.5.0]

- Redesign advanced POST search with title/raw-content all-word, any-word and phrase matching; exact-tag ANY/ALL filters, searchable tag/icon choices, sortable SQL pagination, occurrence breadcrumbs and compact date columns. Retain raw node.txt filtering and current-page PDF export.
- Add private per-user/source saved filters outside CTB, preserving earlier presets and rejecting stale preference updates.
- Add on-demand incoming-link panels in desktop/mobile readers, distinguishing exact/shared target occurrences; bound content scans and report incomplete results. Restore independent tree-content scrolling around the panel.
- Extend CherryTree icon identities through ID 263 and include the 18 original/converted icon pairs; keep existing IDs and code-language mappings unchanged.
- Show node Created dates alongside Modified dates in bookmarks; keep mobile dates within the existing name column.
- Ignore only the three root runtime YAML copies in Git, retaining source configuration files.

- Add title-based Quick switch with styled shared-occurrence results and a slash shortcut; add transactional Quick note capture in plain text/Markdown, searchable parent selection and per-source remembered destinations.

- Initialize missing external YAML before startup without overwriting existing configuration; default fresh readers to the desktop tree and use Greenwich astronomy defaults. Add local launcher password copying, first-use login guidance and one-time generated-password console hints. Add detached Linux desktop launching and per-user shortcuts; use an unprivileged default main port.

## [1.4.0]

- Render Markdown-syntax nodes with safe HTML across node/calendar/template/PDF views; extend the source editor with Markdown tools and preview while retaining history and recovery drafts.

- Add weekly/monthly Created-date calendars, optional tag filters, mobile day lists, content dialogs and guarded timestamp editing with Modified tracking.

- Browser-local recovery drafts for both editors; failed saves keep unsaved content open.

- Add editable node tags with an on-demand searchable multi-select picker, exact de-duplication on property save, compact property layout, and a read-only Tags view with ANY/ALL matching, shared-occurrence navigation and explicit original-property editing.

- Add a read-only Internal Links report under View Mode with source/target occurrence navigation, breadcrumb tooltips, validity/anchor diagnostics, statistics, search and pagination; inspect rich text and object links without loading image BLOBs.

- Add/edit rich-text internal links by occurrence ID or exact selected-title matches, with styled target choices, existing-anchor selection, save-time target checks and undo/redo.

## [1.3.0]

- Add and edit embedded codeboxes in the rich-text editor with searchable language icons, atomic saves and undo/redo.

- Translate object browsing pages and handle empty object lists. Render CherryTree LaTeX attachments offline with JLaTeXMath as web PNGs and PDF vector outlines, with PNG/source fallback and unchanged editor storage. Include library/font notices.

- Translate CTB export results and node-info booleans/content categories; keep the raw rich-text flag row in a Thymeleaf comment.
- Add optional plain-text content notes to Freeplane/FreeMind export, including link targets and text representations of objects without reading image/attachment BLOBs.

- Add reader-safe Go to Node ID navigation with clipboard and filtered bookmark shortcuts. Translate exported-file actions/results, provide a return link after deletion, and confirm each CTB export before submitting.

- Wrap every CTB export in a dated, bold source container. Remap internal links within the exported branch and redirect missing/excluded targets to a rich-text report, preserving copied content timestamps and shared hierarchy.

- Filter Move to bookmark shortcuts by title; compact bookmark date/order columns and headings without wrapping drag handles.
- Remember only the desktop tree-pane width across tabs, add `myapp.tree.default-width` (600 px), and expand its range to 20–1900 px within the available viewport. Other splitters retain their existing behavior.

- Choose a Move to parent from styled bookmark shortcuts, retaining each real/shared occurrence ID and requiring explicit Move confirmation.

- Add a clipboard-paste icon beside the Move to parent-ID field without widening the dialog; validate numeric clipboard text and explain manual-paste fallback when access is unavailable.

### Validation

- The maintainer confirmed the new features manually and reported successful GitHub Actions on feature commit `cd1f7f26fccad968f2c8f07ce8fcde34aff9d627` (513 Java tests in Actions; 515 locally, all passing). The count difference alone does not establish a defect; local test reports/source files must be compared to identify it.
- Relevant editor JavaScript tests and Chromium desktop/mobile viewport checks passed during implementation. Two existing duplication JavaScript test failures were reproduced against the unchanged baseline; they are not included in the passing editor subset.
- Windows release packages must be rebuilt and checked from the final `v1.3.0` tag. See `documentation/releases/v1.3.0.md` for changes, upgrade notes and limitations.

## [1.2.0]

- Import exported CTBs into the active writable SQLite, PostgreSQL or InnoDB MySQL/MariaDB database after a count preview and confirmation. Remap tree/content/object/bookmark IDs and internal node links; preserve hierarchy, shared groups and timestamps; roll back failed writes.
- Make CTB import byte/record limits configurable. Show measured sizes/counts and offending internal links with source IDs, titles, fields and missing target IDs before writing.
- Add **Move to** after Delete in desktop/mobile readers: choose a parent occurrence ID, retain the subtree, append it last, and reject self/descendant/stale destinations. `0` selects the database root.
- Add Save and continue to both editors; reload the saved revision before further editing.
- Add configurable database icons across trees, connection selectors and applicable mind-map roots; fix wizard binding and add a searchable illustrated icon picker.
- Sort CTB selection choices by newest filesystem modification time, followed by other sources alphabetically. Sort the tenant table by display name and show CTB modification dates.
- Place the node title/icon below breadcrumbs and buttons; move rich-text tools into a resizable desktop sidebar and a mobile drawer while preserving selection. Make rendered table borders visible.
- Decode Windows SQLite file URIs correctly, including encoded spaces and Turkish characters; remove excess space above node content.

- Use browser language unless an initial language is configured; complete node-properties translations, add mobile navigation help and a distinct empty-content notice.
- Fix object IDs on HTTP clients without randomUUID; recognize PNG/JPEG cloud files with missing MIME types and explain upload failures separately.
- Prefer HTML in the explicit clipboard action where supported, handle mobile beforeinput paste data, and explain HTTP/plain-text clipboard limitations.

- Read clipboard PNG/JPEG file items as well as files; add an explicit permission-based clipboard image button.
- Add a separate, reviewed public-URL rich-text import with bounded PNG/JPEG downloads, plain tables, atomic undo/redo, and no CTB write before Save. Restrict network targets and preserve the existing HTML paste flow.

- Add persistent node-content zoom controls to View Mode.
- Group rich-text tools, add list characters and selected-URL linking, and allow resizing the editor.
- Add plain-text undo/redo and unsaved-change protection to both editors; move Save/Cancel above editing controls.

- Add recent-node navigation, configurable timeline row counts, node icons and metadata drawers; share desktop/mobile database welcome links.
- Add touch/mouse/keyboard bookmark ordering with stale-page protection and modification-date updates.
- Resolve Actuator app.version from artifact build metadata even when external YAML contains an unresolved Maven token.

- Make node modification dates consistent across content editing, property saves, moves, creation, bookmarks and shared-node operations; preserve timestamps on no-op content saves and CTB exports. See `documentation/tr/node-timestamps.md` for the rules and manual checks.

### Validation

- Maintainer reported 471 passing Java tests and manual move/subtree checks on the final feature commit. Relevant move-control JavaScript tests and Chromium desktop/mobile viewport checks also passed during implementation.
- Windows packaging is rebuilt from the release tag before publication. Existing limitations and upgrade precautions are listed in `documentation/releases/v1.2.0.md`.

## [1.1.0]

### Added

- Bundled unchanged Turkish/English CTB quick-start guides with read-only connection definitions.
- Clickable line-leading checkbox cycle in visual rich-text editing and a 33-tilde separator button in both text editors.

- Tenant configuration wizard for creating/editing connections and opening an existing CTB in place. Desktop users can select a local/network-share file on the machine running SweetCherry; no CTB upload or copy is implied.
- ADMIN web editor for selected non-security application settings, plus confirmed restart.
- Desktop YAML editor for local configuration files, masked secret fields, and creating an external override when needed.
- Tenant-specific Hibernate routing and SQL compatibility for SQLite, MariaDB/MySQL and PostgreSQL; database changes no longer require a global YAML dialect change.
- Searchable, illustrated icon selectors with selected-icon summaries, combined no-icon filters, and translated title-color names.

### Fixed

- Open the application folder directly with Explorer on Windows, bypassing shell file associations.

- Detect MariaDB behind MySQL Connector/J, preserve its version and avoid incompatible optional keyword metadata queries; enable portable identifier quoting.
- Use qualified object columns when reading rich-text objects and numeric 0/1 flags after deleting objects, including PostgreSQL.
- Give node creation UNION subqueries an alias required by MariaDB; include shared-only IDs when reserving a new node ID.
- Handle intentionally closed/unstarted tenant pools in health checks without opening them. Failures in running pools still report DOWN.
- Show safe, translated connection-failure explanations and concise logs while retaining the previous tenant selection.
- Redirect database-dependent list pages to source selection before querying when no tenant is selected; validate malformed, negative and oversized parent IDs.
- Accept safe export filenames containing tenant display-name punctuation. Copy into an active collection CTB through the existing transaction connection to avoid self-export locking.
- Check old SQLite CTB schemas before selection. Add missing children.master_id only with explicit custom.allowLegacySchemaUpgrade permission and ADMIN selection; unsupported changes are not performed.
- Highlight active tenants and writable/authentication settings with translated labels; add missing System-menu icons and remove a spurious background-image request.
- Keep routine search/table HTML diagnostics behind myapp.debug; preserve POST/binding search and raw node.txt filtering.

### Validation and limitations

- Maintainer reported 393 passing tests and manual checks on SQLite, MariaDB and PostgreSQL for browsing, editing, shared-node operations, exports and the changes above.
- Windows bundled-package validation is performed separately on the final release tag; source test success does not certify a not-yet-built installer.
- Automatic backups are not provided. A synchronization target can be overwritten by subsequent synchronization; avoid editing it while another application writes to it.
- An isolated MariaDB 1020 record-change conflict remains a follow-up observation if it recurs; no automatic retry or isolation weakening was added.

## [1.0.0] - 2026-10-08

### Added

- Java 17 içeren Windows x64 installer ve portable ZIP; masaüstü kontrol penceresi, tepsi menüsü, başlangıç durumu ve kapatma kontrolleri.
- İngilizce ve Türkçe son kullanıcı kurulum kılavuzları; HTTP/HTTPS, Caddy/proxy ve yerel/uzak erişim belgeleri.
- Masaüstü ve mobil okuma, yer işaretleri, düğüm taşıma/çoğaltma ve gerçek/paylaşımlı düğüm altında kardeş/alt düğüm oluşturma.
- Zengin metin düzenleme; resim ve dosya yükleme/panodan resim, dış bağlantı ve tablo düzenleme, web sayfasından biçimli yapıştırma, nesne silme.
- Markmap/Mermaid haritaları; Freeplane/FreeMind ve isteğe bağlı CherryTree ikon ZIP'i.
- Düğüm/alt ağaç PDF; gömülü fontlar, bağlantılar, hiyerarşik PDF navigasyonu, içerik tablosu ve oturumda hatırlanan sayfa/nesne seçenekleri. Şablon tablosu PDF çıktısı.
- Düğüm ve alt ağaç için ortak veya yeni CTB'ye dört aktarma seçeneği; paylaşımlı konumların hiyerarşisi ve desteklenen master eşlemeleri.
- Tenant yapılandırması indirme/silme onayları; dosya yokken SQLite'ın boş veritabanı oluşturmasını engelleme ve bağlantı havuzlarını kapatma.
- İsteğe bağlı çevrimdışı astronomi widget'ları ve konum/zaman ayarları.

### Changed

- Uygulama adı SweetCherry; sürüm 1.0.0. Varsayılan dinleme adresi 127.0.0.1.
- Java 17 tabanı ve güncellenmiş bağımlılıklar; Windows dağıtımı GitHub Actions ile oluşturulur.
- Yavaş bağımlılık/lisans raporları ayrı Maven profillerine taşındı.
- Otomatik yedek alınmadığı açıklandı; ilk hesap parolaları uygulama klasöründeki dosyada üretilir.

### Fixed

- Paylaşımlı düğümlerin gösterim, taşıma, çoğaltma, silme, oluşturma ve export hiyerarşileri.
- Düğüm silindikten sonra komşu düğüme geçiş; eksik düğümün oturum süresi dolmuş gibi gösterilmesi.
- Veri kaynağı kapanırken dosya kilidinin bırakılması; silinmiş/eski tenant seçiminde anlaşılır dönüş.
- Mobil/masaüstü toolbar düzeni, bookmark konumları, resimli ikon seçimi ve arama formunda yinelenen filtreler.
- Güvenilir proxy üzerinden HTTPS/çerez davranışı, hassas ayar değerlerinin gösterilmemesi ve sade hata/404 sayfaları.

### Known limitations

- SweetCherry otomatik yedek almaz. İki uygulamadan aynı CTB'ye eşzamanlı yazmayın.
- İçerik araması saklanan raw metinde çalışır; POST aramasından sonra tarayıcı geri hareketi formun yeniden gönderilmesini isteyebilir.
- CTB export sırasında metindeki düğüm bağlantılarının kimlikleri yeniden yazılmaz.
- Kod kutusu düzenleme ve ek editör iyileştirmeleri sonraki çalışmalardır.
- macOS scriptleri fiziksel Mac üzerinde doğrulanmamıştır.
- Üçüncü taraf lisans/atıf envanterinin tamamlanması ayrı yayın hazırlık maddesidir.
