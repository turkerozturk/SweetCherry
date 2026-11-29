package com.turkerozturk.children;

import com.turkerozturk.node.Node;
import com.turkerozturk.node.NodeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class ChildrenServiceSharedNodeTest {
    @Test void twoReferencesToSameMasterKeepDistinctTreeIdsAndOwnChildren() {
        ChildrenRepository children = mock(ChildrenRepository.class);
        NodeRepository nodes = mock(NodeRepository.class);
        ChildrenService service = new ChildrenService();
        ReflectionTestUtils.setField(service, "childrenRepository", children);
        ReflectionTestUtils.setField(service, "nodeRepository", nodes);
        var bookmarks=mock(com.turkerozturk.bookmark.BookmarkRepository.class);
        ReflectionTestUtils.setField(service,"bookmarkRepository",bookmarks);
        when(bookmarks.findExistingIds(List.of(55L,56L))).thenReturn(List.of(56L));
        Children first = new Children().setNodeId(55).setSequence(1);
        first.setMasterId(10L);
        Children second = new Children().setNodeId(56).setSequence(2);
        second.setMasterId(10L);
        when(children.findByFatherId(0L)).thenReturn(List.of(second, first));
        when(children.findByFatherId(55L)).thenReturn(List.of(new Children().setNodeId(57)));
        when(children.findByFatherId(56L)).thenReturn(List.of());
        Node master = new Node();
        master.setNodeId(10);
        master.setName("Original");
        master.setTags("project önemli");
        master.setSyntax("plain-text");
        master.setCreationTimestamp(1795161600L);
        master.setLastSaveTimestamp(1795248000L);
        master.setLevel(3);
        master.setIsRichText(7L << 27);
        master.setIsReadOnly16bit(1);
        master.parseNodeIconAndReadOnlyFlag();
        when(nodes.findByNodeIdIn(List.of(10L))).thenReturn(List.of(master));

        List<NaviNode> result = service.getNaviNodesByFatherId(0);
        assertThat(result).extracting(NaviNode::getTitleStyleCss).containsOnly("font-style:italic;text-decoration:underline line-through;");

        assertThat(result).extracting(NaviNode::nodeId).containsExactly(55L, 56L);
        assertThat(result).extracting(NaviNode::displayId).containsExactly("[000055]","[000056]");
        assertThat(result).extracting(NaviNode::displayDate).doesNotContainNull().doesNotContain("");
        assertThat(result).extracting(NaviNode::name).containsExactly("Original", "Original");
        assertThat(result).extracting(NaviNode::hasChildren).containsExactly(true, false);
        assertThat(result).allMatch(NaviNode::shared).noneMatch(NaviNode::sharedMaster);
        assertThat(result).extracting(NaviNode::bookmarked).containsExactly(false,true);
        assertThat(result).allMatch(NaviNode::excludedFromSearch).allMatch(NaviNode::isReadOnly);
        assertThat(result).allMatch(NaviNode::hasTags);
        assertThat(result).extracting(NaviNode::tags).containsExactly("project önemli", "project önemli");
        var controller = new com.turkerozturk.node.NodeController();
        ReflectionTestUtils.setField(controller,"childrenService",service);
        var navigation = controller.navigationChildren(0);
        assertThat(navigation).extracting(com.turkerozturk.node.NodeController.NavigationChild::titleStyleCss)
                .containsOnly("font-style:italic;text-decoration:underline line-through;");
        assertThat(navigation).allMatch(com.turkerozturk.node.NodeController.NavigationChild::hasTags)
                .allMatch(com.turkerozturk.node.NodeController.NavigationChild::shared);
        assertThat(navigation).extracting(com.turkerozturk.node.NodeController.NavigationChild::tags).containsExactly("project önemli", "project önemli");
        assertThat(navigation).extracting(com.turkerozturk.node.NodeController.NavigationChild::displayId).containsExactly("[000055]","[000056]");
        assertThat(navigation).extracting(com.turkerozturk.node.NodeController.NavigationChild::displayDate).containsExactlyElementsOf(result.stream().map(NaviNode::displayDate).toList());
        verify(bookmarks,times(2)).findExistingIds(List.of(55L,56L));
        verifyNoMoreInteractions(bookmarks);
        verify(children, never()).findByFatherId(10L);
        when(children.findByFatherId(99L)).thenReturn(List.of(new Children().setNodeId(10)));
        when(children.findSharedMasterIds(List.of(10L))).thenReturn(List.of(10L));
        assertThat(service.getNaviNodesByFatherId(99))
                .allMatch(NaviNode::sharedMaster).noneMatch(NaviNode::shared);
        for (String empty : new String[]{null,"","   "}) {
            master.setTags(empty);
            assertThat(service.getNaviNodesByFatherId(0)).noneMatch(NaviNode::hasTags);
        }
    }
}
