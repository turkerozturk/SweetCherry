# Word and LibreOffice Writer export

Open a node's **Export** menu. Under **Word / LibreOffice Writer**, choose **Export node…** or **Export node and subnodes…**. The shared PDF wizard offers **Word (.docx)** and **LibreOffice Writer (.odt)**. ODT is the OpenDocument text format; `.odf` is not the Writer document extension.

The wizard reuses PDF's successful-export preferences: paper/orientation, colors, node titles, heading navigation, filename header, page numbers, metadata, embedded-object selection, internal links as links/content, and continuous/new-page node flow. Subtree exports can include a linked contents list. These preferences are shared between PDF, Word and Writer; the database and source files are never modified.

Text and tables are editable. Basic emphasis, title styles, text/background colors, alignment, lists, code text, whitespace and line breaks are retained. Lists use visible bullet/number text. Images and LaTeX previews are embedded PNGs; CherryTree and Font Awesome symbols also become embedded images, so readers do not need the icon fonts. Ordinary Unicode symbols remain text. Internal contents links use document bookmarks. Web links remain clickable; scripts, remote images, file links, macros and executable attachments are not included or fetched. Unknown symbol placeholders remain literal text, as in the existing PDF renderer.

Rich text, Markdown, HTML and plain/code nodes use the same content preparation as PDF. Shared occurrences resolve their original content while retaining occurrence hierarchy/order. Inline linked contents are expanded without source labels, with the same recursion limits as PDF. Embedded objects follow the wizard's switches; attachments are represented by their existing labels, rather than exported as executable embedded files.

DOCX uses the existing Apache POI dependency; ODT is generated locally as an ODF 1.3 package. No Office/LibreOffice installation, online converter or additional dependency is needed on the SweetCherry host. Both formats share the `myapp.pdf` limits and the one-job export semaphore with PDF.

The documents are intended for further editing, rather than exact PDF pagination. Complex CSS, typography, nested list styling and table layout may differ. The linked contents list is static; page-number fields are calculated by Word/Writer when opening or updating fields. Long content can flow across pages. Basic table row/column spans are retained. Normal document fonts are not embedded; use fonts with the needed Unicode coverage in your reader.

Validation covers DOCX reopening and OOXML document-schema checks, ODT ZIP/XML structure, embedded images, native tables, links/bookmarks, whitespace, page options, tenant/CSRF protection, shared-node traversal and configured limits. ODT sample content/styles/metadata/manifest were additionally checked against the official ODF 1.3 schemas. Desktop Word/Writer visual layout should be checked with your own documents.

Additional structural guardrails reject nesting beyond 256 levels and tables beyond 1000 columns or 100,000 expanded cells. Overlapping malformed table spans are handled without an unbounded traversal.
