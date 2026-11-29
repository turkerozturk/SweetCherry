# Node title styles and shared references

Node properties supports **Bold**, *Italic*, Underline and Strikethrough independently, including combinations. These options format the node name, not its content. Shared references display the original node's formatting; edit properties on the original node.

The tree uses separate outlined superscript `ref` (shared reference) and `orig` (original with references) markers, with localized descriptions on hover and for assistive technology. These markers use the theme text color and are separate from the purple `#` tag indicator and `{{...}}` inline symbols. They are display metadata, never part of the stored name or exported filename. The navigation-path preference still controls the original node's clickable shared-ID list.

Title styles are shown in the tree, saved-search tree results, reader titles, standard sibling/child navigation, bookmarks, advanced search, Mermaid/Markmap quick maps, node/subtree PDF titles and Freeplane exports.

## CTB compatibility

No schema migration is required. CherryTree's `node.is_richtxt` field uses bit 1 for bold, bit 27 for italic, bit 28 for underline and bit 29 for strikethrough; color remains in bits 3–26 with bit 2 as its presence flag. SweetCherry property updates preserve the new flags and higher unknown bits when callers do not request a style change. Existing write permissions, tenant checks and CSRF protection apply.

CherryTree versions predating this addition cannot display these new styles and may discard them when saving node properties. Use a CherryTree version containing upstream commit [4902af4](https://github.com/giuspen/cherrytree/commit/4902af4578ede87ac4462c082621868e6566461c) for editing the same styles.
