package com.turkerozturk.image.gallery;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.*;
import org.springframework.ui.ExtendedModelMap;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ImageAnnotationReturnTest {
 @Test void returnsOnlyToKnownLocalViewsKeepingOccurrenceTenantAndContextPath(){
  var controller=new ImageAnnotationController(mock(ImageAnnotationService.class));
  for(String path:java.util.List.of("","/app"))for(String view:java.util.List.of("tree","reader","gallery","https://evil.test","//evil.test")){
   var request=new MockHttpServletRequest();request.setContextPath(path);request.setParameter("_tenantView","t&next=evil");var model=new ExtendedModelMap();
   assertThat(controller.page(42,7,model,new MockHttpServletResponse(),request,view,9L)).isEqualTo("gallery/annotate");
   String expected=path+(view.equals("tree")?"/tree?nodeId=9&_tenantView=t%26next%3Devil":view.equals("reader")?"/nodes/9?_tenantView=t%26next%3Devil":"/image-gallery?_tenantView=t%26next%3Devil");
   assertThat(model.get("annotationReturnUrl")).isEqualTo(expected);
   assertThat(model.get("annotationReturnContent")).isEqualTo(view.equals("tree")||view.equals("reader"));
  }
 }
}
