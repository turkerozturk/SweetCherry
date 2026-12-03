package com.turkerozturk.node.filter;

import com.turkerozturk.helpers.NodeIcon;
import org.junit.jupiter.api.*;
import java.sql.*;import java.util.*;
import static org.assertj.core.api.Assertions.*;

class AdvancedNodeSearchTest {
 private Connection connection;
 @BeforeEach void setup()throws Exception{
  connection=DriverManager.getConnection("jdbc:sqlite::memory:");try(var s=connection.createStatement()){
   s.execute("CREATE TABLE node(node_id INTEGER,name TEXT,txt TEXT,tags TEXT,syntax TEXT,is_ro INTEGER,is_richtxt INTEGER,ts_creation INTEGER,ts_lastsave INTEGER)");
   s.execute("CREATE TABLE children(node_id INTEGER,father_id INTEGER,master_id INTEGER)");
   s.execute("INSERT INTO node VALUES(1,'Raspberry notes','<node><rich_text>backup & raw</rich_text></node>','work java','custom-colors',0,3,100,500),(2,'Backup plans','raspberry tips 100% _file!','home javascript','plain-text',1,0,200,400),(3,'Other','empty','work','markdown',0,0,300,400),(4,'Root','',NULL,'plain-text',0,0,50,50),(5,'Future note','hello','future','plain-text',0,0,4102444800,600)");
   s.execute("INSERT INTO children VALUES(4,0,0),(1,4,0),(2,4,0),(3,1,0),(10,2,1),(5,0,0)");
  }
 }
 @AfterEach void close()throws Exception{connection.close();}
 private List<Long> ids(FormSearch f)throws Exception{return AdvancedNodeSearch.search(connection,f).stream().map(n->n.getNodeId()).toList();}
 @Test void windowsAndPosixLocalPathTitlesAppearInUrlContents()throws Exception{
  for(String path:List.of("C:\\tmp","C:/tmp","/tmp/test")){
   try(var q=connection.prepareStatement("UPDATE node SET name=?,txt='',is_ro=1 WHERE node_id=2")){q.setString(1,path);q.executeUpdate();}
   var form=new FormSearch();form.setUrlContentsOnly(true);assertThat(ids(form)).containsExactly(2L);
  }
 }
 @Test void fileUrlNotesAreIncludedWithoutReadingTheFilesystem()throws Exception{
  try(var q=connection.createStatement()){q.execute("UPDATE node SET name='file:///not-an-existing-file.html',txt='',is_ro=1 WHERE node_id=2");q.execute("PRAGMA query_only=ON");}
  var form=new FormSearch();form.setUrlContentsOnly(true);assertThat(ids(form)).containsExactly(2L);
 }
 @Test void urlContentsIncludeSavedTextAndSharedOccurrencesWhileRetainingProtocolAndLockRules()throws Exception{
  var protocols=List.of("https://","HTTP://","rss:","feed:","ftp://","ftps://","sftp://","webdav://","webdavs://");
  try(var q=connection.prepareStatement("INSERT INTO node VALUES(?, ?, ?, '', 'plain-text', ?, 0, 1, 2)");var c=connection.prepareStatement("INSERT INTO children VALUES(?,2,0)")){
   for(int i=0;i<protocols.size();i++){
    q.setLong(1,100+i);q.setString(2,protocols.get(i)+"example.test/path");q.setString(3,i%3==0?null:i%3==1?"":" \t\r\n ");q.setLong(4,3);q.executeUpdate();c.setLong(1,100+i);c.executeUpdate();
   }
   String[][] rejected={{"https://writable.test","","0"},{"https://content.test","content","1"},{"Title https://example.test","","1"},{"javascript:alert(1)","","1"},{"https://markup.test","<node><rich_text/></node>","1"}};
   for(int i=0;i<rejected.length;i++){q.setLong(1,200+i);q.setString(2,rejected[i][0]);q.setString(3,rejected[i][1]);q.setLong(4,Long.parseLong(rejected[i][2]));q.executeUpdate();c.setLong(1,200+i);c.executeUpdate();}
  }
  try(var q=connection.createStatement()){q.execute("INSERT INTO children VALUES(1000,4,100)");q.execute("PRAGMA query_only=ON");}
  var f=new FormSearch();f.setUrlContentsOnly(true);f.setSortBy("id");f.setSortDirection("asc");
  assertThat(ids(f)).containsExactly(100L,101L,102L,103L,104L,105L,106L,107L,108L,201L,204L,1000L);
  var found=AdvancedNodeSearch.search(connection,f).getContent();
  assertThat(found.stream().filter(n->n.getNodeId()==201).findFirst().orElseThrow().isListHasContent()).isTrue();
  assertThat(found.stream().filter(n->n.getNodeId()==100).findFirst().orElseThrow().isListHasContent()).isFalse();
  var alias=found.stream().filter(n->n.getNodeId()==1000).findFirst().orElseThrow();assertThat(alias.getListParentId()).isEqualTo(4);assertThat(alias.getName()).isEqualTo("https://example.test/path");
  f.setPageSize(2);var first=AdvancedNodeSearch.search(connection,f);assertThat(first.getTotalElements()).isEqualTo(12);assertThat(first.getContent()).extracting(n->n.getNodeId()).containsExactly(100L,101L);
  f.setPageNumber(5);assertThat(ids(f)).containsExactly(204L,1000L);
 }
 @Test void urlContentsUsePortableParameterizedSql(){
  var f=new FormSearch();f.setUrlContentsOnly(true);
  for(String product:List.of("SQLite","MariaDB","PostgreSQL")){
   var plan=AdvancedNodeSearch.plan(f,product);assertThat(plan.where()).contains("COALESCE(n.is_ro,0) & 1","LOWER(COALESCE(n.name,'')) LIKE ?");
   assertThat(plan.values()).contains("http:%","https:%","rss:%","ftp://%");
  }
 }
 @Test void everyStyleCanBeRequiredExcludedOrIgnoredIncludingSharedReferences()throws Exception{
  var flags=Map.of(1L,2L|(1L<<27)|(1L<<29),2L,1L<<28,3L,7L<<27,4L,0L,5L,2L|(1L<<29));
  try(var q=connection.prepareStatement("UPDATE node SET is_richtxt=? WHERE node_id=?")){
   for(var row:flags.entrySet()){q.setLong(1,row.getValue());q.setLong(2,row.getKey());q.executeUpdate();}
  }
  Boolean[] states={null,false,true};
  for(Boolean bold:states)for(Boolean italic:states)for(Boolean underline:states)for(Boolean strike:states){
   var f=new FormSearch();f.setBoldFilter(bold);f.setItalicFilter(italic);f.setUnderlineFilter(underline);f.setStrikethroughFilter(strike);
   var expected=new ArrayList<Long>();
   for(long id:List.of(1L,2L,3L,4L,5L,10L)){
    long bits=flags.get(id==10?1L:id);
    if((bold==null||bold==((bits&2)!=0))&&(italic==null||italic==((bits&(1L<<27))!=0))
      &&(underline==null||underline==((bits&(1L<<28))!=0))&&(strike==null||strike==((bits&(1L<<29))!=0)))expected.add(id);
   }
   assertThat(ids(f)).containsExactlyInAnyOrderElementsOf(expected);
  }
 }
 @Test void sharedOnlyQueryKeepsOccurrenceIdsParentLocationsAndHelperExclusions()throws Exception{
  var f=new FormSearch();f.setSharedOnly(true);assertThat(ids(f)).containsExactly(10L);
  var node=AdvancedNodeSearch.search(connection,f).getContent().get(0);
  assertThat(node.getListParentId()).isEqualTo(2L);assertThat(node.getName()).isEqualTo("Raspberry notes");
  f.setBoldFilter(false);assertThat(ids(f)).isEmpty();f.setBoldFilter(true);assertThat(ids(f)).containsExactly(10L);
  try(var q=connection.createStatement()){q.execute("UPDATE node SET tags='__sweetcherry_reminders_v1__' WHERE node_id=1");}
  assertThat(ids(f)).isEmpty();
 }
 @Test void allWordsCanMatchAcrossTitleAndRawTextAndSharedOccurrences()throws Exception{
  var f=new FormSearch();f.setQuery("raspberry backup");assertThat(ids(f)).containsExactly(1L,10L,2L);
  f.setMatchMode("phrase");assertThat(ids(f)).isEmpty();f.setMatchMode("any");f.setQuery("raspberry empty");assertThat(ids(f)).containsExactly(1L,10L,2L,3L);
  f.setQuery("rich_text");f.setMatchMode("all");assertThat(ids(f)).containsExactly(1L,10L);
 }
 @Test void escapesWildcardsAndAllowsPhraseAndPrefixFilters()throws Exception{
  var f=new FormSearch();f.setTextFilter("100% _file!");f.setMatchMode("phrase");assertThat(ids(f)).containsExactly(2L);
  f.setTextFilter("%' OR 1=1 --");assertThat(ids(f)).isEmpty();f.setTextFilter("");f.setNameFilter("Backup");f.setNameStartsWith(true);assertThat(ids(f)).containsExactly(2L);
 }
 @Test void wholeTagsAreNotSubstringsAndSupportAnyAllAndLegacy()throws Exception{
  var f=new FormSearch();f.setTagsFilter("java");assertThat(ids(f)).containsExactly(1L,10L);
  f.setTagsFilter("work java");assertThat(ids(f)).containsExactly(1L,10L);f.setTagMode("any");f.setTagsFilter("home future");assertThat(ids(f)).containsExactly(5L,2L);
  f.setTagsFilter("java");f.setTagMode("contains");assertThat(ids(f)).containsExactly(1L,10L,2L);
 }
 @Test void paginationAndSortingAreStableAndBreadcrumbsUseOccurrenceParent()throws Exception{
  var f=new FormSearch();f.setPageSize(2);f.setSortBy("modified");f.setSortDirection("desc");assertThat(ids(f)).containsExactly(5L,1L);f.setPageNumber(1);var page=AdvancedNodeSearch.search(connection,f);assertThat(page.getTotalElements()).isEqualTo(6);assertThat(page.stream().map(n->n.getNodeId())).containsExactly(10L,2L);
  assertThat(page.getContent().get(0).getTitleColorAsHtmlHex()).matches("#[0-9A-F]{6}");
  assertThat(page.getContent().get(0).getBreadcrumbs().values()).containsExactly("Root","Backup plans","Raspberry notes");
  f.setPageNumber(999);assertThat(AdvancedNodeSearch.search(connection,f).getNumber()).isEqualTo(2);
  f.setPageSize(100);f.setPageNumber(0);f.setSortBy("name");f.setSortDirection("asc");assertThat(ids(f)).containsExactly(2L,5L,3L,1L,10L,4L);
 }
 @Test void parentSortUsesSharedOccurrenceLocationBeforePagination()throws Exception{
  var f=new FormSearch();f.setSortBy("parent");f.setSortDirection("asc");f.setPageSize(3);
  var page=AdvancedNodeSearch.search(connection,f);assertThat(page.stream().map(n->n.getNodeId())).containsExactly(4L,5L,10L);
  var alias=page.getContent().get(2);assertThat(alias.getListParentId()).isEqualTo(2);assertThat(alias.getListParentName()).isEqualTo("Backup plans");
  f.setSortDirection("desc");assertThat(ids(f)).containsExactly(1L,2L,3L);
 }
 @Test void emptyDateFiltersIncludeFutureAndInvalidRangesNeverBuildQueries()throws Exception{
  var f=new FormSearch();f.setPageSize(100000);assertThat(ids(f)).contains(5L);f.setTsCreationEndFilter(java.sql.Date.valueOf("2026-10-31"));assertThat(ids(f)).doesNotContain(5L);
  f.setSortBy("name; DROP TABLE node");assertThatThrownBy(()->AdvancedNodeSearch.plan(f,"SQLite")).isInstanceOf(IllegalArgumentException.class);
  f.setSortBy("id");f.setPageSize(0);assertThatThrownBy(()->AdvancedNodeSearch.plan(f,"SQLite")).isInstanceOf(IllegalArgumentException.class);
 }
 @Test void iconReadOnlyBitAndIdFiltersAndCyclesWork()throws Exception{
  var f=new FormSearch();f.setNodeIcons(new LinkedHashSet<>(List.of(NodeIcon.OTHER)));assertThat(ids(f)).contains(1L,2L,10L);f.setNodeIdStartFilter(10L);assertThat(ids(f)).containsExactly(10L);
  try(var s=connection.createStatement()){s.execute("UPDATE children SET father_id=3 WHERE node_id=1");}f.setNodeIdStartFilter(1L);assertThat(AdvancedNodeSearch.search(connection,f).stream()).anyMatch(n->n.getNodeId()==1&&n.getBreadcrumbs().containsKey(-1L));
 }
 @Test void grammarUsesParametersAndPortableTagConcatenation(){var f=new FormSearch();f.setTagsFilter("a% b_");var sqlite=AdvancedNodeSearch.plan(f,"SQLite");var maria=AdvancedNodeSearch.plan(f,"MariaDB");assertThat(sqlite.where()).contains("||").doesNotContain("a%");assertThat(maria.where()).contains("CONCAT(");assertThat(maria.values()).containsExactly("% a!% %","% b!_ %");}
 @Test void validationStopsBadBoundsAndAcceptsFutureDates(){try(var factory=jakarta.validation.Validation.buildDefaultValidatorFactory()){var validator=factory.getValidator();var f=new FormSearch();f.setTsCreationStartFilter(java.sql.Date.valueOf("2090-01-01"));assertThat(validator.validate(f)).isEmpty();f.setTsCreationEndFilter(java.sql.Date.valueOf("2080-01-01"));assertThat(validator.validate(f)).isNotEmpty();f.setTsCreationEndFilter(null);f.setQuery("word ".repeat(34));assertThatThrownBy(()->AdvancedNodeSearch.plan(f,"SQLite")).isInstanceOf(IllegalArgumentException.class);}}
 @Test void sortGrammarUsesOnlyFixedTokensAndRejectsDirectionInjection(){
  for(String column:List.of("id","name","created","modified","tags","syntax"))for(String direction:List.of("asc","desc")){
   var f=new FormSearch();f.setSortBy(column);f.setSortDirection(direction);
   assertThat(AdvancedNodeSearch.plan(f,"SQLite").order()).endsWith(column.equals("id")?direction.toUpperCase(Locale.ROOT):direction.toUpperCase(Locale.ROOT)+",c.node_id ASC");
  }
  for(String direction:List.of("desc; DROP TABLE node","asc --","ASC","desc NULLS FIRST")){
   var f=new FormSearch();f.setSortDirection(direction);
   assertThatThrownBy(()->AdvancedNodeSearch.plan(f,"SQLite")).isInstanceOf(IllegalArgumentException.class);
  }
 }
 @Test void auditSourceNotesAreExcludedFromSearchAndTimelineResults()throws Exception{
  try(var q=connection.prepareStatement("UPDATE node SET tags=? WHERE node_id=1")){q.setString(1,com.turkerozturk.node.audit.AuditSql.TAG);q.executeUpdate();}
  assertThat(ids(new FormSearch())).doesNotContain(1L,10L).contains(2L,3L,4L,5L);
 }

}
