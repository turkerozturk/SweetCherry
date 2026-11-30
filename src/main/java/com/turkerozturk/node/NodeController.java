/*
 * This file is part of the SweetCherry project.
 * Please refer to the project's README.md file for additional details.
 * https://github.com/turkerozturk/SweetCherry
 *
 * Copyright (c) 2024 Turker Ozturk
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/gpl-3.0.en.html>.
 */
package com.turkerozturk.node;

import com.turkerozturk.children.Children;
import com.turkerozturk.children.ChildrenService;
import com.turkerozturk.children.NaviNode;
import com.turkerozturk.helpers.highlighter.CodeHighLighter;
import com.turkerozturk.global.SafeRefererRedirect;
import com.turkerozturk.multipledatabases.TenantContext;
import com.turkerozturk.multipledatabases.RequiresTenant;
import com.turkerozturk.node.filter.FormSearch;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import com.turkerozturk.node.dtt.DttBridge;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.data.domain.Page;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.orm.jpa.JpaSystemException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.LinkedHashMap;

@Controller
public class NodeController {

    private static final Logger logger = LoggerFactory.getLogger(NodeController.class);

    @Autowired
    private MessageSource messageSource;
    @Autowired
    private NodeService nodeService;

    @Autowired
    private ChildrenService childrenService;

    @Autowired
    private NodeContentParserService nodeContentParserService;

    @Autowired
    private NodeDeletionService nodeDeletionService;

    @Autowired
    Filtered filtered;

    @Value("${myapp.debug:false}")
    private Boolean myappIsDebugEnabled;

    @com.turkerozturk.multipledatabases.RequiresTenant
    @GetMapping("/nodes")
    public String getAllNodesAsHtml(Model model, @RequestParam(required = false) String filter) {
        List<Node> nodes;
        if (filter != null && !filter.isEmpty()) {
            nodes = nodeService.getNodesByTagsContaining(filter);
        } else {
            nodes = nodeService.getNodes();
        }
        model.addAttribute("nodes", nodes);
        model.addAttribute("filter", filter); // Filtre degerini modelde sakla
        return "nodes"; // Bu, bir Thymeleaf sablonu olmalidir: src/main/resources/templates/nodes.html
    }

    public static final String NODES_ADVANCED = "nodesadvanced";
    private final int[] PAGE_SIZE_OPTIONS = {1,5,10,30,50,100,500,1000,10000,100000};

    public static final int DEFAULT_PAGE_SIZE = 30;

    /**
     * Redirects historical search links to the maintained binding-based form.
     * @deprecated Use {@link #postForm(FormSearch, BindingResult, Model, String)} for search results.
     */
    @Deprecated(since = "1", forRemoval = false)
    @RequestMapping(value = "/nodesadvanced", method = {RequestMethod.GET, RequestMethod.POST})
    @RequiresTenant
    public String getAllNodesAdvancedAsHtml(Model model) {
        return "redirect:/nodesadvancedwithbinding";
    }

    /*
    //@ModelAttribute("allNodeIcons")
    public LinkedHashSet<NodeIcon> populateNodeIcons() {
        return new LinkedHashSet<NodeIcon>(Arrays.asList(NodeIcon.values()));
    }
    */

    // bilgi: asagida commented olan getmappingli metod, veri getirmeden sadece formu gostermek icin idi.
    // bilgi: artik hem get hem post icin tek metod kullaniyoruz. GET ile gelindiginde FormSearch sinifinda tanimli
    // bilgi: default degerleri sql native querye gonderdigi icin ilk sayfa verisi geliyor. Onceki get metodunda yoktu.
    /*
    @GetMapping("nodesadvancedwithbinding")
    public String getForm() {

        return "/nodesadvancedwithbinding";
    }
    */

    /**
     * This is the main advnced find form page.
     * @param formSearch
     * @param bindingResult
     * @param model
     * @param viewMode
     * @return
     */
    @Autowired private com.turkerozturk.node.tags.NodeTagService searchTagService;
    @Autowired private com.turkerozturk.node.filter.AdvancedNodeSearch advancedSearch;

    @RequestMapping(value = "/nodesadvancedwithbinding", method = {RequestMethod.GET, RequestMethod.POST})
    @RequiresTenant
    public String postForm(@Valid FormSearch formSearch, BindingResult bindingResult, Model model,
                           @CookieValue(value = "viewMode", defaultValue = "tree") String viewMode) {

        // bilgi: GET ve POST metodlari arasinda fark olursa, ayirdetmek icin asagidaki iki satir kullanilabilir.
        // , HttpServletRequest request
        // String method = request.getMethod();

        Page<Node> nodes = nodeService.getFilteredFormNodes(formSearch, bindingResult);



        model.addAttribute("pageNumber", nodes.getNumber());
        model.addAttribute("nodes", nodes);
        model.addAttribute("searchTags", searchTagService.catalogue());
        model.addAttribute("batchWritable",nodeDeletionService != null && nodeDeletionService.isCurrentTenantWritable());
        model.addAttribute("searchSyntaxes", advancedSearch.syntaxes());
        model.addAttribute("viewMode", viewMode);
        if ("mobile".equals(viewMode)) {
            return "nodesadvancedwithbindingMobile";
        } else {
            return "nodesadvancedwithbinding"; // bilgi bu formsearch sablonunu iceriyor.
            // bilgi bu calisiyor ama sadece mavi form kismi icin: return "formsearch";
        }

    }

    /**
     * @deprecated
     * This method is long coding version. Use  {@link #postForm(FormSearch, BindingResult, Model, String)} instead.
     * @param model
     * @param pageNumber
     * @param pageSize
     * @param oldPageSizeAsString
     * @param nodeIcons
     * @param tagsFilter
     * @param nameStartsWith
     * @param nameFilter
     * @param textFilter
     * @param tsCreationStartFilter
     * @param tsCreationEndFilter
     * @param tsModificationStartFilter
     * @param tsModificationEndFilter
     * @param nodeIdStartFilter
     * @param nodeIdEndFilter
     * @param syntaxFilter
     * @return
     */
    @Deprecated(since = "1", forRemoval = false)
    // Retired implementation retained for reference; no HTTP mapping.
    public String getAllNodesAdvancedAsHtml(Model model,
                                            @RequestParam(required = false) Integer pageNumber,
                                            @RequestParam(required = false) Integer pageSize,
                                            @RequestParam(required = false) String oldPageSizeAsString,
                                            @RequestParam(required = false) Long nodeIcons,
                                            @RequestParam(required = false) String tagsFilter,
                                            @RequestParam(required = false) boolean nameStartsWith,
                                            @RequestParam(required = false) String nameFilter,
                                            @RequestParam(required = false) String textFilter,
                                            @RequestParam(required = false) String tsCreationStartFilter,
                                            @RequestParam(required = false) String tsCreationEndFilter,
                                            @RequestParam(required = false) String tsModificationStartFilter,
                                            @RequestParam(required = false) String tsModificationEndFilter,
                                            @RequestParam(required = false) String nodeIdStartFilter,
                                            @RequestParam(required = false) String nodeIdEndFilter,
                                            @RequestParam(required = false) String syntaxFilter
                                            ) {



        filtered.process( pageNumber,
                pageSize,
                oldPageSizeAsString,
                nodeIcons,
                tagsFilter,
                nameStartsWith,
                nameFilter,
                textFilter,
                tsCreationStartFilter,
                tsCreationEndFilter,
                tsModificationStartFilter,
                tsModificationEndFilter,
                nodeIdStartFilter,
                nodeIdEndFilter,
                syntaxFilter);

        logger.info(filtered.toString());





        model.addAttribute("selectedIcon", filtered.getNodeIcons());
        model.addAttribute("nodeIdStartFilter", filtered.getNodeIdStartFilter());
        model.addAttribute("nodeIdEndFilter", filtered.getNodeIdEndFilter());
        model.addAttribute("tsCreationStartFilter", filtered.getTsCreationStartFilter());
        model.addAttribute("tsCreationEndFilter", filtered.getTsCreationEndFilter());
        model.addAttribute("tsModificationStartFilter", filtered.getTsModificationStartFilter());
        model.addAttribute("tsModificationEndFilter", filtered.getTsModificationEndFilter());

        model.addAttribute("nameFilter", filtered.getNameFilter());
        model.addAttribute("textFilter", filtered.getTextFilter());
        model.addAttribute("tagsFilter", filtered.getTagsFilter());
        model.addAttribute("syntaxFilter", filtered.getSyntaxFilter());


        model.addAttribute("nodes", filtered.getNodes());
        model.addAttribute("oldPageSize", filtered.getOldPageSize());
        model.addAttribute("pages", filtered.getPages());
        model.addAttribute("nodeIcons", filtered.getSortedIcons());


        model.addAttribute("pageSizeOptions", PAGE_SIZE_OPTIONS);
        model.addAttribute("pageNumber", filtered.getPageNumber());
        model.addAttribute("pageSize", filtered.getPageSize());

        model.addAttribute("pageTitle", "Düğümler");

        return NODES_ADVANCED;
    }


// TODO model.addAttribute("icons", nodeIconService.getAllIcons());

    @GetMapping({"/", "/rootnode", "/nodes/0"})
    public String getRootNodesAsHtml(Model model, HttpServletRequest request, Locale locale,
                                     @RequestParam(value = "lang", required = false) String lang
            , @CookieValue(value = "viewMode", defaultValue = "tree") String viewMode) {

        // bilgi dil degisikligi durumunda bu metoda yonleniyor. Geldigi sayfayi ogrenip geri yonlendiriyoruz oraya.
        // BASLA dil degisikligi yonlendirmesi
        if (lang != null) {
            return "redirect:" + SafeRefererRedirect.target(request);
        } else {
          //  return "Language parameter is not present";
        }
        // BITTI dil degisikligi yonlendirmesi

        model.addAttribute("isRootNode", true);

        /* bilgi: this code is moved to UploadController.java
        String exampleDataSource="name=My Database\n" +
                "security-role=USER\n" +
                "datasource.url=jdbc:sqlite:C:/Users/username/Documents/CTB/myDatabase.ctb\n" +
                "datasource.driver-class-name=org.sqlite.JDBC\n" +
                "# datasource.username=admin\n" +
                "# datasource.password=admin\n" +
                "datasource.init-mode=always\n" +
                "# https://www.baeldung.com/multitenancy-with-spring-data-jpa";

        model.addAttribute("exampleDataSource", exampleDataSource);

        model.addAttribute("codeHighLighter", new CodeHighLighter());

        */
        
        String dataSourceMessage = null;

        if (model.getAttribute("dataSourceOperationError") != null) {
            return "selectdatasource";
        }

        if (!TenantContext.hasCurrentTenant()) {
            dataSourceMessage = messageSource.getMessage("selectdatasource.please_select_a_datasource",
                    null, locale);
            model.addAttribute("dataSourceMessage", dataSourceMessage);
            return "selectdatasource";
        }

        viewMode = com.turkerozturk.global.ViewController.normalizeMode(viewMode);
        if ("tree".equals(viewMode)) {
            var target = org.springframework.web.util.UriComponentsBuilder.fromPath("/tree");
            String token = request.getParameter("_tenantView");
            if (token != null) target.queryParam("_tenantView", token);
            return "redirect:" + target.build().encode().toUriString();
        }

        model.addAttribute("canDeleteNode", nodeDeletionService.isCurrentTenantWritable());

        try {
            final long rootNodeId = 0;
            List<NaviNode> childNodes = childrenService.getNaviNodesByFatherId(rootNodeId);
            model.addAttribute("childNodes", childNodes);

            // yeni satira gecis islemindeki bir problemle alakali, daha onceki commit ve notlarda aciklamasi var
            model.addAttribute ( "newlinechar" , '\n' ) ;


        } catch(InvalidDataAccessApiUsageException e) {

            dataSourceMessage = messageSource.getMessage("selectdatasource.please_select_a_datasource",
                    null, locale);
            //dataSourceMessage = "No Datasource: Please Select A Data Source.";
            logger.warn(dataSourceMessage + " InvalidDataAccessApiUsageException: " + e.getMessage());

            

            model.addAttribute("dataSourceMessage", dataSourceMessage);


            
            return "selectdatasource";

        } catch (JpaSystemException e) {

            dataSourceMessage = messageSource.getMessage("selectdatasource.invalid_or_different_CTB_database",
                    null, locale);

            
            logger.error(dataSourceMessage + " JpaSystemException: " + e.getMessage());

            model.addAttribute("dataSourceMessage", dataSourceMessage);



            

            return "selectdatasource";
        }

        List<NaviNode> siblingNaviNodes = childrenService.getNaviNodesByFatherId(0);

        if(myappIsDebugEnabled) {
            logger.info("DEBUG siblingNaviNodes:");
            for (NaviNode siblingNode : siblingNaviNodes) {
                logger.info(
                        siblingNode.sequence() + ", sibling: " +
                                siblingNode.nodeId() + ", " +
                                siblingNode.name() + ", prev: " +
                                siblingNode.prevSiblingNodeId() + ", next: " +
                                siblingNode.nextSiblingNodeId() + ", readonly: " +
                                siblingNode.isReadOnly()
                );
            }
        }
        model.addAttribute("siblingNaviNodes", siblingNaviNodes);



        model.addAttribute("viewMode", viewMode);

        homeActivity.populate(model);
        return "node/mobileReader";

    }


    


    /** Returns one level of navigation while preserving shared-reference IDs. */
    @GetMapping("/nodes/navigation/children")
    @RequiresTenant
    @ResponseBody
    public List<NavigationChild> navigationChildren(@RequestParam long fatherId) {
        if (fatherId < 0 || (fatherId != 0 && childrenService.findById(fatherId) == null)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return childrenService.getNaviNodesByFatherId(fatherId).stream()
                .map(child -> new NavigationChild(child.nodeId(), child.name(),
                        child.nodeIcon().getIconName(), child.hasChildren(),
                        child.titleColorAsHtmlHex(), child.isReadOnly(), child.boldnessBit(),child.excludedFromSearch(),child.bookmarked(),child.hasTags(),child.tags(),child.displayId(),child.displayDate(),child.shared(),child.sharedMaster(),child.getTitleStyleCss()))
                .toList();
    }

    public record NavigationChild(long nodeId, String name, String iconName,
                                  boolean hasChildren, String titleColor, boolean readOnly, boolean bold,boolean excludedFromSearch,boolean bookmarked,boolean hasTags,String tags,String displayId,String displayDate, boolean shared, boolean sharedMaster, String titleStyleCss) {
        public NavigationChild(long nodeId,String name,String iconName,boolean hasChildren,String titleColor,boolean readOnly,boolean bold,boolean excludedFromSearch,boolean bookmarked,boolean hasTags,String tags,String displayId,String displayDate,boolean shared,boolean sharedMaster){this(nodeId,name,iconName,hasChildren,titleColor,readOnly,bold,excludedFromSearch,bookmarked,hasTags,tags,displayId,displayDate,shared,sharedMaster,"");}
        public NavigationChild(long nodeId,String name,String iconName,boolean hasChildren,String titleColor,boolean readOnly,boolean bold,boolean excludedFromSearch,boolean bookmarked,boolean hasTags,String tags){this(nodeId,name,iconName,hasChildren,titleColor,readOnly,bold,excludedFromSearch,bookmarked,hasTags,tags,"","",false,false);}
        public NavigationChild(long nodeId,String name,String iconName,boolean hasChildren,String titleColor,boolean readOnly,boolean bold,boolean excludedFromSearch,boolean bookmarked,boolean hasTags){this(nodeId,name,iconName,hasChildren,titleColor,readOnly,bold,excludedFromSearch,bookmarked,hasTags,"");}
        public NavigationChild(long nodeId,String name,String iconName,boolean hasChildren,String titleColor,boolean readOnly,boolean bold,boolean excludedFromSearch,boolean bookmarked){this(nodeId,name,iconName,hasChildren,titleColor,readOnly,bold,excludedFromSearch,bookmarked,false);}
        public NavigationChild(long nodeId,String name,String iconName,boolean hasChildren,String titleColor,boolean readOnly,boolean bold){this(nodeId,name,iconName,hasChildren,titleColor,readOnly,bold,false,false);}
    }

    @Value("${myapp.tree.default-width:600}")
    private int treeDefaultWidth = 600;

    /** Opens a persistent desktop tree with content loaded independently. */
    @GetMapping("/tree")
    @RequiresTenant
    public String treeWorkspace(Model model, @RequestParam(defaultValue = "0") long nodeId) {
        if (nodeId < 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        model.addAttribute("initialNodeId", nodeId);
        model.addAttribute("treeDefaultWidth", Math.max(20, Math.min(1900, treeDefaultWidth)));
        model.addAttribute("viewMode", "tree");
        return "node/treeWorkspace";
    }

    /** Reuses the normal node preparation and permissions for an AJAX content fragment. */
    @Autowired
    private com.turkerozturk.richtext.experimental.RichTextRenderingService richTextRenderingService;

    @Autowired
    private com.turkerozturk.home.HomeActivityService homeActivity;

    @Autowired
    private DttBridge dttBridge;

    @GetMapping("/tree/content/{nodeId}")
    @RequiresTenant
    public String treeContent(@PathVariable long nodeId, Model model, HttpServletRequest request,
                              HttpServletResponse response) {
        if (nodeId == 0) {
            model.addAttribute("isRootNode", true);
            model.addAttribute("canDeleteNode", nodeDeletionService.isCurrentTenantWritable());
            homeActivity.populate(model);
        } else {
            request.setAttribute("newRichTextView", Boolean.TRUE);
            prepareNodePage(nodeId, model, request, "tree");
            if (dttBridge.populate((Node) model.getAttribute("node"), model)) {
                response.setHeader("Cache-Control", "no-store");
            }
            model.addAttribute("isRootNode", false);
        }
        return "node/treeContentFragment :: treeContent";
    }

    @Autowired
    private com.turkerozturk.exportmindmap.MindMapTextContent clipboardContent;

    @GetMapping(value = "/nodes/{nodeId}/clipboard", produces = "text/plain;charset=UTF-8")
    @RequiresTenant
    @ResponseBody
    public ResponseEntity<String> clipboard(@PathVariable long nodeId, @RequestParam String _tenantView) {
        Node node = nodeService.findDisplayNode(nodeId);
        if (node == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        String body = clipboardContent.text(node.getNodeId(), node.getSyntax(), node.getTxt());
        String title = Objects.toString(node.getName(), "");
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(body.isEmpty() ? title : title + "\n\n" + body);
    }

    /** Opens maintained views while migrating legacy desktop/mobile selections. */
    @GetMapping("/nodes/{nodeId}")
    @RequiresTenant
    public String getNodeAsHtml(@PathVariable long nodeId, Model model, HttpServletRequest request,
                                @CookieValue(value = "viewMode", defaultValue = "tree") String viewMode) {
        viewMode = com.turkerozturk.global.ViewController.normalizeMode(viewMode);
        if ("tree".equals(viewMode)) {
            var target = org.springframework.web.util.UriComponentsBuilder.fromPath("/tree").queryParam("nodeId", nodeId);
            String token = request.getParameter("_tenantView");
            if (token != null) target.queryParam("_tenantView", token);
            return "redirect:" + target.build().encode().toUriString();
        }
        return prepareNodePage(nodeId, model, request, viewMode);
    }

    /** Shares node preparation between the mobile page and the protected workspace fragment. */
    private String prepareNodePage(long nodeId, Model model, HttpServletRequest request, String viewMode) {

        model.addAttribute("canDeleteNode", nodeDeletionService.isCurrentTenantWritable());
        model.addAttribute("requestedNodeId", nodeId);


        Children nodeInChildrenTable = childrenService.findById(nodeId);
        if (nodeInChildrenTable == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }


        boolean isRealNode = nodeInChildrenTable.getMasterId() == null
                || nodeInChildrenTable.getMasterId() == 0; // bilgi eski dblerde null var, yenilerde 0 var.
        model.addAttribute("isSharedNode", !isRealNode);
        model.addAttribute("canEditNodeContent", false);
        if (!isRealNode) {
            model.addAttribute("masterNodeId", nodeInChildrenTable.getMasterId());
        }
        if(isRealNode) {



            Node node = nodeService.findById(nodeId);
            if(node!=null && com.turkerozturk.node.audit.AuditSql.TAG.equals(node.getTags())){model.addAttribute("auditHelper",true);model.addAttribute("canDeleteNode",false);}
            if(node!=null && TrashSql.TAG.equals(node.getTags())){model.addAttribute("trashHelper",true);model.addAttribute("canDeleteNode",false);}
            model.addAttribute("canEditNodeContent", node != null && node.getSyntax() != null
                    && !"custom-colors".equals(node.getSyntax())
                    && !node.isReadOnly());
            node.setMasterNode(true);
            nodeService.prepareFatherNode(node);
           // System.out.println("FATHERR: " + node.getFatherNode().getName());
        /*
        System.out.println("MASTER: " + node.getChildren().getMasterId());
        Long masterId = node.getChildren().getMasterId();
        boolean isSharedNode = false;
        if(masterId == null || masterId == 0) {

        } else {
            isSharedNode = true;
        }
        */

            // model.addAttribute("isSharedNode", isSharedNode);

            // breadcrumbs set etme hesaplamisini ayri metod yapma sebebim, gerektiginde kullanip, sql ile yormamak.
            node.setBreadcrumbs(nodeService.addBreadcrumbs(nodeId));


            if (!("custom-colors".equals(node.getSyntax()) && ("reader".equals(viewMode)
                    || Boolean.TRUE.equals(request.getAttribute("newRichTextView"))))) {
                node = nodeContentParserService.parseNodeContent(node, request);
            }


            List<Long> sharedNodeIds = childrenService.getSharedNodeIdsByMasterId(nodeId);
            model.addAttribute("sharedNodeIds", sharedNodeIds);


            long parentNodeId = node.getChildren().getFatherId(); // childrenService.findById(nodeId).getFatherId();
            model.addAttribute("parentNodeId", parentNodeId);

            // List<Long> sharedNodeIds = node.getChildren().

            //logger.info("*** parentNodeId: " + parentNodeId + ", node.name: " + node.getName());

            model.addAttribute("node", node);



            // yeni satira gecis islemindeki bir problemle alakali, daha onceki commit ve notlarda aciklamasi var
            model.addAttribute ( "newlinechar" , '\n' ) ;

            // for debugging content, colorize node.txt to xml if it is not plain-text
            if(!node.getSyntax().equals("plain-text")) {
                String debugTxt = CodeHighLighter.highlightLanguage("xml", node.getTxt());
                model.addAttribute ( "debugTxt" , debugTxt ) ;
            }

            model.addAttribute("myappIsDebugEnabled", myappIsDebugEnabled);






            if(node.getTxtAsHtml() != null && NodeContentParserService.isHtmlContentEmpty(node.getTxtAsHtml())) {
                model.addAttribute("hasEmptyContent", true);
            } else if (node.getTxt().trim().length() == 0) {
                model.addAttribute("hasEmptyContent", true);

            }



            List<NaviNode> siblingNaviNodes = childrenService.getNaviNodesByFatherId(parentNodeId);
            model.addAttribute("siblingNaviNodes", siblingNaviNodes);

            NaviNode prevSiblingNaviNode = null;
            NaviNode nextSiblingNaviNode = null;

            for (int i = 0; i < siblingNaviNodes.size(); i++) {
                NaviNode siblingNode = siblingNaviNodes.get(i);

                if (siblingNode.nodeId() == node.getNodeId()) {
                    // Önceki sibling node'u al (eğer varsa)
                    if (i > 0) {
                        prevSiblingNaviNode = siblingNaviNodes.get(i - 1);
                    }

                    // Sonraki sibling node'u al (eğer varsa)
                    if (i < siblingNaviNodes.size() - 1) {
                        nextSiblingNaviNode = siblingNaviNodes.get(i + 1);
                    }

                    // Bulduktan sonra döngüden çık
                    break;
                }
            }

            model.addAttribute("prevSiblingNaviNode", prevSiblingNaviNode);
            model.addAttribute("nextSiblingNaviNode", nextSiblingNaviNode);

            /*
            for (NaviNode siblingNode : siblingNaviNodes) {
                logger.info(
                        siblingNode.sequence() + ", sibling: " +
                                siblingNode.nodeId() + ", " +
                                siblingNode.name() + ", prev: " +
                                siblingNode.prevSiblingNodeId() + ", next: " +
                                siblingNode.nextSiblingNodeId()
                );
            }
            */

        } else { // bilgi Gercek dugum degil, shared node.
            Node node = nodeService.findById(nodeInChildrenTable.getMasterId());
            if (node == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            node.setMasterNode(false);

            long parentNodeId = nodeInChildrenTable.getFatherId();
            Node parent = parentNodeId == 0 ? null : nodeService.findDisplayNode(parentNodeId);
            if (parentNodeId != 0 && parent == null) {
                parentNodeId = 0;
            }
            node.setFatherNode(parent);

            LinkedHashMap<Long, String> breadcrumbs = parentNodeId == 0
                    ? new LinkedHashMap<>() : nodeService.addBreadcrumbs(parentNodeId);
            breadcrumbs.put(nodeId, node.getName());
            node.setBreadcrumbs(breadcrumbs);

            if (!("custom-colors".equals(node.getSyntax()) && ("reader".equals(viewMode)
                    || Boolean.TRUE.equals(request.getAttribute("newRichTextView"))))) {
                node = nodeContentParserService.parseNodeContent(node, request);
            }

            model.addAttribute("node", node);



            model.addAttribute("parentNodeId", parentNodeId);

            List<NaviNode> siblings = childrenService.getNaviNodesByFatherId(parentNodeId);
            model.addAttribute("siblingNaviNodes", siblings);
            for (int i = 0; i < siblings.size(); i++) {
                if (siblings.get(i).nodeId() == nodeId) {
                    if (i > 0) {
                        model.addAttribute("prevSiblingNaviNode", siblings.get(i - 1));
                    }
                    if (i + 1 < siblings.size()) {
                        model.addAttribute("nextSiblingNaviNode", siblings.get(i + 1));
                    }
                    break;
                }
            }





        }





        Node reminderNode = (Node) model.getAttribute("node");
        if (reminderNode != null && com.turkerozturk.node.reminders.ReminderStore.isTag(reminderNode.getTags())) {
            model.addAttribute("reminderHelper",true);model.addAttribute("canDeleteNode",false);model.addAttribute("canEditNodeContent",false);
        }

        if ("reader".equals(viewMode) || Boolean.TRUE.equals(request.getAttribute("newRichTextView"))) {
            Node contentNode = (Node) model.getAttribute("node");
            if (contentNode != null && "custom-colors".equals(contentNode.getSyntax())) {
                var session = request.getSession(false);
                String token = session == null ? null : (String) session.getAttribute(
                        com.turkerozturk.multipledatabases.TenantContext.SESSION_VARIABLE__TENANT_VIEW_TOKEN);
                contentNode.setTxtAsHtml(richTextRenderingService.renderLive(contentNode, token));
            }
        }

        model.addAttribute("childNodes", childrenService.getNaviNodesByFatherId(nodeId));

        model.addAttribute("viewMode", viewMode);

        var navigation=(List<NaviNode>)model.getAttribute("siblingNaviNodes");
        model.addAttribute("nodeBookmarked",navigation!=null && navigation.stream().anyMatch(item->item.nodeId()==nodeId && item.bookmarked()));
        return "node/mobileReader";




    }


    @GetMapping("/findNodeIdsUntilFatherId")
    public ResponseEntity<List<Long>> findNodeIdsUntilFatherId(@RequestParam long startNodeId) {
        List<Long> nodeIds = nodeService.findAllNodeIdsUntilFatherId(startNodeId);
        return ResponseEntity.ok(nodeIds);
    }

    @GetMapping("/nodes/timeline/created") @RequiresTenant
    public String getTimelineCreated(Model model,@RequestParam(defaultValue="50") String limit,
            @RequestParam(defaultValue="created") String sort,@RequestParam(defaultValue="desc") String direction){return timeline(model,limit,sort,direction,TimelineKind.CREATED);}
    @GetMapping("/nodes/timeline/modified") @RequiresTenant
    public String getTimelineModified(Model model,@RequestParam(defaultValue="50") String limit,
            @RequestParam(defaultValue="modified") String sort,@RequestParam(defaultValue="desc") String direction){return timeline(model,limit,sort,direction,TimelineKind.MODIFIED);}
    @GetMapping("/nodes/shared") @RequiresTenant
    public String getSharedNodes(Model model,@RequestParam(defaultValue="50") String limit,
            @RequestParam(defaultValue="modified") String sort,@RequestParam(defaultValue="desc") String direction){
        return timeline(model,limit,sort,direction,TimelineKind.SHARED);
    }
    @GetMapping("/nodes/url-contents") @RequiresTenant
    public String getUrlContents(Model model,@RequestParam(defaultValue="50") String limit,
            @RequestParam(defaultValue="modified") String sort,@RequestParam(defaultValue="desc") String direction){
        return timeline(model,limit,sort,direction,TimelineKind.URL_CONTENTS);
    }
    private enum TimelineKind { CREATED, MODIFIED, SHARED, URL_CONTENTS }
    private String timeline(Model model,String limit,String sort,String direction,TimelineKind kind){
        boolean modified=kind!=TimelineKind.CREATED,sharedOnly=kind==TimelineKind.SHARED;
        boolean urlContents=kind==TimelineKind.URL_CONTENTS;
        int rows=timelineLimit(limit,model);
        if(!java.util.Set.of("id","parent","name","created","modified").contains(sort))sort=modified?"modified":"created";
        if(!java.util.Set.of("asc","desc").contains(direction))direction="desc";
        var form=new FormSearch();form.setPageSize(rows);form.setSortBy(sort);form.setSortDirection(direction);form.setSharedOnly(sharedOnly);form.setUrlContentsOnly(urlContents);
        model.addAttribute("nodes",advancedSearch.search(form).getContent());
        model.addAttribute("timelineSort",sort);model.addAttribute("timelineDirection",direction);
        model.addAttribute("timelineShared",sharedOnly);
        model.addAttribute("timelineUrlContents",urlContents);
        model.addAttribute("timelinePath",urlContents?"/nodes/url-contents":sharedOnly?"/nodes/shared":modified?"/nodes/timeline/modified":"/nodes/timeline/created");
        model.addAttribute("timelineTitleKey",urlContents?"timeline.urlContents":sharedOnly?"timeline.shared":modified?"timeline.recentModified":"timeline.recentCreated");
        return "node/timeline";
    }

    /** Bounds the query even for malformed/oversized URL parameters; keeps the page usable. */
    private int timelineLimit(String value, Model model) {
        int limit = 50;
        try {
            if (value == null || !value.matches("[0-9]{1,4}")) throw new IllegalArgumentException();
            int parsed = Integer.parseInt(value);
            if (parsed < 1 || parsed > 5000) throw new IllegalArgumentException();
            limit = parsed;
        } catch (IllegalArgumentException error) { model.addAttribute("timelineLimitError",true); }
        model.addAttribute("timelineLimit",limit);
        return limit;
    }

    /** Metadata only: no rich-text rendering or content parsing for the timeline drawer. */
    @GetMapping("/nodes/{nodeId}/info")
    @RequiresTenant
    public String timelineNodeInfo(@PathVariable long nodeId, Model model) {
        if (nodeId <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var occurrence = childrenService.findById(nodeId);
        if (occurrence == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        long master = occurrence.getMasterId() == null || occurrence.getMasterId() == 0
                ? nodeId : occurrence.getMasterId();
        var node = nodeService.findById(master);
        if (node == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        node.setMasterNode(master == nodeId);
        model.addAttribute("node",node);
        model.addAttribute("sharedNodeIds",childrenService.getSharedNodeIdsByMasterId(master));
        return "node/nodeInfoFragment :: info";
    }

    // bilgi yeni 20 nisan







}
