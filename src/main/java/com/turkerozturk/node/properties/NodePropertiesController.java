package com.turkerozturk.node.properties;

import com.turkerozturk.IconIdAndIsReadOnly;
import com.turkerozturk.helpers.BitOperation;
import com.turkerozturk.helpers.NodeIcon;
import com.turkerozturk.helpers.CodeIcon;
import com.turkerozturk.helpers.highlighter.CodeHighLighter;
import com.turkerozturk.multipledatabases.RequiresTenant;
import com.turkerozturk.node.Node;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

@Controller
@RequiresTenant
@PreAuthorize("hasRole('ADMIN')")
public class NodePropertiesController {
    private final NodePropertiesService service;
    public NodePropertiesController(NodePropertiesService service) { this.service = service; }

    @GetMapping("/nodes/properties/{nodeId}")
    public String edit(@PathVariable long nodeId, Model model) {
        if (!service.writable()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "The selected CTB is read-only.");
        }
        Node node = service.realNode(nodeId);
        model.addAttribute("node", node);
        model.addAttribute("colors", TitleColor.values());
        TitleColor selected = TitleColor.fromBits(node.getIsRichText());
        model.addAttribute("selectedColor", selected == null ? "KEEP" : selected.name());
        model.addAttribute("originalColor", selected == null ? String.format("#%06X", (node.getIsRichText() >>> 3) & 0xFFFFFF) : null);
        model.addAttribute("bold", (node.getIsRichText() & 2L) != 0);

        model.addAttribute("icons", java.util.Arrays.stream(NodeIcon.values())
                .sorted(java.util.Comparator.comparing((NodeIcon icon) -> icon != NodeIcon.OTHER)
                        .thenComparing(NodeIcon::getIconNameForHuman, String.CASE_INSENSITIVE_ORDER)).toList());
        IconIdAndIsReadOnly iconIdAndIsReadOnly = BitOperation.processSixteenBitData((int) node.getIsReadOnly16bit());
        model.addAttribute("selectedIconId", (int) (node.getIsReadOnly16bit() & 0x7FFE));
        boolean g = (node.getIsReadOnly16bit() & 1L) != 0;
        model.addAttribute("contentReadOnly", g);
        boolean richText = "custom-colors".equals(node.getSyntax()) || (node.getIsRichText() & 1L) != 0;
        model.addAttribute("nodeType", richText ? NodeType.RICH_TEXT
                : "plain-text".equals(node.getSyntax()) ? NodeType.PLAIN_TEXT : NodeType.CODE);
        model.addAttribute("syntaxLocked", g);
        model.addAttribute("richTextSource",richText);
        List<String> syntaxOptions = new ArrayList<>(CodeHighLighter.supportedSyntaxes());
        if (!richText && node.getSyntax() != null && !"plain-text".equals(node.getSyntax())
                && !syntaxOptions.contains(node.getSyntax())) {
            syntaxOptions.add(0, node.getSyntax()); // Preserve an unsupported legacy syntax on other edits.
        }
        syntaxOptions.sort(String.CASE_INSENSITIVE_ORDER);
        model.addAttribute("syntaxOptions", syntaxOptions);
        var syntaxIcons = new java.util.LinkedHashMap<String,String>();
        for(String syntax : syntaxOptions) syntaxIcons.put(syntax,CodeIcon.getCodeIconBySyntax(syntax).getNodeIcon().getIconName());
        model.addAttribute("syntaxIcons", syntaxIcons);
        //model.addAttribute("contentReadOnly", (node.getIsReadOnly16bit() & 0x8000L) != 0);
        return "node/nodeProperties";
    }

    public String save(long nodeId,String name,boolean bold,String color,NodeIcon icon,boolean contentReadOnly,NodeType nodeType,String codeSyntax) {
        return save(nodeId,name,bold,color,icon,contentReadOnly,nodeType,codeSyntax,null);
    }

    public String save(long nodeId,String name,boolean bold,String color,NodeIcon icon,boolean contentReadOnly,NodeType nodeType,String codeSyntax,String tags) {
        return save(nodeId,name,bold,color,icon,contentReadOnly,nodeType,codeSyntax,tags,null,null);
    }
    public String save(long nodeId,String name,boolean bold,String color,NodeIcon icon,boolean contentReadOnly,
            NodeType nodeType,String codeSyntax,String tags,Boolean excludeThisNode,Boolean excludeSubnodes){
        return save(nodeId,name,bold,color,icon,contentReadOnly,nodeType,codeSyntax,tags,excludeThisNode,excludeSubnodes,false,null);
    }
    @GetMapping("/nodes/properties/{nodeId}/conversion")
    public org.springframework.http.ResponseEntity<NodeTypeConversion.Preview> conversion(@PathVariable long nodeId){
        return org.springframework.http.ResponseEntity.ok().cacheControl(org.springframework.http.CacheControl.noStore()).body(service.conversionPreview(nodeId));
    }
    public String save(long nodeId,String name,boolean bold,String color,NodeIcon icon,boolean contentReadOnly,
            NodeType nodeType,String codeSyntax,String tags,Boolean excludeThisNode,Boolean excludeSubnodes,
            boolean confirmRichTextConversion,String conversionRevision) {
        return save(nodeId,name,bold,color,icon,contentReadOnly,nodeType,codeSyntax,tags,excludeThisNode,excludeSubnodes,
                confirmRichTextConversion,conversionRevision,null,null,null);
    }
    @PostMapping("/nodes/properties/{nodeId}")
    public String save(@PathVariable long nodeId, @RequestParam String name,
                       @RequestParam(defaultValue = "false") boolean bold,
                       @RequestParam String color, @RequestParam NodeIcon icon,
                       @RequestParam(defaultValue = "false") boolean contentReadOnly,
                       @RequestParam(required = false) NodeType nodeType,
                       @RequestParam(required = false) String codeSyntax,@RequestParam(required=false) String tags,
                       @RequestParam(required=false) Boolean excludeThisNode,@RequestParam(required=false) Boolean excludeSubnodes,
                       @RequestParam(defaultValue="false") boolean confirmRichTextConversion,@RequestParam(required=false) String conversionRevision,
                       @RequestParam(required=false) Boolean italic,@RequestParam(required=false) Boolean underline,
                       @RequestParam(required=false) Boolean strikethrough) {
        TitleColor selected;
        try {
            selected = "KEEP".equals(color) ? null : TitleColor.valueOf(color);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid title color");
        }
        if(italic!=null || underline!=null || strikethrough!=null)
            service.update(nodeId,name,bold,selected,icon,contentReadOnly,nodeType,codeSyntax,tags,excludeThisNode,excludeSubnodes,
                    confirmRichTextConversion,conversionRevision,italic,underline,strikethrough);
        else if(confirmRichTextConversion)service.update(nodeId,name,bold,selected,icon,contentReadOnly,nodeType,codeSyntax,tags,excludeThisNode,excludeSubnodes,true,conversionRevision);
        else if(excludeThisNode!=null && excludeSubnodes!=null)service.update(nodeId,name,bold,selected,icon,contentReadOnly,nodeType,codeSyntax,tags,excludeThisNode,excludeSubnodes);
        else if(tags==null)service.update(nodeId,name,bold,selected,icon,contentReadOnly,nodeType,codeSyntax);
        else service.update(nodeId,name,bold,selected,icon,contentReadOnly,nodeType,codeSyntax,tags);
        return "redirect:/nodes/" + nodeId;
    }
}
