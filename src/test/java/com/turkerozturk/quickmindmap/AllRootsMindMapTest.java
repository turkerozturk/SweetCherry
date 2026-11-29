package com.turkerozturk.quickmindmap;

import com.turkerozturk.children.Children;
import com.turkerozturk.children.ChildrenRepository;
import com.turkerozturk.multipledatabases.TenantContext;
import com.turkerozturk.node.Node;
import com.turkerozturk.node.NodeRepository;
import com.turkerozturk.quickmindmapmarkmap.MarkmapQuickMindMapController;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class AllRootsMindMapTest {
    @AfterEach void clearTenant() { TenantContext.clear(); }

    @Test void bothMapsShowEveryTopLevelEntryIncludingAliasAndReturnToAllRoots() throws Exception {
        TenantContext.setCurrentTenant("Demo Database");
        ChildrenRepository children = mock(ChildrenRepository.class);
        NodeRepository nodes = mock(NodeRepository.class);
        Children real = new Children().setNodeId(10).setFatherId(0);
        Children alias = new Children().setNodeId(55).setFatherId(0);
        alias.setMasterId(10L);
        when(children.findByFatherIdOrderBySequenceAsc(0)).thenReturn(List.of(real, alias));
        var ownChild = new Children().setNodeId(56).setFatherId(55);
        when(children.findByFatherIdOrderBySequenceAsc(55)).thenReturn(List.of(ownChild));
        when(nodes.findById(56L)).thenReturn(displayNode());
        when(children.findByNodeId(10L)).thenReturn(real);
        when(nodes.findById(10L)).thenReturn(displayNode());

        QuickMindMapController mermaid = new QuickMindMapController(children, nodes);
        ExtendedModelMap mermaidModel = new ExtendedModelMap();
        assertThat(mermaid.showAllRoots(3, false, false, false, mermaidModel))
                .isEqualTo("quick-mind-map");
        assertThat((String) mermaidModel.get("mermaidDefinition"))
                .contains("Demo Database", "ctb_10", "ctb_55", "ctb_56", "ct-italic ct-decorations");
        ExtendedModelMap singleMermaid = new ExtendedModelMap();
        mermaid.showQuickMindMap(10, 0, false, false, false, singleMermaid);
        assertThat(singleMermaid.get("rootParentNodeId")).isEqualTo(0L);

        MarkmapQuickMindMapController markmap = new MarkmapQuickMindMapController(
                children, nodes, tools.jackson.databind.json.JsonMapper.builder().build(), mock(com.turkerozturk.node.properties.NodePropertiesService.class));
        ExtendedModelMap markmapModel = new ExtendedModelMap();
        assertThat(markmap.showAllRoots(3, false, false, false, markmapModel))
                .isEqualTo("markmap-quick-mind-map");
        var json = tools.jackson.databind.json.JsonMapper.builder().build().readTree((String) markmapModel.get("markmapDataJson"));
        assertThat(json.get("content").asText()).isEqualTo("Demo Database");
        assertThat(json.get("children").size()).isEqualTo(2);
        for(var child:json.get("children")) for(String flag:List.of("italic","underline","strikethrough"))
            assertThat(child.get("payload").get(flag).asBoolean()).isTrue();
        assertThat(json.get("children").get(1).get("payload").get("nodeId").asLong())
                .isEqualTo(55L);
        assertThat(json.get("children").get(1).get("children").get(0).get("payload").get("nodeId").asLong()).isEqualTo(56L);
        ExtendedModelMap singleMarkmap = new ExtendedModelMap();
        markmap.showMarkmapQuickMindMap(10, 0, false, false, false, singleMarkmap);
        assertThat(singleMarkmap.get("rootParentNodeId")).isEqualTo(0L);
    }

    private Node displayNode() {
        Node node = new Node();
        node.setName("Shared content");
        node.setIsRichText(7L << 27);
        node.setTitleColorAsHtmlHex("#123456");
        return node;
    }
}
