package com.turkerozturk.node.properties;

import com.turkerozturk.children.Children;
import com.turkerozturk.children.ChildrenRepository;
import com.turkerozturk.helpers.NodeIcon;
import com.turkerozturk.multipledatabases.CustomPropertiesHolder;
import com.turkerozturk.multipledatabases.TenantContext;
import com.turkerozturk.node.Node;
import com.turkerozturk.node.NodeRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class NodePropertiesServiceTest {
    @Test void titleStylesRoundTripAndOtherPropertyEditsPreserveNewAndUnknownBits() {
        long unknown = 1L << 48;
        for (int flags=0;flags<8;flags++) {
            var node=new Node();node.setSyntax("plain-text");
            long styles=((long)flags)<<27;
            node.setIsRichText(unknown|styles|2L|(0x3584E4L<<3)|4L);
            var query=mock(Query.class);var service=serviceWith(node,query);
            service.update(12,"Name",false,null,NodeIcon.OTHER,false);
            verify(query).setParameter("rich",unknown|styles|(0x3584E4L<<3)|4L);
            clearInvocations(query);
            service.update(12,"Name",true,TitleColor.RED,NodeIcon.OTHER,false,null,null,null,null,null,
                    false,null,(flags&1)==0,(flags&2)==0,(flags&4)==0);
            verify(query).setParameter("rich",unknown|(((long)(flags^7))<<27)|(0xE01B24L<<3)|6L);
        }
    }

    private EntityManager manager(){var manager=mock(EntityManager.class);when(manager.unwrap(org.hibernate.Session.class)).thenReturn(mock(org.hibernate.Session.class));return manager;}

    @AfterEach void clear() { TenantContext.clear(); }

    @Test void savesSelectedBitsAndClearsIconAndReadOnly() {
        TenantContext.setCurrentTenant("test");
        CustomPropertiesHolder settings = new CustomPropertiesHolder();
        settings.addCustomProperties("test", Map.of("custom.isWritable", "true"));
        NodeRepository nodes = mock(NodeRepository.class);
        ChildrenRepository children = mock(ChildrenRepository.class);
        Children real = mock(Children.class);
        when(real.getMasterId()).thenReturn(0L);
        when(children.findByNodeId(12L)).thenReturn(real);
        Node node = new Node();
        node.setIsRichText(1L | (0x3584E4L << 3));
        node.setIsReadOnly16bit(1L | NodeIcon.CT_HOME.getIconIdIn16bit());
        when(nodes.findById(12L)).thenReturn(node);
        EntityManager entityManager = manager();
        Query query = mock(Query.class);
        when(entityManager.createNativeQuery(anyString())).thenReturn(query);
        when(query.setParameter(anyString(), any())).thenReturn(query);
        NodePropertiesService service = new NodePropertiesService(nodes, children, settings);
        ReflectionTestUtils.setField(service, "entityManager", entityManager);

        service.update(12L, "\u200B\u00a0 Yeni isim \uFEFF", true, TitleColor.RED, NodeIcon.OTHER, false);

        verify(query).setParameter("rich", (0xE01B24L << 3) | 7L);
        verify(query).setParameter("icon", 0L);
        verify(query).setParameter("name", "Yeni isim");
        verify(query).executeUpdate();
    }

    @Test void doesNotChangeReadOnlyCtbOrSharedNode() {
        TenantContext.setCurrentTenant("test");
        CustomPropertiesHolder settings = new CustomPropertiesHolder();
        NodePropertiesService readOnlyService = new NodePropertiesService(mock(NodeRepository.class),
                mock(ChildrenRepository.class), settings);
        assertThatThrownBy(() -> readOnlyService.update(12, "Name", false, TitleColor.NONE, NodeIcon.OTHER, false))
                .isInstanceOf(AccessDeniedException.class);
        settings.addCustomProperties("test", Map.of("custom.isWritable", "true"));
        Children shared = mock(Children.class);
        when(shared.getMasterId()).thenReturn(9L);
        ChildrenRepository children = mock(ChildrenRepository.class);
        when(children.findByNodeId(12L)).thenReturn(shared);
        NodePropertiesService writableService = new NodePropertiesService(mock(NodeRepository.class), children, settings);
        assertThatThrownBy(() -> writableService.update(12, "Name", false, TitleColor.NONE, NodeIcon.OTHER, false))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test void keepsExistingCustomColorAndRichTextFlagWhenChangingIcon() {
        TenantContext.setCurrentTenant("test");
        CustomPropertiesHolder settings = new CustomPropertiesHolder();
        settings.addCustomProperties("test", Map.of("custom.isWritable", "true"));
        NodeRepository nodes = mock(NodeRepository.class);
        ChildrenRepository children = mock(ChildrenRepository.class);
        Children real = mock(Children.class);
        when(real.getMasterId()).thenReturn(0L);
        when(children.findByNodeId(12L)).thenReturn(real);
        Node node = new Node();
        node.setSyntax("custom-colors");
        node.setIsRichText((0x123456L << 3) | 5L);
        when(nodes.findById(12L)).thenReturn(node);
        EntityManager entityManager = manager();
        Query query = mock(Query.class);
        when(entityManager.createNativeQuery(anyString())).thenReturn(query);
        when(query.setParameter(anyString(), any())).thenReturn(query);
        NodePropertiesService service = new NodePropertiesService(nodes, children, settings);
        ReflectionTestUtils.setField(service, "entityManager", entityManager);

        service.update(12L, "Name", false, null, NodeIcon.CT_HOME, true);

        verify(query).setParameter("rich", (0x123456L << 3) | 5L);
        verify(query).setParameter("icon", 29L);
        verify(query, never()).setParameter(eq("syntax"), any());
    }

    @Test void choosingNoColorClearsItsMarkerOnPlainTextNode() {
        TenantContext.setCurrentTenant("test");
        CustomPropertiesHolder settings = new CustomPropertiesHolder();
        settings.addCustomProperties("test", Map.of("custom.isWritable", "true"));
        NodeRepository nodes = mock(NodeRepository.class);
        ChildrenRepository children = mock(ChildrenRepository.class);
        Children real = mock(Children.class);
        when(real.getMasterId()).thenReturn(0L);
        when(children.findByNodeId(12L)).thenReturn(real);
        Node node = new Node();
        node.setIsRichText(4L); // Old no-color marker must not survive the save.
        when(nodes.findById(12L)).thenReturn(node);
        EntityManager manager = manager();
        Query query = mock(Query.class);
        when(manager.createNativeQuery(anyString())).thenReturn(query);
        when(query.setParameter(anyString(), any())).thenReturn(query);
        NodePropertiesService service = new NodePropertiesService(nodes, children, settings);
        ReflectionTestUtils.setField(service, "entityManager", manager);

        service.update(12L, "Name", false, TitleColor.NONE, NodeIcon.OTHER, false);

        verify(query).setParameter("rich", 0L);
    }

    @Test void changesPlainTextToCodeWithoutChangingContentFlags() {
        Node node = new Node();
        node.setSyntax("plain-text");
        Query query = mock(Query.class);
        when(query.executeUpdate()).thenReturn(1);
        NodePropertiesService service = serviceWith(node, query);

        service.update(12L, "Name", false, TitleColor.NONE, NodeIcon.OTHER, false,
                NodeType.CODE, "java");

        verify(query).setParameter("syntax", "java");
        verify(query).setParameter("oldSyntax", "plain-text");
        verify(query).setParameter("rich", 0L);
        verify(query).executeUpdate();
    }

    @Test void changesCodeToPlainTextAndRejectsUnknownNewLanguages() {
        Node node = new Node();
        node.setSyntax("java");
        Query query = mock(Query.class);
        when(query.executeUpdate()).thenReturn(1);
        NodePropertiesService service = serviceWith(node, query);

        service.update(12L, "Name", false, TitleColor.NONE, NodeIcon.OTHER, false,
                NodeType.PLAIN_TEXT, null);
        verify(query).setParameter("syntax", "plain-text");

        assertThatThrownBy(() -> service.update(12L, "Name", false, TitleColor.NONE,
                NodeIcon.OTHER, false, NodeType.CODE, "unknown<script>"))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test void lockedNodesCannotChangeTypeAndRichTextRequiresExplicitConfirmation() {
        Node node = new Node();
        node.setSyntax("plain-text");
        node.setIsReadOnly16bit(1);
        Query query = mock(Query.class);
        NodePropertiesService service = serviceWith(node, query);

        assertThatThrownBy(() -> service.update(12L, "Name", false, TitleColor.NONE,
                NodeIcon.OTHER, false, NodeType.CODE, "java"))
                .isInstanceOf(AccessDeniedException.class);
        verify(query, never()).executeUpdate();

        node.setIsReadOnly16bit(0);
        node.setSyntax("custom-colors");
        node.setIsRichText(1);
        assertThatThrownBy(() -> service.update(12L, "Name", false, TitleColor.NONE,
                NodeIcon.OTHER, false, NodeType.PLAIN_TEXT, null))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("confirmationRequired");
        verify(query, never()).executeUpdate();
    }

    @Test void unknownLegacyCodeSyntaxRemainsWhenOtherPropertiesChange() {
        Node node = new Node();
        node.setSyntax("older-cherrytree-language");
        Query query = mock(Query.class);
        NodePropertiesService service = serviceWith(node, query);

        service.update(12L, "Name", false, TitleColor.NONE, NodeIcon.OTHER, false,
                NodeType.CODE, "older-cherrytree-language");

        verify(query, never()).setParameter(eq("syntax"), any());
        verify(query).executeUpdate();
    }

    @Test void concurrentReadOnlyChangePreventsTypeUpdate() {
        Node node = new Node();
        node.setSyntax("plain-text");
        Query query = mock(Query.class);
        when(query.executeUpdate()).thenReturn(0);
        NodePropertiesService service = serviceWith(node, query);

        assertThatThrownBy(() -> service.update(12L, "Name", false, TitleColor.NONE,
                NodeIcon.OTHER, false, NodeType.CODE, "java"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode())
                        .isEqualTo(org.springframework.http.HttpStatus.CONFLICT));
    }

    /** Creates a writable real-node fixture for syntax-change checks. */
    private NodePropertiesService serviceWith(Node node, Query query) {
        TenantContext.setCurrentTenant("test");
        CustomPropertiesHolder settings = new CustomPropertiesHolder();
        settings.addCustomProperties("test", Map.of("custom.isWritable", "true"));
        NodeRepository nodes = mock(NodeRepository.class);
        when(nodes.findById(12L)).thenReturn(node);
        ChildrenRepository children = mock(ChildrenRepository.class);
        Children real = mock(Children.class);
        when(real.getMasterId()).thenReturn(0L);
        when(children.findByNodeId(12L)).thenReturn(real);
        EntityManager manager = manager();
        when(manager.createNativeQuery(anyString())).thenReturn(query);
        when(query.setParameter(anyString(), any())).thenReturn(query);
        NodePropertiesService service = new NodePropertiesService(nodes, children, settings);
        ReflectionTestUtils.setField(service, "entityManager", manager);
        return service;
    }

    @Test void savingIdenticalPropertiesStillWritesModificationDateAndNeverCreationDate() {
        TenantContext.setCurrentTenant("timestamp");
        var settings=new CustomPropertiesHolder();settings.addCustomProperties("timestamp",Map.of("custom.isWritable","true"));
        var nodes=mock(NodeRepository.class);var children=mock(ChildrenRepository.class);
        var occurrence=mock(Children.class);when(occurrence.getMasterId()).thenReturn(0L);when(children.findByNodeId(12L)).thenReturn(occurrence);
        var node=new Node();node.setName("Same");node.setSyntax("plain-text");when(nodes.findById(12L)).thenReturn(node);
        var manager=manager();var query=mock(Query.class);
        when(manager.createNativeQuery(anyString())).thenReturn(query);when(query.setParameter(anyString(),any())).thenReturn(query);
        var service=new NodePropertiesService(nodes,children,settings);ReflectionTestUtils.setField(service,"entityManager",manager);
        service.update(12L,"Same",false,TitleColor.NONE,NodeIcon.OTHER,false);
        verify(manager).createNativeQuery(argThat(sql->sql.contains("ts_lastsave = :timestamp")&&!sql.contains("ts_creation")));
        verify(query).setParameter(eq("timestamp"),any(Long.class));verify(query).executeUpdate();
    }

    @Test void savesNormalizedTagsAndAllowsClearingWithoutTouchingContent() {
        var node=new Node();node.setSyntax("plain-text");node.setTags("old");var query=mock(Query.class);var service=serviceWith(node,query);
        service.update(12,"Name",false,TitleColor.NONE,NodeIcon.OTHER,false,null,null,"  foo Türkçe foo Tag tag  ");
        verify(query).setParameter("tags","foo Türkçe Tag tag");verify(query).setParameter(eq("timestamp"),any(Long.class));
        service.update(12,"Name",false,TitleColor.NONE,NodeIcon.OTHER,false,null,null,"");verify(query).setParameter("tags","");
    }
    @Test void oldCallersDoNotEraseTagsAndInvalidTagsNeverWrite() {
        var node=new Node();node.setSyntax("plain-text");node.setTags("keep");var query=mock(Query.class);var service=serviceWith(node,query);
        service.update(12,"Name",false,TitleColor.NONE,NodeIcon.OTHER,false);verify(query,never()).setParameter(eq("tags"),any());
        clearInvocations(query);
        assertThatThrownBy(()->service.update(12,"Name",false,TitleColor.NONE,NodeIcon.OTHER,false,null,null,"x".repeat(20001))).isInstanceOf(ResponseStatusException.class);
        verify(query,never()).executeUpdate();
    }

    @Test void savesAllSearchFlagCombinationsWithoutReplacingOtherLevelBits() {
        for (int flags=0;flags<4;flags++) {
            var node=new Node();node.setSyntax("plain-text");node.setLevel(0xA4|flags);
            assertThat(node.isExcludeThisNode()).isEqualTo((flags&1)!=0);
            assertThat(node.isExcludeSubnodes()).isEqualTo((flags&2)!=0);
            assertThat(node.isSearchExcluded()).isEqualTo(flags!=0);
            var query=mock(Query.class);var service=serviceWith(node,query);
            service.update(12,"Name",false,TitleColor.NONE,NodeIcon.OTHER,false,null,null,null,(flags&1)!=0,(flags&2)!=0);
            verify(query).setParameter("searchFlags",(long)flags);
            var manager=(EntityManager)ReflectionTestUtils.getField(service,"entityManager");
            verify(manager).createNativeQuery(argThat(sql->sql.contains("level = (COALESCE(level,0) & -4) | :searchFlags")));
        }
    }
    @Test void legacyPropertyUpdatesLeaveSearchFlagsUntouched() {
        var node=new Node();node.setSyntax("plain-text");node.setLevel(3);
        var query=mock(Query.class);var service=serviceWith(node,query);
        service.update(12,"Name",false,TitleColor.NONE,NodeIcon.OTHER,false);
        var manager=(EntityManager)ReflectionTestUtils.getField(service,"entityManager");
        verify(manager).createNativeQuery(argThat(sql->!sql.contains("level =")));
        verify(query,never()).setParameter(eq("searchFlags"),any());
    }

}
