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
