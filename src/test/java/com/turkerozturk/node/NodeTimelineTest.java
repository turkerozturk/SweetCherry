package com.turkerozturk.node;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.context.support.StaticMessageSource;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.StringTemplateResolver;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.web.servlet.JakartaServletWebApplication;
import org.springframework.mock.web.MockServletContext;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class NodeTimelineTest {
    @Test void urlContentsUseTimelineTemplateSortingAndIndependentFilters()throws Exception{
        var controller=new NodeController();var service=mock(com.turkerozturk.node.filter.AdvancedNodeSearch.class);
        ReflectionTestUtils.setField(controller,"advancedSearch",service);when(service.search(any())).thenReturn(org.springframework.data.domain.Page.empty());
        var model=new ExtendedModelMap();model.addAttribute("tenantViewToken","token");
        assertThat(controller.getUrlContents(model,"125","name","asc")).isEqualTo("node/timeline");
        var form=org.mockito.ArgumentCaptor.forClass(com.turkerozturk.node.filter.FormSearch.class);verify(service).search(form.capture());
        assertThat(form.getValue().isUrlContentsOnly()).isTrue();assertThat(form.getValue().isSharedOnly()).isFalse();assertThat(form.getValue().getPageSize()).isEqualTo(125);
        assertThat(model.get("timelineTitleKey")).isEqualTo("timeline.urlContents");assertThat(render(model)).contains("URL Contents","/nodes/url-contents","_tenantView=token");
        var invalid=new ExtendedModelMap();controller.getUrlContents(invalid,"99999999","bad","bad");assertThat(invalid.get("timelineSort")).isEqualTo("modified");assertThat(invalid.get("timelineLimit")).isEqualTo(50);
        var recent=new ExtendedModelMap();controller.getTimelineCreated(recent,"50","created","desc");assertThat(recent.get("timelineUrlContents")).isEqualTo(false);
    }
    @Test void explorationListsRequireTenantAndRejectStalePageTokens()throws Exception{
        var controller=new NodeController();var search=mock(com.turkerozturk.node.filter.AdvancedNodeSearch.class);
        ReflectionTestUtils.setField(controller,"advancedSearch",search);when(search.search(any())).thenReturn(org.springframework.data.domain.Page.empty());
        var mvc=org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup(controller)
                .addInterceptors(new com.turkerozturk.multipledatabases.TenantRequiredInterceptor()).build();
        var session=new org.springframework.mock.web.MockHttpSession();session.setAttribute(com.turkerozturk.multipledatabases.TenantContext.SESSION_VARIABLE__TENANT_VIEW_TOKEN,"current");
        try{
            com.turkerozturk.multipledatabases.TenantContext.clear();
            for(String path:List.of("/nodes/shared","/nodes/url-contents"))mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(path)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().is3xxRedirection());
            com.turkerozturk.multipledatabases.TenantContext.setCurrentTenant("Demo");
            for(String path:List.of("/nodes/shared","/nodes/url-contents"))mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(path).session(session).param("_tenantView","old")).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isConflict());
            verifyNoInteractions(search);
            for(String path:List.of("/nodes/shared","/nodes/url-contents"))mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(path).session(session).param("_tenantView","current")).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.view().name("node/timeline"));
            verify(search,times(2)).search(any());
        }finally{com.turkerozturk.multipledatabases.TenantContext.clear();}
    }
    @Test void onlyUrlContentsAddAStoredContentColumn()throws Exception {
        var controller=new NodeController();var search=mock(com.turkerozturk.node.filter.AdvancedNodeSearch.class);ReflectionTestUtils.setField(controller,"advancedSearch",search);
        var empty=new Node();empty.setNodeId(1);empty.setName("https://example.org Empty");empty.setListHasContent(false);
        var saved=new Node();saved.setNodeId(2);saved.setName("https://example.org Saved");saved.setListHasContent(true);
        when(search.search(any())).thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(empty,saved)));
        var model=new ExtendedModelMap();controller.getUrlContents(model,"50","name","asc");
        var page=org.jsoup.Jsoup.parse(render(model));assertThat(page.select("thead th")).hasSize(6);
        assertThat(page.select("tbody tr").get(0).children().last().text()).isEqualTo("No");assertThat(page.select("tbody tr").get(1).children().last().text()).isEqualTo("Yes");
        model=new ExtendedModelMap();controller.getTimelineModified(model,"50","name","asc");assertThat(org.jsoup.Jsoup.parse(render(model)).select("thead th")).hasSize(5);
    }
    @Test void sharedNodesUseTimelineTemplateAndKeepFilterAcrossSortingAndLimits()throws Exception{
        var controller=new NodeController();var service=mock(com.turkerozturk.node.filter.AdvancedNodeSearch.class);
        ReflectionTestUtils.setField(controller,"advancedSearch",service);when(service.search(any())).thenReturn(org.springframework.data.domain.Page.empty());
        var model=new ExtendedModelMap();model.addAttribute("tenantViewToken","token");
        assertThat(controller.getSharedNodes(model,"125","name","asc")).isEqualTo("node/timeline");
        var form=org.mockito.ArgumentCaptor.forClass(com.turkerozturk.node.filter.FormSearch.class);verify(service).search(form.capture());
        assertThat(form.getValue().isSharedOnly()).isTrue();assertThat(form.getValue().getPageSize()).isEqualTo(125);
        assertThat(form.getValue().getSortBy()).isEqualTo("name");assertThat(model.get("timelineTitleKey")).isEqualTo("timeline.shared");
        assertThat(render(model)).contains("/nodes/shared", "_tenantView=token");
        var recent=new ExtendedModelMap();controller.getTimelineCreated(recent,"50","created","desc");assertThat(recent.get("timelineShared")).isEqualTo(false);
    }
    @Test void createdTimelineRendersListAndEscapesNodeName() throws Exception {
        var controller = new NodeController(); var service = mock(com.turkerozturk.node.filter.AdvancedNodeSearch.class);
        ReflectionTestUtils.setField(controller, "advancedSearch", service);
        var node = new Node(); node.setNodeId(55); node.setName("<script>unsafe</script>");
        node.setNodeIcon(com.turkerozturk.helpers.NodeIcon.CT_HOME);
        node.setListParentId(44);node.setListParentName("<Parent>");
        node.setCreationTimestamp(1790624738L); node.setLastSaveTimestamp(1790624738L);
        when(service.search(any())).thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(node)));
        var model = new ExtendedModelMap(); model.addAttribute("tenantViewToken", "old-token");
        assertThat(controller.getTimelineCreated(model,"50","created","desc")).isEqualTo("node/timeline");
        assertThat(render(model)).contains("&lt;script&gt;unsafe&lt;/script&gt;", "_tenantView=old-token", "/nodes/55/info", "/img/ctbicons/ct_home.png", "max=\"5000\"", "&lt;Parent&gt;", "/nodes/44", "sort=parent", "target=\"_blank\"");
    }
    @Test void modifiedTimelineRendersAnEmptyList() throws Exception {
        var controller = new NodeController(); var service = mock(com.turkerozturk.node.filter.AdvancedNodeSearch.class);
        ReflectionTestUtils.setField(controller, "advancedSearch", service);
        when(service.search(any())).thenReturn(org.springframework.data.domain.Page.empty());
        var model = new ExtendedModelMap();
        assertThat(controller.getTimelineModified(model,"50","modified","desc")).isEqualTo("node/timeline");
        assertThat(render(model)).contains("Modified").doesNotContain("getTotalElements");
    }
    @Test void retiredSearchRedirectsToBindingSearch() {
        assertThat(new NodeController().getAllNodesAdvancedAsHtml(new ExtendedModelMap()))
                .isEqualTo("redirect:/nodesadvancedwithbinding");
    }
    @Test void rowLimitAndSortArePassedToTheMetadataQueryAndInvalidValuesFallBack(){
        var controller=new NodeController();var service=mock(com.turkerozturk.node.filter.AdvancedNodeSearch.class);
        ReflectionTestUtils.setField(controller,"advancedSearch",service);when(service.search(any())).thenReturn(org.springframework.data.domain.Page.empty());
        var model=new ExtendedModelMap();controller.getTimelineCreated(model,"125","parent","asc");
        var captor=org.mockito.ArgumentCaptor.forClass(com.turkerozturk.node.filter.FormSearch.class);verify(service).search(captor.capture());
        assertThat(captor.getValue().getPageSize()).isEqualTo(125);assertThat(captor.getValue().getSortBy()).isEqualTo("parent");assertThat(captor.getValue().getSortDirection()).isEqualTo("asc");
        for(String value:List.of("0","-1","5001","9999999999999999999","abc","")){
            model=new ExtendedModelMap();controller.getTimelineModified(model,value,"name;delete","invalid");
            assertThat(model.get("timelineLimit")).isEqualTo(50);assertThat(model.get("timelineLimitError")).isEqualTo(true);assertThat(model.get("timelineSort")).isEqualTo("modified");assertThat(model.get("timelineDirection")).isEqualTo("desc");
        }
    }
    @Test void servicePassesRequestedPageSizeToRepository() {
        var service=new NodeService();var repository=mock(NodeRepository.class);
        ReflectionTestUtils.setField(service,"nodeRepository",repository);
        service.findRecentlyCreatedNodes(125);service.findRecentlyModifiedNodes(77);
        verify(repository).findRecentlyCreatedNodes(org.springframework.data.domain.PageRequest.of(0,125));
        verify(repository).findRecentlyModifiedNodes(org.springframework.data.domain.PageRequest.of(0,77));
        assertThatThrownBy(()->service.findRecentlyCreatedNodes(5001)).isInstanceOf(IllegalArgumentException.class);
    }
    @Test void metadataUsesTheExistingFragmentWithoutRenderingNodeContent() {
        var controller=new NodeController();var nodes=mock(NodeService.class);
        var children=mock(com.turkerozturk.children.ChildrenService.class);
        ReflectionTestUtils.setField(controller,"nodeService",nodes);ReflectionTestUtils.setField(controller,"childrenService",children);
        var alias=new com.turkerozturk.children.Children().setNodeId(10);alias.setMasterId(1L);
        when(children.findById(10L)).thenReturn(alias);var master=new Node();master.setNodeId(1);
        when(nodes.findById(1L)).thenReturn(master);when(children.getSharedNodeIdsByMasterId(1L)).thenReturn(List.of(10L));
        var model=new ExtendedModelMap();assertThat(controller.timelineNodeInfo(10,model)).isEqualTo("node/nodeInfoFragment :: info");
        assertThat(model.get("node")).isSameAs(master);assertThat(model.get("sharedNodeIds")).isEqualTo(List.of(10L));
        verify(nodes).findById(1L);verifyNoMoreInteractions(nodes);
        assertThatThrownBy(()->controller.timelineNodeInfo(-1,new ExtendedModelMap())).isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
        assertThatThrownBy(()->controller.timelineNodeInfo(999,new ExtendedModelMap())).isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
    }
    private String render(ExtendedModelMap model) throws Exception {
        var messages = new StaticMessageSource();
        messages.addMessage("timeline.column.hasContent",Locale.ENGLISH,"Has content");messages.addMessage("timeline.contentYes",Locale.ENGLISH,"Yes");messages.addMessage("timeline.contentNo",Locale.ENGLISH,"No");
        messages.addMessage("timeline.urlContents", Locale.ENGLISH, "URL Contents");
        messages.addMessage("timeline.created", Locale.ENGLISH, "Created");
        messages.addMessage("timeline.modified", Locale.ENGLISH, "Modified");
        messages.addMessage("timeline.recentCreated", Locale.ENGLISH, "Recently Added");
        messages.addMessage("timeline.recentModified", Locale.ENGLISH, "Recently Modified");
        messages.addMessage("timeline.name", Locale.ENGLISH, "Name");
        messages.addMessage("timeline.count", Locale.ENGLISH, "Nodes: {0}");
        var engine = new SpringTemplateEngine(); engine.setTemplateResolver(new StringTemplateResolver());
        engine.setTemplateEngineMessageSource(messages);
        var servletContext = new MockServletContext();
        var request = new MockHttpServletRequest(servletContext);
        var exchange = JakartaServletWebApplication.buildApplication(servletContext)
                .buildExchange(request, new MockHttpServletResponse());
        return engine.process(Files.readString(Path.of("src/main/resources/templates/node/timeline.html")),
                new WebContext(exchange, Locale.ENGLISH, model));
    }
}
