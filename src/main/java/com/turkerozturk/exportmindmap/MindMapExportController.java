package com.turkerozturk.exportmindmap;

import com.turkerozturk.children.Children;
import com.turkerozturk.children.ChildrenRepository;
import com.turkerozturk.helpers.NodeIcon;
import com.turkerozturk.node.Node;
import com.turkerozturk.node.NodeRepository;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import com.turkerozturk.multipledatabases.TenantContext;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Controller
@com.turkerozturk.multipledatabases.RequiresTenant
public class MindMapExportController {

    private static final String DEFAULT_FOLD_MODE = "chat";

    @org.springframework.beans.factory.annotation.Autowired
    private com.turkerozturk.multipledatabases.TenantIcons tenantIcons;
    private String databaseIcon(){return tenantIcons==null ? com.turkerozturk.multipledatabases.TenantIcons.DEFAULT : tenantIcons.icon(TenantContext.getCurrentTenant());}

    @org.springframework.beans.factory.annotation.Autowired
    private MindMapTextContent textContent;

    private final ChildrenRepository childrenRepository;
    private final NodeRepository nodeRepository;

    public MindMapExportController(
            ChildrenRepository childrenRepository,
            NodeRepository nodeRepository
    ) {
        this.childrenRepository = childrenRepository;
        this.nodeRepository = nodeRepository;
    }

    @GetMapping("/mindmap-export")
    /** Prefills the tree occurrence ID, resolving only its displayed content through the real master. */
    public String showExportPage(@RequestParam(required=false) Long nodeId, org.springframework.ui.Model model) {
        if (nodeId != null) {
            if (nodeId <= 0) throw new ResponseStatusException(BAD_REQUEST);
            Children occurrence=childrenRepository.findByNodeId(nodeId);
            if (occurrence == null) throw new ResponseStatusException(NOT_FOUND);
            model.addAttribute("rootName", findDisplayNode(occurrence).getName());
        }
        model.addAttribute("nodeId", nodeId);
        return "mindmap-export";
    }

    @PostMapping("/mindmap-export")
    public ResponseEntity<byte[]> exportMindMap(
            @RequestParam(name = "nodeId", defaultValue = "0") long nodeId,
            @RequestParam(
                    name = "level",
                    required = false
            ) Integer maximumLevel,
            @RequestParam(
                    name = "foldMode",
                    defaultValue = DEFAULT_FOLD_MODE
            ) String foldModeValue,
            @RequestParam(
                    name = "includeIcons",
                    defaultValue = "false"
            ) boolean includeIcons,
            @RequestParam(
                    name = "includeColors",
                    defaultValue = "true"
            ) boolean includeColors,
            @RequestParam(name = "iconMode", required = false) String iconMode,
            @RequestParam(name = "includeContent", defaultValue = "false") boolean includeContent
    ) throws XMLStreamException, IOException {

        boolean bundleIcons = includeIcons;
        if (iconMode != null && !iconMode.isBlank()) {
            switch (iconMode) {
                case "none" -> { includeIcons = false; bundleIcons = false; }
                case "references" -> { includeIcons = true; bundleIcons = false; }
                case "bundle" -> { includeIcons = true; bundleIcons = true; }
                default -> throw new ResponseStatusException(BAD_REQUEST, "Invalid icon mode");
            }
        }
        if (nodeId < 0) throw new ResponseStatusException(BAD_REQUEST);
        if (maximumLevel != null && maximumLevel < 0) {
            throw new ResponseStatusException(
                    BAD_REQUEST,
                    "Level değeri negatif olamaz."
            );
        }

        FoldMode foldMode = FoldMode.fromRequestValue(
                foldModeValue
        );

        Children rootChildren = nodeId == 0 ? null : childrenRepository.findByNodeId(nodeId);
        if (nodeId != 0 && rootChildren == null) throw new ResponseStatusException(NOT_FOUND);
        String rootName = nodeId == 0 ? databaseName() : findDisplayNode(rootChildren).getName();
        byte[] mindMapContent = createMindMap(rootChildren, rootName, maximumLevel,
                foldMode, includeIcons, includeColors, includeContent);
        String filename = sanitizeFilename(rootName) + "-" + nodeId + ".mm";
        if (bundleIcons) {
            mindMapContent = new MindMapIconArchive().create(filename, mindMapContent);
            filename = filename.substring(0, filename.length() - 3) + ".zip";
        }

        ContentDisposition disposition =
                ContentDisposition.attachment()
                        .filename(
                                filename,
                                StandardCharsets.UTF_8
                        )
                        .build();

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        disposition.toString()
                )
                .contentType(
                        MediaType.parseMediaType(
                                bundleIcons ? "application/zip" : "application/x-freemind"
                        )
                )
                .contentLength(mindMapContent.length)
                .body(mindMapContent);
    }

    /** Existing callers omit content unless explicitly requested. */
    public ResponseEntity<byte[]> exportMindMap(long nodeId, Integer maximumLevel,
            String foldModeValue, boolean includeIcons, boolean includeColors, String iconMode)
            throws XMLStreamException, IOException {
        return exportMindMap(nodeId, maximumLevel, foldModeValue, includeIcons, includeColors, iconMode, false);
    }

    /** Retains the original Java-call contract: including icons also bundles their files. */
    public ResponseEntity<byte[]> exportMindMap(long nodeId, Integer maximumLevel,
            String foldModeValue, boolean includeIcons, boolean includeColors)
            throws XMLStreamException, IOException {
        return exportMindMap(nodeId, maximumLevel, foldModeValue, includeIcons, includeColors, null);
    }

    /** Returns the active tenant display name for the synthetic database root. */
    private String databaseName() {
        String name = TenantContext.getCurrentTenant();
        return name == null || name.isBlank() ? "Database" : name;
    }

    private byte[] createMindMap(
            Children root,
            String rootName,
            Integer maximumLevel,
            FoldMode foldMode,
            boolean includeIcons,
            boolean includeColors,
            boolean includeContent
    ) throws XMLStreamException {

        ByteArrayOutputStream output =
                new ByteArrayOutputStream();

        XMLOutputFactory factory =
                XMLOutputFactory.newFactory();

        XMLStreamWriter writer =
                factory.createXMLStreamWriter(
                        output,
                        StandardCharsets.UTF_8.name()
                );

        try {
            writer.writeStartElement("map");
            writer.writeAttribute(
                    "version",
                    "freeplane 1.12.15"
            );
            writer.writeCharacters("\n");

            writer.writeComment("Exported by SweetCherry: https://github.com/turkerozturk/SweetCherry");
            writer.writeComment(
                    "To view this file, download free mind mapping software "
                            + "Freeplane from https://www.freeplane.org"
            );
            writer.writeCharacters("\n");

            writer.writeEmptyElement("bookmarks");
            writer.writeCharacters("\n");

            Set<Long> visitedNodeIds = new HashSet<>();

            if (root == null) {
                writer.writeStartElement("node");
                writer.writeAttribute("TEXT", rootName);
                writer.writeAttribute("ID", "ID_0");
                writer.writeAttribute("FOLDED", "false");
                writer.writeAttribute("STYLE", "oval");
                if(includeIcons) {
                    writer.writeStartElement("hook");writer.writeAttribute("NAME","ExternalObject");
                    writer.writeAttribute("URI","ctbicons/"+databaseIcon()+".png");writer.writeAttribute("SIZE","1.0");writer.writeEndElement();
                }
                writeFontElement(writer, true, false, false, false, false);
                writeMapStyleHook(writer);
                visitedNodeIds.add(0L);
                if (maximumLevel == null || maximumLevel > 0) {
                    for (Children child : childrenRepository.findByFatherIdOrderBySequenceAsc(0L)) {
                        writeNodeRecursively(writer, child, 1, maximumLevel, foldMode,
                                includeIcons, includeColors, includeContent, visitedNodeIds);
                    }
                }
                writer.writeEndElement();
            } else {
                writeNodeRecursively(writer, root, 0, maximumLevel, foldMode,
                        includeIcons, includeColors, includeContent, visitedNodeIds);
            }

            writer.writeCharacters("\n");
            writer.writeEndElement();
            writer.writeCharacters("\n");
            writer.writeEndDocument();
            writer.flush();

            return output.toByteArray();
        } finally {
            writer.close();
        }
    }

    private void writeNodeRecursively(
            XMLStreamWriter writer,
            Children treeNode,
            int currentLevel,
            Integer maximumLevel,
            FoldMode foldMode,
            boolean includeIcons,
            boolean includeColors,
            boolean includeContent,
            Set<Long> visitedNodeIds
    ) throws XMLStreamException {

        long treeNodeId = treeNode.getNodeId();

        if (!visitedNodeIds.add(treeNodeId)) {
            return;
        }

        Node displayNode = findDisplayNode(treeNode);
        boolean isRootNode = currentLevel == 0;

        writer.writeStartElement("node");
        writer.writeAttribute(
                "TEXT",
                nullToEmpty(displayNode.getName())
        );
        writer.writeAttribute(
                "FOLDED",
                Boolean.toString(
                        shouldFold(
                                displayNode,
                                isRootNode,
                                foldMode
                        )
                )
        );
        writer.writeAttribute(
                "ID",
                "ID_" + treeNodeId
        );
        writer.writeAttribute(
                "CREATED",
                Long.toString(
                        toFreeplaneTimestamp(
                                displayNode.getCreationTimestamp()
                        )
                )
        );
        writer.writeAttribute(
                "MODIFIED",
                Long.toString(
                        toFreeplaneTimestamp(
                                displayNode.getLastSaveTimestamp()
                        )
                )
        );

        if (isRootNode) writer.writeAttribute("STYLE", "oval");

        String color = displayNode.getTitleColorAsHtmlHex();
        if (includeColors && isValidHtmlColor(color)) {
            writer.writeAttribute("COLOR", color);
        }

        // All node attributes must precede the first child hook/font/note element.
        if (isRootNode && includeIcons) {
            writer.writeStartElement("hook");writer.writeAttribute("NAME","ExternalObject");
            writer.writeAttribute("URI","ctbicons/"+databaseIcon()+".png");writer.writeAttribute("SIZE","1.0");writer.writeEndElement();
        }

        writeFontElement(
                writer,
                isRootNode,
                displayNode.isBoldnessBit(), displayNode.isItalic(), displayNode.isUnderline(), displayNode.isStrikethrough()
        );

        if (isRootNode) {
            writeMapStyleHook(writer);
        }

        if (includeIcons) {
            writeIconHook(writer, displayNode);
        }

        if (includeContent) {
            String content = textContent.text(displayNode.getNodeId(), displayNode.getSyntax(), displayNode.getTxt());
            writer.writeStartElement("richcontent");
            writer.writeAttribute("TYPE", "NOTE");
            writer.writeStartElement("html");
            writer.writeEmptyElement("head");
            writer.writeStartElement("body");
            writer.writeStartElement("pre");
            writer.writeCharacters(content);
            writer.writeEndElement(); // pre
            writer.writeEndElement(); // body
            writer.writeEndElement(); // html
            writer.writeEndElement(); // richcontent
        }

        boolean mayWriteChildren =
                maximumLevel == null
                        || currentLevel < maximumLevel;

        if (mayWriteChildren) {
            List<Children> children =
                    childrenRepository
                            .findByFatherIdOrderBySequenceAsc(
                                    treeNodeId
                            );

            for (Children child : children) {
                writer.writeCharacters("\n");

                writeNodeRecursively(
                        writer,
                        child,
                        currentLevel + 1,
                        maximumLevel,
                        foldMode,
                        includeIcons,
                        includeColors,
                        includeContent,
                        visitedNodeIds
                );
            }
        }

        writer.writeEndElement();
    }

    private boolean shouldFold(
            Node displayNode,
            boolean isRootNode,
            FoldMode foldMode
    ) {
        // Freeplane ana düğümü açık kalmalıdır.
        if (isRootNode) {
            return false;
        }

        return switch (foldMode) {
            case ALL_FOLDED -> true;
            case ALL_UNFOLDED -> false;
            case CHAT -> "chat".equals(displayNode.getName());
        };
    }

    private void writeFontElement(
            XMLStreamWriter writer,
            boolean isRootNode,
            boolean isBold, boolean italic, boolean underline, boolean strike
    ) throws XMLStreamException {

        if (!isRootNode && !isBold && !italic && !underline && !strike) {
            return;
        }

        writer.writeCharacters("\n");
        writer.writeStartElement("font");

        if (isRootNode) {
            writer.writeAttribute("SIZE", "22");
        }

        if (isBold) writer.writeAttribute("BOLD", "true");
        if (italic) writer.writeAttribute("ITALIC", "true");
        if (underline) writer.writeAttribute("UNDERLINE", "true");
        if (strike) writer.writeAttribute("STRIKETHROUGH", "true");

        writer.writeEndElement();
    }

    private void writeMapStyleHook(
            XMLStreamWriter writer
    ) throws XMLStreamException {
        writer.writeCharacters("\n");
        writer.writeStartElement("hook");
        writer.writeAttribute("NAME", "MapStyle");
        writer.writeAttribute("background", "#ffffccff");
        writer.writeEndElement();
    }

    private void writeIconHook(
            XMLStreamWriter writer,
            Node displayNode
    ) throws XMLStreamException {

        NodeIcon icon = displayNode.getNodeIcon();
        // Unambiguous round-trip identity, including no-icon roots with a separate database emblem.
        writer.writeEmptyElement("attribute");
        writer.writeAttribute("NAME", "sweetcherry.node-icon");
        writer.writeAttribute("VALUE", icon == null ? "zero" : icon.getIconName());

        if (icon == null
                || icon.getIconName() == null
                || "zero".equals(icon.getIconName())) {
            return;
        }

        writer.writeCharacters("\n");
        writer.writeStartElement("hook");
        writer.writeAttribute(
                "URI",
                "ctbicons/" + icon.getIconName() + ".png"
        );
        writer.writeAttribute("SIZE", "1.0");
        writer.writeAttribute("NAME", "ExternalObject");
        writer.writeEndElement();
    }

    private boolean isValidHtmlColor(String color) {
        return color != null
                && color.matches("#[0-9A-Fa-f]{6}");
    }

    private Node findDisplayNode(Children children) {
        Long masterId = children.getMasterId();

        long contentNodeId =
                masterId != null && masterId != 0
                        ? masterId
                        : children.getNodeId();

        Node node = nodeRepository.findById(contentNodeId);

        if (node == null) {
            throw new ResponseStatusException(
                    NOT_FOUND,
                    "Node tablosunda kayıt bulunamadı: "
                            + contentNodeId
            );
        }

        return node;
    }

    private long toFreeplaneTimestamp(long timestamp) {
        if (timestamp <= 0) {
            return Instant.now().toEpochMilli();
        }

        if (timestamp < 100_000_000_000L) {
            return timestamp * 1000L;
        }

        return timestamp;
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private String sanitizeFilename(String name) {
        if (name == null || name.isBlank()) {
            return "cherrytree-mindmap";
        }

        String sanitized = com.turkerozturk.symbols.InlineSymbols.filename(name)
                .replaceAll("[\\\\/:*?\"<>|]", "_")
                .replaceAll("[\\p{Cntrl}]", "_")
                .replaceAll("\\s+", " ")
                .trim();

        if (sanitized.isBlank()) {
            return "cherrytree-mindmap";
        }

        return sanitized;
    }

    private enum FoldMode {
        CHAT,
        ALL_FOLDED,
        ALL_UNFOLDED;

        private static FoldMode fromRequestValue(String value) {
            if (value == null) {
                return CHAT;
            }

            return switch (value) {
                case "chat" -> CHAT;
                case "all-folded" -> ALL_FOLDED;
                case "all-unfolded" -> ALL_UNFOLDED;
                default -> throw new ResponseStatusException(
                        BAD_REQUEST,
                        "Geçersiz foldMode değeri: " + value
                );
            };
        }
    }
}
