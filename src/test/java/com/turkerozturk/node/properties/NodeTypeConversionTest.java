package com.turkerozturk.node.properties;

import com.turkerozturk.multipledatabases.*;
import com.turkerozturk.helpers.NodeIcon;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest(properties={"myapp.openWebBrowserOnStartup=false","myapp.desktop.enabled=false","myapp.command-line-runner.enabled=false"})
class NodeTypeConversionTest {
    @Autowired NodePropertiesService service;
    @Autowired javax.sql.DataSource dataSource;
    @Autowired CustomPropertiesHolder custom;
    @org.junit.jupiter.api.io.TempDir Path directory;
    ManagedTenantDataSource source;MultitenantDataSource routing;Map<Object,Object> original;
    @BeforeEach void setup()throws Exception{
        var file=directory.resolve("conversion.ctb");
        try(var c=DriverManager.getConnection("jdbc:sqlite:"+file);var q=c.createStatement();var in=getClass().getResourceAsStream("/fixtures/shared-node-tree.sql")){
            for(String line:new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).split("\\R"))if(line.startsWith("CREATE TABLE")||line.startsWith("INSERT INTO"))q.execute(line);
            q.execute("DELETE FROM image");q.execute("DELETE FROM grid");q.execute("DELETE FROM codebox");
            q.execute("UPDATE node SET txt='<node><rich_text weight=\"heavy\">ABCD</rich_text></node>',syntax='custom-colors',is_richtxt="+((0x3584e4L<<3)|3)+",is_ro=0,level=2,has_image=1,has_table=1,has_codebox=1,ts_lastsave=100 WHERE node_id=2");
            q.execute("INSERT INTO image VALUES(2,0,'left','',X'010203','report.pdf','',0),(2,1,'left','',X'040506','','',0)");
            q.execute("INSERT INTO grid VALUES(2,2,'left','<table><row><cell>Body</cell></row><row><cell>Head</cell></row></table>',80,90)");
            q.execute("INSERT INTO codebox VALUES(2,3,'left','print(42)','python',100,50,1,0,0)");
        }
        source=new ManagedTenantDataSource(()->{var p=new com.zaxxer.hikari.HikariDataSource();p.setJdbcUrl("jdbc:sqlite:"+file);return p;});source.activate();
        routing=(MultitenantDataSource)dataSource;original=new HashMap<>(routing.getResolvedDataSources());var next=new HashMap<Object,Object>(original);next.put("Conversion test",source);routing.setTargetDataSources(next);routing.afterPropertiesSet();
        custom.addCustomProperties("Conversion test",Map.of("custom.isWritable","true"));TenantContext.setCurrentTenant("Conversion test");
    }
    @AfterEach void close(){TenantContext.clear();custom.removeCustomProperties("Conversion test");if(original!=null){routing.setTargetDataSources(original);routing.afterPropertiesSet();}if(source!=null)source.close();}
    void sql(String sql)throws Exception{try(var c=source.getConnection();var q=c.createStatement()){q.execute(sql);}}
    void convert(NodeType type,String syntax,boolean confirmed,String revision){service.update(2,"Converted",true,null,NodeIcon.CT_HOME,false,type,syntax,"tag",true,true,confirmed,revision);}
    void original()throws Exception{
        try(var c=source.getConnection();var q=c.createStatement();var r=q.executeQuery("SELECT syntax,is_richtxt,txt FROM node WHERE node_id=2")){assertThat(r.next()).isTrue();assertThat(r.getString(1)).isEqualTo("custom-colors");assertThat(r.getLong(2)&1).isEqualTo(1);assertThat(r.getString(3)).startsWith("<node>");}
        try(var c=source.getConnection();var q=c.createStatement();var r=q.executeQuery("SELECT COUNT(*) FROM image WHERE node_id=2")){assertThat(r.next()).isTrue();assertThat(r.getInt(1)).isEqualTo(2);}
    }
    @Autowired com.turkerozturk.richtext.editing.WebBookmarkSnapshotService snapshots;
    @Autowired com.turkerozturk.richtext.editing.RichTextEditingService editor;
    @Test void confirmedUrlSnapshotsKeepLocksTitlesAndSharedReferencesAndRejectStaleWrites()throws Exception{
        sql("UPDATE node SET name='http://localhost:8090/page',is_ro=1,is_richtxt="+((7L<<27)|3L)+" WHERE node_id=2");
        var before=snapshots.source(11);
        var bitmap=new java.awt.image.BufferedImage(2,2,java.awt.image.BufferedImage.TYPE_INT_RGB);var bytes=new java.io.ByteArrayOutputStream();javax.imageio.ImageIO.write(bitmap,"png",bytes);
        var imported=new com.turkerozturk.richtext.editing.WebContentImportService.Result("Page",before.url(),"<p><b>Türkçe 😀</b></p><img data-import-image='image0'><table><tr><th>Heading</th></tr><tr><td>Cell</td></tr></table>",Map.of("image0","data:image/png;base64,"+Base64.getEncoder().encodeToString(bytes.toByteArray())),0);
        snapshots.save(11,before.revision(),imported);
        try(var c=source.getConnection();var q=c.createStatement();var r=q.executeQuery("SELECT name,txt,is_ro,is_richtxt,has_image,has_table,has_codebox,ts_lastsave FROM node WHERE node_id=2")){
            assertThat(r.next()).isTrue();assertThat(r.getString(1)).isEqualTo(before.url());assertThat(new com.turkerozturk.richtext.experimental.RichTextXmlReader().read(r.getString(2)).runs().stream().map(run->run.text()).collect(java.util.stream.Collectors.joining())).contains("Türkçe 😀");assertThat(r.getLong(3)).isEqualTo(1);assertThat(r.getLong(4)&(7L<<27)).isEqualTo(7L<<27);assertThat(r.getInt(5)).isEqualTo(1);assertThat(r.getInt(6)).isEqualTo(1);assertThat(r.getInt(7)).isZero();assertThat(r.getLong(8)).isGreaterThan(100);
        }
        assertThatThrownBy(()->editor.open(2)).isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        assertThatThrownBy(()->snapshots.save(11,before.revision(),imported)).isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
        var revision=snapshots.source(2).revision();
        sql("CREATE TRIGGER refuse_web_table BEFORE INSERT ON grid BEGIN SELECT RAISE(ABORT,'test failure'); END");
        assertThatThrownBy(()->snapshots.save(2,revision,imported)).isInstanceOf(RuntimeException.class);
        assertThat(snapshots.source(2).revision()).isEqualTo(revision);
        try(var c=source.getConnection();var q=c.createStatement();var r=q.executeQuery("SELECT (SELECT COUNT(*) FROM image WHERE node_id=2),(SELECT COUNT(*) FROM grid WHERE node_id=2),(SELECT master_id FROM children WHERE node_id=11)")){
            assertThat(r.next()).isTrue();assertThat(r.getInt(1)).isEqualTo(1);assertThat(r.getInt(2)).isEqualTo(1);assertThat(r.getLong(3)).isEqualTo(2);
        }
    }
    @Test void duplicateUrlSnapshotCopiesExistingObjectsAsAnEditableChildOfTheSelectedSharedOccurrence()throws Exception{
        sql("UPDATE node SET name='https://example.org Label',is_ro=29,tags='work copy-of-remote' WHERE node_id=2");
        var state=snapshots.source(11);assertThat(state.empty()).isFalse();
        long copy=snapshots.duplicateSnapshot(11,state.revision(),null);
        String prefix=java.time.format.DateTimeFormatter.ofPattern("yyyy-dd-MM HH:mm:ss: ").withZone(java.time.ZoneId.systemDefault()).format(java.time.Instant.ofEpochSecond(100));
        try(var c=source.getConnection();var q=c.prepareStatement("SELECT n.name,n.tags,n.is_ro,n.ts_creation,n.ts_lastsave,c.father_id,c.master_id,c.sequence,n.txt FROM node n JOIN children c ON c.node_id=n.node_id WHERE n.node_id=?")){
            q.setLong(1,copy);try(var r=q.executeQuery()){
                assertThat(r.next()).isTrue();assertThat(r.getString(1)).isEqualTo(prefix+"https://example.org Label");assertThat(r.getString(2)).isEqualTo("work copy-of-remote");
                assertThat(r.getLong(3)).isEqualTo(28);assertThat(r.getLong(4)).isEqualTo(100);assertThat(r.getLong(5)).isEqualTo(100);assertThat(r.getLong(6)).isEqualTo(11);assertThat(r.getLong(7)).isZero();assertThat(r.getLong(8)).isGreaterThan(1);assertThat(r.getString(9)).contains("ABCD");
            }
            try(var count=c.createStatement();var r=count.executeQuery("SELECT (SELECT COUNT(*) FROM image WHERE node_id="+copy+"),(SELECT COUNT(*) FROM grid WHERE node_id="+copy+"),(SELECT COUNT(*) FROM codebox WHERE node_id="+copy+"),(SELECT ts_lastsave FROM node WHERE node_id=2)")){
                r.next();assertThat(r.getInt(1)).isEqualTo(2);assertThat(r.getInt(2)).isEqualTo(1);assertThat(r.getInt(3)).isEqualTo(1);assertThat(r.getLong(4)).isEqualTo(100);
            }
        }
        editor.open(copy);
        sql("UPDATE image SET png=X'090909' WHERE node_id="+copy);
        try(var c=source.getConnection();var q=c.createStatement();var r=q.executeQuery("SELECT hex(png) FROM image WHERE node_id=2 AND offset=0")){r.next();assertThat(r.getString(1)).isEqualTo("010203");}
    }
    @Test void emptyUrlSnapshotRefreshAndChildCreationCommitTogetherAndRollbackTogether()throws Exception{
        sql("UPDATE node SET name='http:example.org Saved label',is_ro=1,syntax='plain-text',txt='',has_image=0,has_table=0,has_codebox=0 WHERE node_id=2");
        sql("DELETE FROM image WHERE node_id=2");sql("DELETE FROM grid WHERE node_id=2");sql("DELETE FROM codebox WHERE node_id=2");
        var state=snapshots.source(11);assertThat(state.empty()).isTrue();
        var imported=new com.turkerozturk.richtext.editing.WebContentImportService.Result("",state.url(),"<div><p>Fresh</p></div><br/><br/><br/><p>Saved</p>",Map.of(),0);
        sql("CREATE TRIGGER refuse_url_child BEFORE INSERT ON children WHEN NEW.father_id=11 BEGIN SELECT RAISE(ABORT,'child failure'); END");
        assertThatThrownBy(()->snapshots.duplicateSnapshot(11,state.revision(),imported)).isInstanceOf(RuntimeException.class);
        assertThat(snapshots.source(11).revision()).isEqualTo(state.revision());assertThat(snapshots.source(11).empty()).isTrue();
        sql("DROP TRIGGER refuse_url_child");long copy=snapshots.duplicateSnapshot(11,state.revision(),imported);
        try(var c=source.getConnection();var q=c.createStatement();var r=q.executeQuery("SELECT a.txt,b.txt,a.ts_lastsave,b.ts_creation,a.is_ro,b.is_ro FROM node a JOIN node b ON b.node_id="+copy+" WHERE a.node_id=2")){
            r.next();assertThat(r.getString(1)).isEqualTo(r.getString(2));assertThat(r.getLong(3)).isEqualTo(r.getLong(4)).isGreaterThan(100);assertThat(r.getLong(5)&1).isEqualTo(1);assertThat(r.getLong(6)&1).isZero();
            var text=new com.turkerozturk.richtext.experimental.RichTextXmlReader().read(r.getString(1)).runs().stream().map(run->run.text()).collect(java.util.stream.Collectors.joining());assertThat(text).contains("Fresh","Saved").doesNotContain("\n\n\n");
        }
        assertThatThrownBy(()->snapshots.duplicateSnapshot(11,state.revision(),null)).isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
    }
    @Test void titleStylesPersistWithoutChangingTextObjectsOrSharedReferences()throws Exception {
        service.update(2,"Styled",true,TitleColor.RED,NodeIcon.CT_HOME,false,null,null,null,null,null,
                false,null,true,true,true);
        try(var c=source.getConnection();var q=c.createStatement();var r=q.executeQuery("SELECT name,is_richtxt,txt FROM node WHERE node_id=2")) {
            assertThat(r.next()).isTrue();assertThat(r.getString(1)).isEqualTo("Styled");
            assertThat(r.getLong(2)).isEqualTo((7L<<27)|(0xE01B24L<<3)|7L);
            assertThat(r.getString(3)).contains("ABCD");
        }
        service.update(2,"Renamed",false,null,NodeIcon.OTHER,false);
        try(var c=source.getConnection();var q=c.createStatement();var r=q.executeQuery("SELECT is_richtxt FROM node WHERE node_id=2")) {
            assertThat(r.next()).isTrue();assertThat(r.getLong(1)&com.turkerozturk.node.NodeTitleStyles.MASK).isEqualTo(7L<<27);
        }
        service.update(2,"Plain title",false,null,NodeIcon.OTHER,false,null,null,null,null,null,
                false,null,false,false,false);
        try(var c=source.getConnection();var q=c.createStatement();var r=q.executeQuery("SELECT is_richtxt,(SELECT COUNT(*) FROM image WHERE node_id=2),(SELECT master_id FROM children WHERE node_id=11) FROM node WHERE node_id=2")) {
            assertThat(r.next()).isTrue();assertThat(r.getLong(1)&com.turkerozturk.node.NodeTitleStyles.MASK).isZero();
            assertThat(r.getLong(1)&1).isEqualTo(1L);assertThat(r.getInt(2)).isEqualTo(2);assertThat(r.getLong(3)).isEqualTo(2L);
        }
    }
    @Test void convertsTextAndObjectsAtomicallyAndKeepsSharedOccurrences()throws Exception{
        var preview=service.conversionPreview(2);assertThat(preview.objects()).isEqualTo(4);
        convert(NodeType.PLAIN_TEXT,null,true,preview.revision());
        try(var c=source.getConnection();var q=c.createStatement();var r=q.executeQuery("SELECT syntax,txt,is_richtxt,is_ro,level,has_image,has_table,has_codebox FROM node WHERE node_id=2")){
            assertThat(r.next()).isTrue();assertThat(r.getString(1)).isEqualTo("plain-text");assertThat(r.getString(2)).contains("A","B","C","D","report.pdf","Image","Head","Body","print(42)").doesNotContain("<rich_text");
            assertThat(r.getLong(3)&1).isZero();assertThat((r.getLong(3)>>>3)&0xffffff).isEqualTo(0x3584e4);assertThat(r.getLong(3)&2).isEqualTo(2);
            assertThat(r.getLong(5)&3).isEqualTo(3);assertThat(r.getInt(6)+r.getInt(7)+r.getInt(8)).isZero();
        }
        for(String table:List.of("image","grid","codebox"))try(var c=source.getConnection();var q=c.createStatement();var r=q.executeQuery("SELECT COUNT(*) FROM "+table+" WHERE node_id=2")){r.next();assertThat(r.getInt(1)).isZero();}
        try(var c=source.getConnection();var q=c.createStatement();var r=q.executeQuery("SELECT master_id FROM children WHERE node_id=11")){r.next();assertThat(r.getLong(1)).isEqualTo(2);}
    }
    @Test void requiresExplicitConfirmationAndRejectsStaleBinaryBytes()throws Exception{
        var revision=service.conversionPreview(2).revision();
        assertThatThrownBy(()->convert(NodeType.PLAIN_TEXT,null,false,revision)).hasMessageContaining("confirmationRequired");original();
        sql("UPDATE image SET png=X'090909' WHERE node_id=2 AND offset=0");
        assertThatThrownBy(()->convert(NodeType.CODE,"python",true,revision)).hasMessageContaining("staleConversion");original();
    }
    @Test void rollbackRestoresNodeAndObjectsIfDeletionFails()throws Exception{
        var revision=service.conversionPreview(2).revision();
        sql("CREATE TRIGGER refuse_grid_delete BEFORE DELETE ON grid BEGIN SELECT RAISE(ABORT,'test failure'); END");
        assertThatThrownBy(()->convert(NodeType.PLAIN_TEXT,null,true,revision)).isInstanceOf(RuntimeException.class);original();
    }
    @Test void supportsCodeAndRejectsLockedSharedInvalidAndChangedContent()throws Exception{
        assertThatThrownBy(()->service.conversionPreview(11)).isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
        var revision=service.conversionPreview(2).revision();
        assertThatThrownBy(()->convert(NodeType.CODE,"unknown<script>",true,revision)).hasMessageContaining("Unsupported code syntax");original();
        sql("UPDATE node SET is_ro=1 WHERE node_id=2");assertThatThrownBy(()->convert(NodeType.PLAIN_TEXT,null,true,revision)).isInstanceOf(org.springframework.security.access.AccessDeniedException.class);original();
        sql("UPDATE node SET is_ro=0,txt='<node><rich_text>Changed</rich_text></node>' WHERE node_id=2");
        assertThatThrownBy(()->convert(NodeType.PLAIN_TEXT,null,true,revision)).hasMessageContaining("staleConversion");
        // Reset offsets before checking a text-only code conversion.
        sql("DELETE FROM image");sql("DELETE FROM grid");sql("DELETE FROM codebox");
        convert(NodeType.CODE,"python",true,service.conversionPreview(2).revision());
        try(var c=source.getConnection();var q=c.createStatement();var r=q.executeQuery("SELECT syntax,txt FROM node WHERE node_id=2")){r.next();assertThat(r.getString(1)).isEqualTo("python");assertThat(r.getString(2)).isEqualTo("Changed");}
    }
}
