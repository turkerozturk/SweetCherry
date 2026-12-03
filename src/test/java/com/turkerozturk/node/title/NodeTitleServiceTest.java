package com.turkerozturk.node.title;

import com.turkerozturk.node.Node;
import com.turkerozturk.node.properties.NodePropertiesService;
import jakarta.persistence.EntityManager;
import java.sql.*;
import org.hibernate.Session;
import org.hibernate.jdbc.ReturningWork;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class NodeTitleServiceTest {
    Connection database()throws Exception{
        var c=DriverManager.getConnection("jdbc:sqlite::memory:");
        try(var q=c.createStatement()){
            q.execute("CREATE TABLE node(node_id INTEGER,name TEXT,tags TEXT,ts_lastsave INTEGER,txt TEXT,is_ro INTEGER,is_richtxt INTEGER)");
            q.execute("CREATE TABLE children(node_id INTEGER,master_id INTEGER)");
            q.execute("INSERT INTO node VALUES(1,'Old title','tags',10,'<node>keep content</node>',88,12345)");
            q.execute("INSERT INTO children VALUES(1,0),(9,1)");
        }return c;
    }
    NodeTitleService service(Connection c,NodePropertiesService properties){
        var value=new NodeTitleService(properties);var manager=mock(EntityManager.class);var session=mock(Session.class);
        when(manager.unwrap(Session.class)).thenReturn(session);
        doAnswer(call->((ReturningWork<?>)call.getArgument(0)).execute(c)).when(session).doReturningWork(any());
        ReflectionTestUtils.setField(value,"manager",manager);return value;
    }
    NodePropertiesService properties(){var properties=mock(NodePropertiesService.class);when(properties.writable()).thenReturn(true);var node=new Node();node.setTags("tags");when(properties.realNode(anyLong())).thenReturn(node);return properties;}
    @Test void urlTitleEditorKeepsRawNameWhileReadingUsesTheCaption()throws Exception{
        try(var c=database()) {
            try(var q=c.createStatement()){q.execute("UPDATE node SET name='http:example.org Old caption',is_ro=89 WHERE node_id=1");}
            var service=service(c,properties());var state=service.open(1);
            assertThat(state.name()).isEqualTo("http:example.org Old caption");assertThat(state.displayName()).isEqualTo("Old caption");
            var renamed=service.save(1,"https://example.org New caption",state.revision());
            assertThat(renamed.name()).isEqualTo("https://example.org New caption");assertThat(renamed.displayName()).isEqualTo("New caption");
        }
    }
    @Test void renameChangesOnlyNameAndTimestampAndReturnsNewRevision()throws Exception{
        try(var c=database()){
            var service=service(c,properties());var before=service.open(1);
            var after=service.save(1,"  New <title> & Türkçe  ",before.revision());
            assertThat(after.name()).isEqualTo("New <title> & Türkçe");assertThat(after.revision()).isNotEqualTo(before.revision());
            try(var q=c.createStatement();var row=q.executeQuery("SELECT txt,tags,is_ro,is_richtxt,ts_lastsave FROM node")){
                assertThat(row.next()).isTrue();assertThat(row.getString(1)).isEqualTo("<node>keep content</node>");assertThat(row.getString(2)).isEqualTo("tags");
                assertThat(row.getInt(3)).isEqualTo(88);assertThat(row.getInt(4)).isEqualTo(12345);assertThat(row.getLong(5)).isGreaterThan(10);
            }
        }
    }
    @Test void sameTitleIsANoOpAndStaleNamesOrModifiedDatesAreRejected()throws Exception{
        try(var c=database()){
            var service=service(c,properties());var before=service.open(1);assertThat(service.save(1,"Old title",before.revision())).isEqualTo(before);
            try(var q=c.createStatement()){q.execute("UPDATE node SET name='Concurrent title'");}
            assertThatThrownBy(()->service.save(1,"Overwrite",before.revision())).isInstanceOfSatisfying(ResponseStatusException.class,e->assertThat(e.getStatusCode().value()).isEqualTo(409));
            var current=service.open(1);try(var q=c.createStatement()){q.execute("UPDATE node SET ts_lastsave=11");}
            assertThatThrownBy(()->service.save(1,"Overwrite",current.revision())).isInstanceOf(ResponseStatusException.class);
        }
    }
    @Test void invalidNamesAliasesAndReadOnlyConnectionsAreRejected()throws Exception{
        try(var c=database()){
            var properties=properties();var service=service(c,properties);
            for(var name:java.util.Arrays.asList(null," ","x".repeat(256)))assertThatThrownBy(()->service.save(1,name,"r")).isInstanceOfSatisfying(ResponseStatusException.class,e->assertThat(e.getStatusCode().value()).isEqualTo(400));
            assertThatThrownBy(()->service.open(9)).isInstanceOfSatisfying(ResponseStatusException.class,e->assertThat(e.getStatusCode().value()).isEqualTo(404));
            when(properties.writable()).thenReturn(false);assertThat(properties.writable()).isFalse();assertThatThrownBy(()->service.open(1)).isInstanceOfSatisfying(ResponseStatusException.class,e->assertThat(e.getStatusCode().value()).isEqualTo(403));
        }
    }
    @Test void propertiesProtectionAndConcurrentTagChangesCannotBeBypassed()throws Exception{
        try(var c=database()){
            var properties=properties();var service=service(c,properties);var before=service.open(1);
            try(var q=c.createStatement()){q.execute("UPDATE node SET tags='changed'");}
            assertThatThrownBy(()->service.save(1,"Overwrite",before.revision())).isInstanceOf(ResponseStatusException.class);
            when(properties.realNode(1L)).thenThrow(new ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,"reminder.protected"));
            assertThatThrownBy(()->service.open(1)).hasMessageContaining("reminder.protected");
        }
    }
    @Test void nameAndIconSaveTogetherWithoutChangingLockReservedBitsContentOrRichText()throws Exception{
        try(var c=database()){
            try(var q=c.createStatement()){q.execute("UPDATE node SET is_ro=32857");}
            var service=service(c,properties());var before=service.open(1);
            var icon=com.turkerozturk.helpers.NodeIcon.CT_ADD;
            var result=service.save(1,"New title",before.revision(),icon);
            assertThat(result.icon()).isEqualTo(icon.name());assertThat(result.name()).isEqualTo("New title");
            try(var q=c.createStatement();var row=q.executeQuery("SELECT is_ro,txt,is_richtxt FROM node")){
                assertThat(row.next()).isTrue();assertThat(row.getLong(1)).isEqualTo(32769L | icon.getIconIdIn16bit());
                assertThat(row.getString(2)).isEqualTo("<node>keep content</node>");assertThat(row.getLong(3)).isEqualTo(12345);
            }
            assertThat(service.save(1,"New title",result.revision(),icon)).isEqualTo(result);
        }
    }
    @Test void iconAndLockChangesInSameSecondInvalidateQuickEdit()throws Exception{
        try(var c=database()){
            var service=service(c,properties());var before=service.open(1);
            try(var q=c.createStatement()){q.execute("UPDATE node SET is_ro=89");}
            assertThatThrownBy(()->service.save(1,"Overwrite",before.revision(),com.turkerozturk.helpers.NodeIcon.OTHER)).hasMessageContaining("changed");
            assertThat(service.open(1).name()).isEqualTo("Old title");
        }
    }
    @Test void renamingPreservesUnknownAndNullIconBitsUnlessAnIconIsExplicitlyChosen()throws Exception{
        try(var c=database()){
            var service=service(c,properties());
            try(var q=c.createStatement()){q.execute("UPDATE node SET is_ro=32767");}
            var before=service.open(1);assertThat(before.icon()).isNull();
            service.save(1,"Unknown preserved",before.revision());
            try(var q=c.createStatement();var row=q.executeQuery("SELECT is_ro FROM node")){row.next();assertThat(row.getLong(1)).isEqualTo(32767);}
            try(var q=c.createStatement()){q.execute("UPDATE node SET is_ro=NULL");}
            service.save(1,"Null preserved",service.open(1).revision());
            try(var q=c.createStatement();var row=q.executeQuery("SELECT is_ro FROM node")){row.next();assertThat(row.getObject(1)).isNull();}
        }
    }

}
