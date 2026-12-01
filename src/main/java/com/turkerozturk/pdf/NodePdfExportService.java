package com.turkerozturk.pdf;

import com.turkerozturk.children.ChildrenService;
import com.turkerozturk.node.NodeService;
import com.turkerozturk.richtext.experimental.RichTextRenderingService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class NodePdfExportService {
    private final ChildrenService children;
    private final NodeService nodes;
    private final RichTextRenderingService richText;
    private final NodePdfRenderer renderer;
    // One PDF/Word/Writer export at a time; avoids concurrent large render jobs on Raspberry Pi.
    private final java.util.concurrent.Semaphore permit = new java.util.concurrent.Semaphore(1);
    public NodePdfExportService(ChildrenService children, NodeService nodes, RichTextRenderingService richText, NodePdfRenderer renderer) {
        this.children = children; this.nodes = nodes; this.richText = richText; this.renderer = renderer;
    }
    private PdfExportLimits limits = new PdfExportLimits();
    @org.springframework.beans.factory.annotation.Autowired
    public void configureLimits(PdfExportLimits limits) { this.limits = limits; }

    private com.turkerozturk.node.fragments.NodeFragmentService fragments;
    private com.turkerozturk.node.fragments.NodeFragmentSettings fragmentSettings;
    @org.springframework.beans.factory.annotation.Autowired
    public void configureFragments(com.turkerozturk.node.fragments.NodeFragmentService fragments,
            com.turkerozturk.node.fragments.NodeFragmentSettings settings) {
        this.fragments = fragments; this.fragmentSettings = settings;
    }
    private PdfLinkedContents linkedContents(PdfExportOptions options,
            com.turkerozturk.richtext.experimental.PdfObjectSelection objects) {
        return options.inlineLinks() ? new PdfLinkedContents(fragments, fragmentSettings, limits, objects) : null;
    }

    public record Export(String title, byte[] bytes) {}

    @Transactional(readOnly = true)
    public Export export(long occurrenceId) {
        return export(occurrenceId, PdfExportOptions.defaults(), null);
    }

    @Transactional(readOnly = true)
    public String title(long occurrenceId) {
        var occurrence = children.findById(occurrenceId);
        if (occurrence == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        long contentId = occurrence.getMasterId() == null || occurrence.getMasterId() == 0 ? occurrenceId : occurrence.getMasterId();
        var node = nodes.findById(contentId);
        if (node == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return node.getName();
    }

    @Transactional(readOnly = true)
    public Export export(long occurrenceId, PdfExportOptions options, PdfSourceMetadata.Source source) {
        return export(occurrenceId, options, source, com.turkerozturk.richtext.experimental.PdfObjectSelection.all());
    }

    @Transactional(readOnly = true)
    public Export export(long occurrenceId, PdfExportOptions options, PdfSourceMetadata.Source source,
            com.turkerozturk.richtext.experimental.PdfObjectSelection objects) {
        return exportDocument(occurrenceId, options, source, objects, renderer::render);
    }

    @Transactional(readOnly = true)
    public Export exportOffice(long occurrenceId, PdfExportOptions options, PdfSourceMetadata.Source source,
            com.turkerozturk.richtext.experimental.PdfObjectSelection objects, OfficeFormat format) {
        return exportDocument(occurrenceId, options, source, objects,
                document -> OfficeDocumentRenderer.render(document, options, format));
    }

    private Export exportDocument(long occurrenceId, PdfExportOptions options, PdfSourceMetadata.Source source,
            com.turkerozturk.richtext.experimental.PdfObjectSelection objects,
            java.util.function.Function<org.w3c.dom.Document, byte[]> output) {
        if (!permit.tryAcquire()) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
        try {
            var occurrence = children.findById(occurrenceId);
            if (occurrence == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            long contentId = occurrence.getMasterId() == null || occurrence.getMasterId() == 0
                    ? occurrenceId : occurrence.getMasterId();
            var node = nodes.findById(contentId);
            if (node == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            String text = node.getTxt() == null ? "" : node.getTxt();
            if (text.length() > limits.getMaxNodeTextCharacters()) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
            String html;
            if ("custom-colors".equals(node.getSyntax()) && !text.isBlank()) html = renderRichText(node, objects);
            else if (com.turkerozturk.markdown.NodeMarkup.supports(node.getSyntax())) html=com.turkerozturk.markdown.NodeMarkup.forPdf(node.getSyntax(),text);
            else {
                var fragment = org.jsoup.Jsoup.parseBodyFragment("");
                fragment.body().appendElement("div").text(text);
                fragment.outputSettings().prettyPrint(false);
                html = fragment.body().html();
            }
            var linked = linkedContents(options, objects);
            if (linked != null && "custom-colors".equals(node.getSyntax())) html = linked.expand(html, contentId);
            if (!"custom-colors".equals(node.getSyntax())) html = "<div data-symbols-skip>" + html + "</div>";
            return new Export(node.getName(), output.apply(new NodePdfDocument(limits).prepare(node.getName(), html, contentId, options, source, PdfFilename.create(node.getName(), occurrenceId),node.getIsRichText())));
        } finally { permit.release(); }
    }

    @Transactional(readOnly = true)
    public Export exportSubtree(long occurrenceId, PdfExportOptions options,
            PdfSourceMetadata.Source source, boolean contents, String contentsTitle) {
        return exportSubtree(occurrenceId, options, source, contents, contentsTitle,
                com.turkerozturk.richtext.experimental.PdfObjectSelection.all());
    }

    @Transactional(readOnly = true)
    public Export exportSubtree(long occurrenceId, PdfExportOptions options,
            PdfSourceMetadata.Source source, boolean contents, String contentsTitle,
            com.turkerozturk.richtext.experimental.PdfObjectSelection objects) {
        return exportSubtreeDocument(occurrenceId, options, source, contents, contentsTitle, objects, renderer::render);
    }

    @Transactional(readOnly = true)
    public Export exportOfficeSubtree(long occurrenceId, PdfExportOptions options, PdfSourceMetadata.Source source,
            boolean contents, String contentsTitle,
            com.turkerozturk.richtext.experimental.PdfObjectSelection objects, OfficeFormat format) {
        return exportSubtreeDocument(occurrenceId, options, source, contents, contentsTitle, objects,
                document -> OfficeDocumentRenderer.render(document, options, format));
    }

    private Export exportSubtreeDocument(long occurrenceId, PdfExportOptions options, PdfSourceMetadata.Source source,
            boolean contents, String contentsTitle, com.turkerozturk.richtext.experimental.PdfObjectSelection objects,
            java.util.function.Function<org.w3c.dom.Document, byte[]> output) {
        if (!permit.tryAcquire()) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
        try {
            var root = children.findById(occurrenceId);
            if (root == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            var byParent = new java.util.HashMap<Long, java.util.List<com.turkerozturk.children.Children>>();
            for (var child : children.getChildren())
                byParent.computeIfAbsent(child.getFatherId(), ignored -> new java.util.ArrayList<>()).add(child);
            for (var list : byParent.values()) list.sort(java.util.Comparator
                    .comparingLong(com.turkerozturk.children.Children::getSequence)
                    .thenComparingLong(com.turkerozturk.children.Children::getNodeId));
            record Pending(com.turkerozturk.children.Children occurrence, int depth) {}
            var stack = new java.util.ArrayDeque<Pending>();
            stack.push(new Pending(root, 0));
            var seen = new java.util.HashSet<Long>();
            var parts = new java.util.ArrayList<SubtreePdfDocument.Part>();
            long total = 0;
            var linked = linkedContents(options, objects);
            while (!stack.isEmpty()) {
                var pending = stack.pop(); var occurrence = pending.occurrence();
                if (!seen.add(occurrence.getNodeId()))
                    throw new ResponseStatusException(HttpStatus.CONFLICT);
                if (parts.size() >= limits.getMaxNodes() || pending.depth() > limits.getMaxDepth())
                    throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
                boolean shared = occurrence.getMasterId() != null && occurrence.getMasterId() != 0;
                long contentId = shared ? occurrence.getMasterId() : occurrence.getNodeId();
                var node = nodes.findById(contentId);
                if (node == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
                String text = node.getTxt() == null ? "" : node.getTxt();
                if (text.length() > limits.getMaxNodeTextCharacters())
                    throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
                String html;
                if ("custom-colors".equals(node.getSyntax()) && !text.isBlank()) html = renderRichText(node, objects);
                else if (com.turkerozturk.markdown.NodeMarkup.supports(node.getSyntax())) html=com.turkerozturk.markdown.NodeMarkup.forPdf(node.getSyntax(),text);
                else {
                    var fragment = org.jsoup.Jsoup.parseBodyFragment("");
                    fragment.outputSettings().prettyPrint(false);
                    fragment.body().appendElement("div").text(text);
                    html = fragment.body().html();
                }
                if (linked != null && "custom-colors".equals(node.getSyntax())) html = linked.expand(html, contentId);
                total += html.length();
                if (total > limits.getMaxHtmlCharacters()) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
                if (!"custom-colors".equals(node.getSyntax())) html = "<div data-symbols-skip>" + html + "</div>";
                parts.add(new SubtreePdfDocument.Part(occurrence.getNodeId(), contentId,
                        pending.depth(), node.getName(), html,node.getIsRichText()));
                // Follow the occurrence hierarchy; master_id only selects content.
                var list = byParent.getOrDefault(occurrence.getNodeId(), java.util.List.of());
                for (int n = list.size() - 1; n >= 0; n--) stack.push(new Pending(list.get(n), pending.depth() + 1));
            }
            return new Export(parts.get(0).title(), output.apply(new SubtreePdfDocument(limits)
                    .prepare(parts, options, source, contents, contentsTitle)));
        } finally { permit.release(); }
    }
    private String renderRichText(com.turkerozturk.node.Node node,
            com.turkerozturk.richtext.experimental.PdfObjectSelection objects) {
        return objects.equals(com.turkerozturk.richtext.experimental.PdfObjectSelection.all())
                ? richText.renderForPdf(node, "") : richText.renderForPdf(node, "", objects);
    }
}
