package com.turkerozturk.settings.editing;

import org.springframework.stereotype.Service;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.boot.origin.OriginLookup;
import org.springframework.boot.origin.TextResourceOrigin;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.nodes.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.io.*;
import com.turkerozturk.sunandmoon.AstronomyCoordinates;

@Service
public class ApplicationSettingsService {
    public record Setting(String key,String type,String fallback,long maximum) {
        public boolean numeric(){return ApplicationSettingsService.numeric(this);}
        public long minimum(){return ApplicationSettingsService.minimum(this);}
        public List<String> choices(){return ApplicationSettingsService.choices(this);}
    }
    public static final List<Setting> SETTINGS=settings();
    private static List<Setting> settings(){
        var result=new ArrayList<Setting>(List.of(
        new Setting("myapp.drawio-preview.local-images-directory","localdir","",0),
        new Setting("myapp.drawio-preview.max-xml-attributes","number","128",1024),
        new Setting("myapp.drawio-preview.max-file-bytes","number","16777216",67108864),
        new Setting("myapp.drawio-preview.max-page-bytes","number","16777216",67108864),
        new Setting("myapp.drawio-preview.max-total-bytes","number","134217728",268435456),
        new Setting("myapp.drawio-preview.max-pages","number","512",2000),
        new Setting("myapp.drawio-preview.max-cells-per-page","number","20000",50000),
        new Setting("myapp.drawio-preview.max-total-cells","number","200000",500000),
        new Setting("myapp.drawio-preview.max-label-characters","number","100000",1000000),
        new Setting("myapp.drawio-preview.max-xml-elements","number","500000",2000000),
        new Setting("myapp.drawio-preview.max-xml-depth","number","128",256),
        new Setting("myapp.drawio-preview.max-parent-depth","number","256",512),
        new Setting("myapp.drawio-preview.max-geometry-depth","number","16",32),
        new Setting("myapp.drawio-preview.max-geometry-points","number","10000",50000),
        new Setting("myapp.drawio-preview.max-coordinate","number","1000000",10000000),
        new Setting("myapp.file-preview.max-characters","number","200000",1000000),
        new Setting("myapp.file-preview.max-entries","number","1000",2000),
        new Setting("myapp.reminders.enabled","boolean","true",0),
        new Setting("myapp.web-bookmarks-enabled","boolean","true",0),
        new Setting("myapp.web-import.user-agent","useragent","",1024),
        new Setting("myapp.web-bookmarks.allow-local","boolean","true",0),
        new Setting("myapp.web-bookmarks.file-root","localdir","",0),
        new Setting("myapp.web-bookmarks.max-directory-entries","number","1000",10000),
        new Setting("myapp.reminders.alarms-enabled","boolean","true",0),
        new Setting("myapp.reminders.sound-enabled","boolean","true",0),
        new Setting("myapp.word-preview.max-characters","number","200000",1000000),
        new Setting("myapp.word-preview.max-blocks","number","1000",2000),
        new Setting("myapp.word-preview.max-table-rows","number","100",200),
        new Setting("myapp.word-preview.max-table-columns","number","20",50),
        new Setting("myapp.excel-preview.rows-per-page","number","100",200),
        new Setting("myapp.excel-preview.max-columns","number","50",100),
        new Setting("myapp.excel-preview.max-cell-characters","number","2000",4000),
        new Setting("myapp.codebox-gallery.font-size","treefont","14",32),
        new Setting("myapp.codebox-gallery.preview-max-characters","number","2400",10000),
        new Setting("myapp.codebox-gallery.preview-max-lines","number","20",100),
        new Setting("myapp.codebox-gallery.viewer-max-characters","number","200000",1000000),
        new Setting("myapp.codebox-gallery.page-size","number","12",36),
        new Setting("myapp.table-gallery.cell-width","width","160",480),
        new Setting("myapp.table-gallery.cell-padding","nonnegative","6",20),
        new Setting("myapp.table-gallery.font-size","treefont","14",32),
        new Setting("myapp.table-gallery.cell-max-height","width","160",800),
        new Setting("myapp.table-gallery.preview-height","width","260",800),
        new Setting("myapp.table-gallery.preview-rows","number","5",20),
        new Setting("myapp.table-gallery.preview-columns","number","5",12),
        new Setting("myapp.table-gallery.viewer-rows","number","200",1000),
        new Setting("myapp.table-gallery.page-size","number","12",36),
        new Setting("myapp.audit.enabled","boolean","false",0),
        new Setting("myapp.audit.max-event-characters","auditlimit","16777216",67108864),
        new Setting("myapp.trash.enabled","boolean","false",0),
        new Setting("myapp.appearance.theme","theme","light",0),
        new Setting("myapp.appearance.node-background-color","color","white",0),
        new Setting("myapp.default-language","language","",0),
        new Setting("myapp.home.open-latest-modified","boolean","true",0),
        new Setting("myapp.home.modified-minimum","nonnegative","5",1000),
        new Setting("myapp.home.created-minimum","nonnegative","5",1000),
        new Setting("myapp.tree.default-width","width","600",1900),
        new Setting("myapp.tree.show-tag-indicator","boolean","true",0),
        new Setting("myapp.tree.saved-searches-enabled","boolean","true",0),
        new Setting("myapp.tree.metadata.enabled","boolean","false",0),
        new Setting("myapp.tree.metadata.id-digits","number","6",19),
        new Setting("myapp.tree.metadata.date-format","treedateformat","yyyy-MM-dd",0),
        new Setting("myapp.tree.metadata.date-source","treedatesource","created",0),
        new Setting("myapp.tree.font-size","treefont","16",32),
        new Setting("myapp.tree.vertical-padding","nonnegative","1",12),
        new Setting("myapp.calendar.first-day-of-week","weekday","MONDAY",0),
        new Setting("myapp.calendar.time-zone","systemzone","system",0),
        new Setting("myapp.calendar.max-entries","number","10000",50000),
        new Setting("myapp.calendar.day-max-entries","number","300",2000),
        new Setting("myapp.calendar.day-preview-max-characters","number","600",20000),
        new Setting("myapp.calendar.day-preview-max-lines","number","8",100),
        new Setting("myapp.text-tree-export.max-nodes","number","10000",100000),
        new Setting("myapp.text-tree-export.max-depth","number","64",256),
        new Setting("myapp.text-tree-export.max-node-characters","number","8388608",2147483647),
        new Setting("myapp.text-tree-export.max-text-bytes","number","67108864",2147483647),
        new Setting("myapp.custom-lists.views.date-time-format","dateformat","yyyy-MM-dd HH:mm:ss",0),
        new Setting("myapp.custom-lists.views.time-zone","optionalzone","",0),
        new Setting("myapp.custom-lists.views.max-design-characters","number","131072",1048576),
        new Setting("myapp.custom-lists.views.max-rendered-characters","number","16777216",67108864),
        new Setting("astronomy.enabled","boolean","true",0),
        new Setting("astronomy.latitude","latitude","51.4779",0),
        new Setting("astronomy.longitude","longitude","-0.0015",0),
        new Setting("astronomy.timezone","timezone","Europe/London",0),
        new Setting("myapp.openWebBrowserOnStartup","boolean","false",0),
        new Setting("myapp.syntax-highlighting.enabled","boolean","true",0),
        new Setting("myapp.debug","boolean","false",0),
        new Setting("myapp.ctb-import.max-bytes","number","67108864",2147483647),
        new Setting("myapp.ctb-import.max-records","number","200000",2147483647),
        new Setting("myapp.pdf.max-nodes","number","512",100000),
        new Setting("myapp.pdf.max-depth","number","64",256),
        new Setting("myapp.pdf.max-node-text-characters","number","8388608",2147483647),
        new Setting("myapp.pdf.max-html-characters","number","67108864",2147483647),
        new Setting("myapp.pdf.max-image-bytes","number","50331648",2147483647),
        new Setting("myapp.pdf.max-image-pixels","number","40000000",2147483647)));
        for(String group:com.turkerozturk.image.attachments.drawio.DrawioLibraries.GROUPS)result.add(new Setting(com.turkerozturk.image.attachments.drawio.DrawioLibraries.key(group),"boolean","true",0));
        return List.copyOf(result);
    }
    private final ConfigurableEnvironment environment;
    public ApplicationSettingsService(ConfigurableEnvironment environment){this.environment=environment;}
    public Path file()throws IOException {
        // Only edit a YAML file that Spring actually loaded, never a caller-supplied path or a classpath resource.
        Set<Path> candidates=new LinkedHashSet<>();
        for(var source:environment.getPropertySources()) {
            if(source.getName().contains("classpath:"))continue;
            if(source instanceof org.springframework.core.env.EnumerablePropertySource<?> enumerable)
                for(String key:enumerable.getPropertyNames()) {
                    var origin=OriginLookup.getOrigin(source,key);
                    if(origin instanceof TextResourceOrigin text && text.getResource().isFile() && !(text.getResource() instanceof org.springframework.core.io.ClassPathResource)) {
                        Path path=text.getResource().getFile().toPath().toRealPath();
                        String name=path.getFileName().toString();
                        if(name.equals("application.yml")||name.equals("application.yaml"))candidates.add(path);
                    }
                }
        }
        if(candidates.size()!=1)throw new IOException("Exactly one active external application.yml/application.yaml is required");
        Path path=candidates.iterator().next();
        if(!Files.isWritable(path)||Files.size(path)>1048576)throw new IOException("Configuration is not writable or too large");
        return path;
    }
    public record Snapshot(String path,String revision,Map<String,String> values,Map<String,String> effective){}
    public Snapshot read()throws IOException {
        Path file=file();String yaml=Files.readString(file,StandardCharsets.UTF_8);Map<String,ScalarNode> nodes=nodes(yaml);
        Map<String,String> values=new LinkedHashMap<>(),effective=new LinkedHashMap<>();
        for(var setting:SETTINGS){values.put(setting.key(),nodes.containsKey(setting.key())?nodes.get(setting.key()).getValue():environment.getProperty(setting.key(),setting.fallback()));effective.put(setting.key(),environment.getProperty(setting.key(),setting.fallback()));}
        return new Snapshot(file.toString(),hash(yaml),values,effective);
    }
    public void save(String revision,Map<String,String> values)throws IOException {
        edit(revision, yaml -> update(yaml, values));
    }
    /** Shared optimistic, permission-preserving file write for narrowly scoped configuration editors. */
    public synchronized void edit(String revision,java.util.function.UnaryOperator<String> editor)throws IOException {
        Path file=file();String before=Files.readString(file,StandardCharsets.UTF_8);
        if(!hash(before).equals(revision))throw new IllegalArgumentException("stale");
        validateYaml(before);String after=editor.apply(before);validateYaml(after);
        Path temporary=Files.createTempFile(file.getParent(),".sweetcherry-settings-",".tmp");
        try {
            if(Files.getFileStore(file).supportsFileAttributeView("posix"))Files.setPosixFilePermissions(temporary,Files.getPosixFilePermissions(file));
            var originalAcl=Files.getFileAttributeView(file,java.nio.file.attribute.AclFileAttributeView.class);
            var temporaryAcl=Files.getFileAttributeView(temporary,java.nio.file.attribute.AclFileAttributeView.class);
            if(originalAcl!=null && temporaryAcl!=null)temporaryAcl.setAcl(originalAcl.getAcl());
            Files.writeString(temporary,after,StandardCharsets.UTF_8);
            if(!hash(Files.readString(file,StandardCharsets.UTF_8)).equals(revision))throw new IllegalArgumentException("stale");
            Files.move(temporary,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        } finally {Files.deleteIfExists(temporary);}
    }
    public static String update(String yaml,Map<String,String> values) {
        Set<String> allowed=new HashSet<>();SETTINGS.forEach(s->allowed.add(s.key()));
        if(!allowed.equals(values.keySet()))throw new IllegalArgumentException("invalid");
        var nodes=nodes(yaml);record Edit(int start,int end,String value){}List<Edit> edits=new ArrayList<>();StringBuilder extra=new StringBuilder();
        for(var setting:SETTINGS){String value=values.get(setting.key());validate(setting,value);
            String scalar=setting.type().equals("boolean")||numeric(setting)?value:"'"+value.replace("'","''")+"'";
            ScalarNode node=nodes.get(setting.key());
            if(node==null)extra.append(setting.key()).append(": ").append(scalar).append("\n");
            else edits.add(new Edit(yaml.offsetByCodePoints(0,node.getStartMark().getIndex()),yaml.offsetByCodePoints(0,node.getEndMark().getIndex()),scalar));
        }
        edits.sort(Comparator.comparingInt(Edit::start).reversed());StringBuilder result=new StringBuilder(yaml);
        for(var edit:edits)result.replace(edit.start(),edit.end(),edit.value());
        if(!extra.isEmpty())result.append("\n# Settings added by SweetCherry\n").append(extra);
        nodes(result.toString());return result.toString();
    }
    public static boolean numeric(Setting setting){return Set.of("number","nonnegative","width","treefont","auditlimit").contains(setting.type());}
    public static long minimum(Setting setting){return setting.type().equals("nonnegative")?0:setting.type().equals("width")?20:setting.type().equals("treefont")?10:setting.type().equals("auditlimit")?1000000:1;}
    public static List<String> choices(Setting setting){return switch(setting.type()){case "treedatesource" -> List.of("created","modified");case "theme" -> List.of("light","dark");case "language" -> List.of("","en","tr");case "weekday" -> List.of("MONDAY","TUESDAY","WEDNESDAY","THURSDAY","FRIDAY","SATURDAY","SUNDAY");default -> List.of();};}
    private static void validate(Setting setting,String value){
        if(value==null||value.length()>(setting.type().equals("useragent")?1024:160)||value.chars().anyMatch(Character::isISOControl))throw new IllegalArgumentException("invalid");
        switch(setting.type()) {
            case "useragent" -> com.turkerozturk.richtext.editing.WebFetchPreferences.validate(value);
            case "localdir" -> {if(value.length()>(setting.type().equals("useragent")?1024:160)||value.chars().anyMatch(Character::isISOControl))throw new IllegalArgumentException("invalid");}
            case "color" -> {if(!NodeBackgroundAdvice.valid(value))throw new IllegalArgumentException("invalid");}
            case "boolean" -> {if(!value.equals("true")&&!value.equals("false"))throw new IllegalArgumentException("invalid");}
            case "number","nonnegative","width","treefont","auditlimit" -> {if(!value.matches("0|[1-9][0-9]*")||Long.parseLong(value)<minimum(setting)||Long.parseLong(value)>setting.maximum())throw new IllegalArgumentException("invalid");}
            case "theme","language","treedatesource" -> {if(!choices(setting).contains(value))throw new IllegalArgumentException("invalid");}
            case "weekday" -> {if(!value.matches("[1-7]"))java.time.DayOfWeek.valueOf(value.toUpperCase(Locale.ROOT));}
            case "systemzone" -> {if(!value.equalsIgnoreCase("system"))zone(value);}
            case "optionalzone" -> {if(!value.isBlank())zone(value);}
            case "treedateformat" -> TreeMetadataSettings.dateFormatter(value);
            case "dateformat" -> {if(value.isBlank()||value.length()>128)throw new IllegalArgumentException("invalid");java.time.format.DateTimeFormatter.ofPattern(value,Locale.ROOT);}
            case "latitude" -> AstronomyCoordinates.parse(value,true);
            case "longitude" -> AstronomyCoordinates.parse(value,false);
            case "timezone" -> zone(value);
            default -> throw new IllegalArgumentException("invalid");
        }
    }
    private static void zone(String value){try{java.time.ZoneId.of(value);}catch(java.time.DateTimeException invalid){throw new IllegalArgumentException("invalid",invalid);}}
    public static void validateYaml(String yaml){nodes(yaml);}
    private static Map<String,ScalarNode> nodes(String yaml){
        LoaderOptions options=new LoaderOptions();options.setAllowDuplicateKeys(false);options.setMaxAliasesForCollections(0);options.setCodePointLimit(1048576);options.setNestingDepthLimit(50);
        options.setTagInspector(tag -> false);
        // Composition must never become arbitrary Java-object construction.
        var parser=new Yaml(new SafeConstructor(options));var documents=parser.composeAll(new StringReader(yaml)).iterator();
        if(!documents.hasNext())throw new IllegalArgumentException("invalid");Node root=documents.next();
        if(documents.hasNext()||!(root instanceof MappingNode))throw new IllegalArgumentException("invalid");
        Map<String,ScalarNode> result=new HashMap<>();walk(root,"",result,new HashSet<>());return result;
    }
    private static void walk(Node node,String prefix,Map<String,ScalarNode> result,Set<Node> seen){
        if(!seen.add(node))throw new IllegalArgumentException("invalid");
        // Reject local/custom tags as well as global class tags, even in untouched settings.
        if(!allowedTag(node))throw new IllegalArgumentException("invalid");
        if(node instanceof MappingNode mapping){Set<String> keys=new HashSet<>();
            for(var entry:mapping.getValue()){if(!(entry.getKeyNode() instanceof ScalarNode key)||!allowedTag(key)||!keys.add(key.getValue())||key.getValue().equals("<<"))throw new IllegalArgumentException("invalid");
                walk(entry.getValueNode(),prefix.isEmpty()?key.getValue():prefix+"."+key.getValue(),result,seen);}
        }else if(node instanceof ScalarNode scalar){if(result.put(prefix,scalar)!=null)throw new IllegalArgumentException("invalid");}
        else if(node instanceof SequenceNode sequence){for(Node item:sequence.getValue())walk(item,prefix+"[]",new HashMap<>(),seen);}
    }
    private static boolean allowedTag(Node node) {
        Set<Tag> tags = node instanceof MappingNode ? Set.of(Tag.MAP)
                : node instanceof SequenceNode ? Set.of(Tag.SEQ)
                : Set.of(Tag.STR,Tag.NULL,Tag.BOOL,Tag.INT,Tag.FLOAT,Tag.TIMESTAMP,Tag.BINARY);
        return tags.contains(node.getTag());
    }
    private static String hash(String text){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));}catch(Exception error){throw new IllegalStateException(error);}}
}
