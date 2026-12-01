package com.turkerozturk.pdf;

import com.turkerozturk.multipledatabases.RequiresTenant;
import com.turkerozturk.richtext.experimental.PdfObjectSelection;
import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.context.MessageSource;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

/** Same wizard, object switches and successful-export preferences as PDF. */
@Controller
@RequiresTenant
public class NodeOfficeExportController {
    private final NodePdfExportService service;
    private final PdfSourceMetadata sources;
    private final MessageSource messages;
    public NodeOfficeExportController(NodePdfExportService service, PdfSourceMetadata sources, MessageSource messages) {
        this.service=service; this.sources=sources; this.messages=messages;
    }
    @GetMapping({"/nodes/document/{nodeId}", "/nodes/document/{nodeId}/subtree"})
    public String page(@PathVariable long nodeId, @RequestParam(defaultValue="docx") String format,
            jakarta.servlet.http.HttpServletRequest request, HttpSession session, Model model) {
        var selected=OfficeFormat.parse(format);
        boolean subtree=request.getRequestURI().endsWith("/subtree");
        model.addAttribute("nodeId",nodeId);
        model.addAttribute("nodeName",service.title(nodeId));
        model.addAttribute("options",NodePdfOptionsController.remembered(session));
        model.addAttribute("objects",NodePdfOptionsController.rememberedObjects(session));
        model.addAttribute("includeDescendants",subtree);
        model.addAttribute("contents",Boolean.TRUE.equals(session.getAttribute("NODE_PDF_CONTENTS")));
        model.addAttribute("officeExport",true);
        model.addAttribute("officeFormat",selected.extension());
        return "node/pdfExportOptions";
    }
    @PostMapping({"/nodes/document/{nodeId}", "/nodes/document/{nodeId}/subtree"})
    public ResponseEntity<byte[]> download(@PathVariable long nodeId, @RequestParam MultiValueMap<String,String> form,
            jakarta.servlet.http.HttpServletRequest request, HttpSession session, Locale locale) {
        var format=OfficeFormat.parse(form.getFirst("format"));
        var options=new PdfExportOptions(value(form,"paper","A4"),value(form,"orientation","portrait"),
                on(form,"colors"),on(form,"nodeTitle"),on(form,"outline"),on(form,"filenameHeader"),
                on(form,"pageNumbers"),on(form,"metadata"),on(form,"sourceName"),on(form,"sourceAddress"),
                on(form,"inlineLinks"),on(form,"newPagePerNode"));
        var objects=new PdfObjectSelection(on(form,"images"),on(form,"codeboxes"),on(form,"tables"),on(form,"latex"));
        boolean subtree=request.getRequestURI().endsWith("/subtree"), contents=on(form,"contents");
        var source=sources.current(options);
        var exported=subtree ? service.exportOfficeSubtree(nodeId,options,source,contents,
                messages.getMessage("pdf.options.contents",null,locale),objects,format)
                : service.exportOffice(nodeId,options,source,objects,format);
        session.setAttribute(NodePdfOptionsController.PREFERENCES,options);
        session.setAttribute("NODE_PDF_OBJECTS",objects);
        if(subtree) session.setAttribute("NODE_PDF_CONTENTS",contents);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(format.mediaType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment()
                        .filename(format.filename(exported.title(),nodeId),StandardCharsets.UTF_8).build().toString())
                .header(HttpHeaders.CACHE_CONTROL,"no-store")
                .header("X-Content-Type-Options","nosniff")
                .contentLength(exported.bytes().length).body(exported.bytes());
    }
    private static boolean on(MultiValueMap<String,String> form,String key) { return "true".equals(form.getFirst(key)); }
    private static String value(MultiValueMap<String,String> form,String key,String fallback) {
        String result=form.getFirst(key); return result==null?fallback:result;
    }
}
