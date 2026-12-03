# URL Contents

Open **View Mode → Explore notes → URL Contents** to list read-only nodes whose titles start with HTTP(S), RSS/feed, FTP(S), SFTP or WebDAV(S) schemes (case-insensitive). Shared references keep their own occurrence IDs and parent locations while using the original node's name, text and read-only flag.

The page reuses the Recently Modified/Added table, row limit, sorting and metadata drawer. Opening the list never fetches the URLs. Existing safe HTTP(S) bookmark previews are unchanged; listing FTP/RSS and other schemes does not add preview support for those protocols.

Tree navigation now brings the selected row into view when needed, including original/shared shortcuts, history and active split panes. Only tree scroll offsets change; reading focus and content scroll remain independent. Rows already visible do not cause vertical scrolling.

The list includes both empty source notes and saved content. **Has content** reports whether stored `node.txt` contains non-whitespace text; it does not load text or attachments into the result list. HTTP/HTTPS shorthand titles such as `http:example.org Caption` are included. The other discovery, sorting, row-limit and shared-occurrence rules remain unchanged.
