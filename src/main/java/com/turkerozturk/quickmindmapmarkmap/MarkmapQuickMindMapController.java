package com.turkerozturk.quickmindmapmarkmap;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import com.turkerozturk.children.Children;
import com.turkerozturk.children.ChildrenRepository;
import com.turkerozturk.helpers.NodeIcon;
import com.turkerozturk.node.Node;
import com.turkerozturk.node.NodeRepository;
import com.turkerozturk.node.properties.NodePropertiesService;
import jakarta.servlet.http.HttpServletRequest;
import com.turkerozturk.multipledatabases.RequiresTenant;
import com.turkerozturk.multipledatabases.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Controller
@RequiresTenant
public class MarkmapQuickMindMapController {

    @org.springframework.beans.factory.annotation.Autowired
    private com.turkerozturk.multipledatabases.TenantIcons tenantIcons;
    private String databaseIcon(){return tenantIcons==null ? com.turkerozturk.multipledatabases.TenantIcons.DEFAULT : tenantIcons.icon(TenantContext.getCurrentTenant());}

    private final ChildrenRepository childrenRepository;
    private final NodeRepository nodeRepository;
    private final ObjectMapper objectMapper;
    private final NodePropertiesService properties;

    public MarkmapQuickMindMapController(
            ChildrenRepository childrenRepository,
            NodeRepository nodeRepository,
            ObjectMapper objectMapper,
            NodePropertiesService properties
    ) {
        this.childrenRepository = childrenRepository;
        this.nodeRepository = nodeRepository;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    @ModelAttribute("markmapCanAdd")
    public boolean canAddChildren(HttpServletRequest request) {
        return request.isUserInRole("ADMIN") && properties.writable();
    }

    @GetMapping("/markmap-quick-mind-map/all")
    public String showAllRoots(
            @RequestParam(defaultValue = "3") int level,
            @RequestParam(defaultValue = "true") boolean icons,
            @RequestParam(defaultValue = "true") boolean colors,
            @RequestParam(defaultValue = "true") boolean foldChat,
            Model model
    ) {
        if (level < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "level değeri negatif olamaz.");
        }
        String tenantName = TenantContext.getCurrentTenant();
        ObjectNode root = objectMapper.createObjectNode();
        root.put("content", tenantName);
        root.putObject("payload").put("nodeId", 0);
        if(icons) ((ObjectNode)root.get("payload")).put("iconName",databaseIcon());
        ArrayNode branches = root.putArray("children");
        if (level > 0) {
            for (Children child : childrenRepository.findByFatherIdOrderBySequenceAsc(0)) {
                ObjectNode branch = createNodeRecursively(child, 1, level, icons, colors,
                        foldChat, new HashSet<>());
                if (branch != null) {
                    branches.add(branch);
                }
            }
        }
        try {
            model.addAttribute("markmapDataJson", objectMapper.writeValueAsString(root));
        } catch (JacksonException exception) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Markmap verisi JSON biçimine dönüştürülemedi.", exception);
        }
        model.addAttribute("rootNodeId", 0L);
        model.addAttribute("rootNodeName", tenantName);
        model.addAttribute("rootParentNodeId", 0L);
        model.addAttribute("maximumLevel", level);
        model.addAttribute("icons", icons);
        model.addAttribute("colors", colors);
        model.addAttribute("foldChat", foldChat);
        return "markmap-quick-mind-map";
    }

    /**
     * Örnek:
     * /markmap-quick-mind-map/2573?level=3&icons=true&colors=true&foldChat=true
     *
     * level=0 yalnızca kökü, level=1 kökü ve doğrudan çocuklarını gösterir.
     */
    @GetMapping("/markmap-quick-mind-map/{nodeId}")
    public String showMarkmapQuickMindMap(
            @PathVariable long nodeId,
            @RequestParam(defaultValue = "3") int level,
            @RequestParam(defaultValue = "true") boolean icons,
            @RequestParam(defaultValue = "true") boolean colors,
            @RequestParam(defaultValue = "true") boolean foldChat,
            Model model
    ) {
        if (level < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "level değeri negatif olamaz."
            );
        }

        Children root = childrenRepository.findByNodeId(nodeId);
        if (root == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Children tablosunda nodeId bulunamadı: " + nodeId
            );
        }

        Node rootDisplayNode = findDisplayNode(root);
        long rootParentNodeId = findNavigableParentNodeId(root, nodeId);

        ObjectNode markmapRoot = createNodeRecursively(
                root,
                0,
                level,
                icons,
                colors,
                foldChat,
                new HashSet<>()
        );

        if (markmapRoot == null) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Markmap kök düğümü oluşturulamadı."
            );
        }

        final String markmapDataJson;
        try {
            markmapDataJson = objectMapper.writeValueAsString(markmapRoot);
        } catch (JacksonException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Markmap verisi JSON biçimine dönüştürülemedi.",
                    exception
            );
        }

        model.addAttribute("rootNodeId", nodeId);
        model.addAttribute("rootNodeName", nullToEmpty(rootDisplayNode.getName()));
        model.addAttribute("maximumLevel", level);
        model.addAttribute("icons", icons);
        model.addAttribute("colors", colors);
        model.addAttribute("foldChat", foldChat);
        model.addAttribute("rootParentNodeId", rootParentNodeId);
        model.addAttribute("markmapDataJson", markmapDataJson);

        return "markmap-quick-mind-map";
    }

    /**
     * Parent ilişkisi Node içeriğinden değil Children ağacından alınır.
     * Bu nedenle master içeriğini gösteren alias düğümlerde de ağaçtaki gerçek
     * üst düğüme gidilir. Geçerli bir parent yoksa kökün kendisi döndürülür.
     */
    private long findNavigableParentNodeId(
            Children root,
            long rootNodeId
    ) {
        Long fatherId = root.getFatherId();

        if (fatherId != null && fatherId == 0) {
            return 0;
        }
        if (fatherId == null
                || fatherId < 0
                || fatherId == rootNodeId) {
            return rootNodeId;
        }

        Children parent = childrenRepository.findByNodeId(fatherId);

        return parent == null
                ? rootNodeId
                : fatherId;
    }

    private ObjectNode createNodeRecursively(
            Children treeNode,
            int currentLevel,
            int maximumLevel,
            boolean icons,
            boolean colors,
            boolean foldChat,
            Set<Long> currentPath
    ) {
        long treeNodeId = treeNode.getNodeId();

        // Aynı düğüm yalnız mevcut recursion yolunda engellenir. Böylece farklı
        // dallardaki geçerli alias kullanımları korunurken bozuk döngüler durur.
        if (!currentPath.add(treeNodeId)) {
            return null;
        }

        try {
            Node displayNode = findDisplayNode(treeNode);
            String nodeName = nullToEmpty(displayNode.getName());

            ObjectNode result = objectMapper.createObjectNode();
            result.put("content", nodeName);

            ObjectNode payload = result.putObject("payload");
            payload.put("nodeId", treeNodeId);
            // Creation must keep the exact occurrence id, including shared-only and 64-bit ids.
            payload.put("parentId", Long.toString(treeNodeId));
            payload.put("bold", displayNode.isBoldnessBit());
            payload.put("italic", displayNode.isItalic());
            payload.put("underline", displayNode.isUnderline());
            payload.put("strikethrough", displayNode.isStrikethrough());

            if (colors) {
                String color = normalizeHtmlColor(
                        displayNode.getTitleColorAsHtmlHex()
                );
                if (color != null) {
                    payload.put("color", color);
                }
            }

            if (icons) {
                String iconName = findIconName(displayNode);
                if (iconName != null) {
                    // Şablon bu adı /img/ctbicons/<ikon-adi>.png yoluna dönüştürür.
                    payload.put("iconName", iconName);
                }
            }

            boolean isFoldedChatNode =
                    currentLevel > 0
                            && foldChat
                            && "chat".equalsIgnoreCase(nodeName.trim());

            if (isFoldedChatNode) {
                // Markmap payload.fold=1 değerini başlangıçta kapalı düğüm olarak
                // yorumlar. Çocuklar JSON'da kalır ve tıklanınca tekrar açılabilir.
                payload.put("fold", 1);
            }

            ArrayNode childNodes = objectMapper.createArrayNode();

            if (currentLevel < maximumLevel) {
                List<Children> children =
                        childrenRepository.findByFatherIdOrderBySequenceAsc(
                                treeNodeId
                        );

                for (Children child : children) {
                    ObjectNode childNode = createNodeRecursively(
                            child,
                            currentLevel + 1,
                            maximumLevel,
                            icons,
                            colors,
                            foldChat,
                            currentPath
                    );

                    if (childNode != null) {
                        childNodes.add(childNode);
                    }
                }
            }

            result.set("children", childNodes);

            return result;
        } finally {
            currentPath.remove(treeNodeId);
        }
    }

    private String findIconName(Node displayNode) {
        NodeIcon icon = displayNode.getNodeIcon();
        if (icon == null || icon.getIconName() == null) {
            return null;
        }

        String iconName = icon.getIconName().trim();
        if (iconName.isEmpty() || "zero".equalsIgnoreCase(iconName)) {
            return null;
        }

        return iconName;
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
                    HttpStatus.NOT_FOUND,
                    "Node tablosunda kayıt bulunamadı: " + contentNodeId
            );
        }

        return node;
    }

    private String normalizeHtmlColor(String value) {
        if (value == null) {
            return null;
        }

        String normalized = value.trim().toUpperCase(Locale.ROOT);
        return normalized.matches("#[0-9A-F]{6}") ? normalized : null;
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
