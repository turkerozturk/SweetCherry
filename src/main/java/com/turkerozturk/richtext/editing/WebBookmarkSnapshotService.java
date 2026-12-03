package com.turkerozturk.richtext.editing;

import com.turkerozturk.node.Node;
import com.turkerozturk.node.properties.NodePropertiesService;
import com.turkerozturk.children.ChildrenService;
import jakarta.persistence.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.access.AccessDeniedException;

/** The only read-only-node write exception: an explicitly confirmed, revision-checked source refresh. */
@Service
public class WebBookmarkSnapshotService {
    private final NodePropertiesService properties;
    private final ChildrenService children;
    private final RichTextEditingService editing;
    @PersistenceContext private EntityManager entityManager;
    public WebBookmarkSnapshotService(NodePropertiesService properties,ChildrenService children,RichTextEditingService editing){this.properties=properties;this.children=children;this.editing=editing;}
    public record Source(String url,String revision,boolean empty){
        public Source(String url,String revision){this(url,revision,false);}
    }
    private Node target(long occurrence){
        if(!properties.writable())throw new AccessDeniedException("Read-only database");
        var place=children.findById(occurrence);if(place==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        long id=place.getMasterId()!=null&&place.getMasterId()>0?place.getMasterId():occurrence;
        Node node=properties.realNode(id);
        if((node.getIsReadOnly16bit()&1)==0||WebBookmarkService.source(node)==null)throw new ResponseStatusException(HttpStatus.CONFLICT,"URL node changed");
        return node;
    }
    @Transactional(readOnly=true)
    public Source source(long occurrence){Node node=target(occurrence);return new Source(WebBookmarkService.source(node),revision(node),empty(node));}
    private boolean empty(Node node){return node.isContentEmpty()&&!node.getHasImage()&&!node.getHasTable()&&!node.getHasCodeBox();}
    private Node locked(long occurrence,String expected){
        entityManager.clear();Node beforeLock=target(occurrence);final long id=beforeLock.getNodeId();
        entityManager.unwrap(org.hibernate.Session.class).doWork(c->{if(!c.getMetaData().getDatabaseProductName().equalsIgnoreCase("SQLite"))
            try(var q=c.prepareStatement("SELECT node_id FROM node WHERE node_id=? FOR UPDATE")){q.setLong(1,id);try(var rows=q.executeQuery()){if(!rows.next())throw new ResponseStatusException(HttpStatus.CONFLICT);}}});
        entityManager.clear();Node node=target(occurrence);
        if(!revision(node).equals(expected))throw new ResponseStatusException(HttpStatus.CONFLICT,"URL node changed");return node;
    }
    @Transactional
    public long duplicateSnapshot(long occurrence,String expected,WebContentImportService.Result downloaded){
        Node node=locked(occurrence,expected);
        if(empty(node)){
            if(downloaded==null)throw new ResponseStatusException(HttpStatus.CONFLICT,"Source needs a download");
            save(occurrence,expected,downloaded);node=target(occurrence);
        }else if(downloaded!=null)throw new ResponseStatusException(HttpStatus.CONFLICT,"Source changed");
        final long contentId=node.getNodeId(),timestamp=node.getLastSaveTimestamp();
        String prefix=java.time.format.DateTimeFormatter.ofPattern("yyyy-dd-MM HH:mm:ss: ").withZone(java.time.ZoneId.systemDefault()).format(java.time.Instant.ofEpochSecond(timestamp));
        String raw=java.util.Objects.requireNonNullElse(node.getName(),"");
        String title=prefix+raw;
        if(title.length()>255){int end=255-prefix.length();if(end>0&&Character.isHighSurrogate(raw.charAt(end-1)))end--;title=prefix+raw.substring(0,end);}
        final String name=title;
        long result=entityManager.unwrap(org.hibernate.Session.class).doReturningWork(c->com.turkerozturk.node.duplication.NodeDuplicationService.copySnapshotChild(c,occurrence,contentId,timestamp,name));
        entityManager.clear();return result;
    }
    private String revision(Node node){
        var objects=entityManager.unwrap(org.hibernate.Session.class).doReturningWork(c->RichTextEditingService.readObjects(c,node.getNodeId()));
        try{return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest((editing.revision(node,objects)+"\0"+node.getName()+"\0"+node.getLastSaveTimestamp()).getBytes(java.nio.charset.StandardCharsets.UTF_8)));}
        catch(java.security.NoSuchAlgorithmException error){throw new IllegalStateException(error);}
    }
    @Transactional
    public void save(long occurrence,String expected,WebContentImportService.Result result){
        Node node=locked(occurrence,expected);
        var snapshot=WebSnapshotCodec.convert(result);long id=node.getNodeId();
        entityManager.unwrap(org.hibernate.Session.class).doWork(c->{
            com.turkerozturk.node.TrashSql.guardHelper(c,id);
            try(var q=c.prepareStatement("UPDATE node SET txt=?,syntax='custom-colors',is_richtxt=(is_richtxt | 1),has_image=?,has_table=?,has_codebox=0,ts_lastsave=? WHERE node_id=? AND is_ro=? AND name=? AND ts_lastsave=? AND is_richtxt=? AND "+(node.getTxt()==null?"txt IS NULL":"txt=?")+" AND "+(node.getSyntax()==null?"syntax IS NULL":"syntax=?"))){
                q.setString(1,snapshot.xml());q.setInt(2,snapshot.images().isEmpty()?0:1);q.setInt(3,snapshot.tables().isEmpty()?0:1);
                q.setLong(4,Math.max(com.turkerozturk.node.NodeTimestamps.now(),node.getLastSaveTimestamp()+1));q.setLong(5,id);q.setLong(6,node.getIsReadOnly16bit());q.setString(7,node.getName());q.setLong(8,node.getLastSaveTimestamp());q.setLong(9,node.getIsRichText());int parameter=10;if(node.getTxt()!=null)q.setString(parameter++,node.getTxt());if(node.getSyntax()!=null)q.setString(parameter,node.getSyntax());
                if(q.executeUpdate()!=1)throw new ResponseStatusException(HttpStatus.CONFLICT,"URL node changed");
            }
            for(String table:java.util.List.of("image","grid","codebox"))try(var q=c.prepareStatement("DELETE FROM "+table+" WHERE node_id=?")){q.setLong(1,id);q.executeUpdate();}
            String offset=com.turkerozturk.jdbc.JdbcIdentifiers.quote(c,"offset");
            for(var image:snapshot.images())try(var q=c.prepareStatement("INSERT INTO image(node_id,"+offset+",justification,anchor,png,filename,link,time) VALUES(?,?,'left','',?,'','',0)")){q.setLong(1,id);q.setInt(2,image.offset());q.setBytes(3,image.png());q.executeUpdate();}
            for(var table:snapshot.tables())try(var q=c.prepareStatement("INSERT INTO grid(node_id,"+offset+",justification,txt,col_min,col_max) VALUES(?,?,'left',?,200,200)")){q.setLong(1,id);q.setInt(2,table.offset());q.setString(3,table.xml());q.executeUpdate();}
        });entityManager.clear();
    }
}
