package com.turkerozturk.richtext.editing;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
class WebSnapshotCodecTest {
 @Test void nativeTextImageAndTableOffsetsPreserveUnicodeAndTablePictures()throws Exception{
  var bitmap=new java.awt.image.BufferedImage(2,2,java.awt.image.BufferedImage.TYPE_INT_RGB);var bytes=new java.io.ByteArrayOutputStream();javax.imageio.ImageIO.write(bitmap,"png",bytes);
  var result=new WebContentImportService.Result("Title","https://example.org","😀<img data-import-image='image0'>B<table><tr><th>Head</th></tr><tr><td>Body<img data-import-image='image0'></td></tr></table>C",Map.of("image0","data:image/png;base64,"+Base64.getEncoder().encodeToString(bytes.toByteArray())),0);
  var snapshot=WebSnapshotCodec.convert(result);assertThat(snapshot.images()).extracting(WebSnapshotCodec.Image::offset).containsExactly(1,4);assertThat(snapshot.tables()).extracting(WebSnapshotCodec.Table::offset).containsExactly(3);
  assertThat(RichTextTableCodec.open(snapshot.tables().get(0).xml())).containsExactly(List.of("Head"),List.of("Body"));
  var document=new com.turkerozturk.richtext.experimental.RichTextXmlReader().read(snapshot.xml());assertThat(document.runs().stream().map(r->r.text()).collect(java.util.stream.Collectors.joining())).isEqualTo("😀BC");
 }
 @Test void blankRunsAcrossNestedBlocksAndStyledLinesCollapseBeforeObjectOffsetsAreAllocated()throws Exception{
  var bitmap=new java.awt.image.BufferedImage(1,1,java.awt.image.BufferedImage.TYPE_INT_RGB);var bytes=new java.io.ByteArrayOutputStream();javax.imageio.ImageIO.write(bitmap,"png",bytes);
  String html="<div><div><p>😀 first</p></div></div>\n  <p><br/><span> </span><br/><br/></p><img data-import-image='image0'><div><b>last</b></div><pre>a\n \t\n\n\n  indented</pre>";
  var snapshot=WebSnapshotCodec.convert(new WebContentImportService.Result("","https://example.org",html,Map.of("image0","data:image/png;base64,"+Base64.getEncoder().encodeToString(bytes.toByteArray())),0));
  String text=new com.turkerozturk.richtext.experimental.RichTextXmlReader().read(snapshot.xml()).runs().stream().map(r->r.text()).collect(java.util.stream.Collectors.joining());
  assertThat(text).doesNotContain("\n\n\n").contains("a\n\n  indented");
  assertThat(snapshot.images().get(0).offset()).isEqualTo("😀 first\n\n".codePointCount(0,"😀 first\n\n".length()));
 }
}
