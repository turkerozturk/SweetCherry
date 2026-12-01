# Local file and directory nodes

In `/settings`, the **File URL root directory** field accepts a native path such as `C:\tmp`, a slash-separated path such as `C:/tmp`, or `file:///C:/tmp`. Blank means SweetCherry's application working directory. The effective absolute root is displayed on that page. Saving here applies immediately and persists the setting. `/system/settings` exposes the same `myapp.web-bookmarks.file-root` using the normal restart-based configuration workflow.

Create a node, mark it **Read only**, and leave its content empty. Its title can be the native absolute path or a file URL. Paths refer to the computer running SweetCherry, rather than the browser's computer.

| Purpose | File root | Node title |
| --- | --- | --- |
| Application directory | Blank, when started in the application directory | `file:///C:/PROJELERIM/GITHUBSWEETCHERRY/SweetCherry` |
| Another directory | `C:/tmp` | `C:\tmp` or `file:///C:/tmp` |
| A file | `C:/tmp` | `file:///C:/tmp/page.html` or `C:\tmp\page.html` |

Spaces, Unicode and filename `#` characters in native paths are encoded automatically. Existing file URLs preserve their URI encoding. Absolute Unix-style paths are supported too. Remote UNC/server authorities are not supported.

Directories show file/folder name, type, byte size for files, and modification time. They do not recurse into subdirectories or read the listed files' contents. Names are plain text, rather than executable links. Unavailable entries and links escaping the canonical root reveal no target metadata. Empty directories have an explicit empty state. The default limit is 1000 entries; `myapp.web-bookmarks.max-directory-entries` can be set from 1 to 10000. Listings over the limit show a truncation message. Shown folders sort before files, then by name.

Only ADMIN can read local files/directories, including with the default root. The canonical root boundary still applies: `C:/tmp` cannot be read with an application-only root outside that directory. To view both unrelated directories, choose a common ancestor deliberately. Blank is not unrestricted disk access.

A blank node displays a fresh listing on each visit/reload. **Update from URL** saves a CTB snapshot with the usual confirmation; once saved, the stored list remains until explicitly updated. Saved file/directory contents do not rewrite the original node title or change the read-only flag. URL Contents also recognizes native Windows/Unix path titles.
