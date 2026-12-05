# URL source previews and snapshots

A read-only node whose title is a URL acts as a source note. With empty content it displays a live, inert preview; with saved content it displays that snapshot. The **Update from URL** title button is available to administrators on writable databases in both desktop/tree and mobile reading views. It also appears for empty notes so saving is always explicit. Compact tree mode hides its text.

The button asks before replacing content **and all embedded objects**. The download happens before the database write. Images are normalized to PNG; tables become native CherryTree tables; basic bold/italic/underline/strike formatting and HTTP links are retained. Large tables are split into native chunks; images inside HTML cells appear after their table because CTB text tables cannot contain images. A revision check rejects intervening changes. Replacement and image/table rows commit atomically, including rollback on failure. The read-only bit, title, icon, tags and title styles remain unchanged; modified time changes. Normal editors still refuse the locked node. Shared references update their original node. Enabled CTBLOGS records the content change.

Supported source schemes are HTTP(S), anonymous FTP and `file://`, plus RSS/feed aliases targeting HTTP(S). Plain-text and XML feeds are shown as text. FTPS, SFTP and WebDAV-specific transports are not implemented; their notes can still appear in URL Contents. No browser cookies, authentication credentials, proxies or JavaScript are forwarded or executed. Failed images are replaced by alternative text and the skipped count is reported after saving.

## User-Agent and access

**Settings (`/settings`) → Web User-Agent** edits the application-wide override. Blank uses the `User-Agent` header of each requesting browser. The form saves the active external application.yml with revision protection and applies the override immediately. `/system/settings` also exposes these settings using its normal restart-based workflow.

```yaml
myapp.web-import.user-agent: ''
myapp.web-bookmarks.allow-local: true
myapp.web-bookmarks.file-root: ''
```

ADMIN URL previews and explicit editor URL imports may use localhost/private LAN addresses and non-default HTTP ports. Setting `allow-local` false restores public-only network access. Other readers retain public-only access. Metadata/link-local, multicast and unspecified addresses remain blocked. DNS results are pinned per connection and redirects are checked. Public clipboard HTML cannot enable this local-access scope.

Blank file-root now uses the application working directory. An administrator can select another existing root directory, such as `C:/Notes/web-pages`, using a native path or file URL. Directories display a bounded, non-recursive metadata table; individual supported files retain their normal preview. Local file URLs and relative images must resolve inside this canonical root; remote authorities and paths escaping the root are blocked. Only administrators can read files. No file is written to the source directory.

The editor’s **Insert content from URL** and approved HTML paste both use the same HTML/image sanitization and raster decoders. Existing size, pixel, request-time and batch limits continue to apply; no image-count limit is added. This imports static content, not browser-rendered JavaScript pages. HTTP servers requiring login cookies or self-signed certificates are not automatically bypassed.

The separator button is now labelled `~~~` and is first in its object-tool group; it still inserts the existing 33-character separator. Node properties uses a shorter **Read only** checkbox label with a lock icon that follows the checkbox state.

## Source-title captions and snapshot children

Use `URL | Caption` for an optional reader heading, for example `https://example.org/page | My reference page` or `file:///C:/My Notes | {{fa-solid fa-folder}} Notes`. The separator is a pipe surrounded by whitespace. Inline-symbol placeholders belong in the caption and are rendered normally; their internal spaces are preserved. Properties and quick title editing retain the complete raw title. Only the part before the separator is fetched, using the existing URL/DNS/access checks. File URLs and native Windows/Unix paths retain all their spaces when no explicit separator is present. Encode a literal spaced pipe in a file URL as `%7C`. Older remote titles such as `http:www.google.com Search` still work; HTTP/HTTPS/FTP shorthand without `//` is normalized. Encode spaces inside a remote URL as `%20`. The reader heading shows the caption when present, or the source otherwise.

In the Add menu, directly below **Duplicate with subnodes**, **Duplicate URL Snapshot** is available for supported read-only URL sources to ADMIN on writable databases. It asks for confirmation. If meaningful source content or embedded objects already exist, those stored rows are copied without downloading. Otherwise the source is fetched outside the write transaction; confirmed source storage and child creation then commit together. Failure rolls both back, and a changed source revision or tenant rejects the operation. The same fetch restrictions, byte/pixel budgets, disabled-feature switch and CSRF checks apply.

The new node is an independent, editable child of the selected occurrence (including a shared occurrence), with copied text/images/tables/codeboxes, source tags plus the exact `copy-of-remote` tag, and no copied child hierarchy. Its creation timestamp is the source's saved modified timestamp. The source's modified date is not changed merely by copying; an initial fetch does update it normally. The title is `yyyy-dd-MM HH:mm:ss: <raw source title>` in the application timezone; `MM` means month and `mm` means minute. Titles exceeding 255 UTF-16 characters are shortened without splitting a surrogate pair. Refreshing the source later does not change archived children.

Live previews use HTML browser layout. Stored content is converted to CherryTree paragraphs and embedded rows, so its appearance can differ. The converter now reduces consecutive empty lines to one empty line (at most two newline characters), including nested-block boundaries and blank whitespace-only lines. Image/table offsets are allocated after normalization and use Unicode code points. Preformatted non-empty indentation is retained. Existing stored notes are not rewritten automatically; refresh explicitly to normalize them. Enabled CTBLOGS records the snapshot operation and any initial source refresh.

URL title controls wrap on narrow tree/split/mobile panes instead of squeezing the heading into a vertical column. Snapshot menu text wraps within the viewport. Download/copy progress and failures remain visible outside the dropdown, even after it closes.

Snapshot actions use explicit delegated clicks, including clicks on the camera icon or label, so menus inserted during tree navigation do not require individual form handlers. The command still asks for confirmation and uses the existing CSRF, tenant and source-revision checks. It is shown only for eligible read-only URL sources on writable databases.

The refresh-control fragment uses a unique name so the snapshot action is emitted only once, inside the Add menu.
