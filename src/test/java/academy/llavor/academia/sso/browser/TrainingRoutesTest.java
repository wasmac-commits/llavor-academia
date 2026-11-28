package academy.llavor.academia.sso.browser;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;
import static academy.llavor.academia.sso.browser.BrowserFixture.*;
class TrainingRoutesTest {
 @Test void trainingAndImagesRequireTheSameHumanCheckAndRejectScopeParameters()throws Exception{
  var access=mock(HumanAccessService.class);var filter=new HumanAccessFilter(access);
  for(String path:new String[]{"/training.xhtml","/training/image"}){var request=new Request(false,path);when(request.req.getMethod()).thenReturn("GET");if(path.endsWith("image"))when(request.req.getQueryString()).thenReturn("id="+C);var response=mock(HttpServletResponse.class);var chain=mock(FilterChain.class);filter.doFilter(request.req,response,chain);verify(access).check(request.req);verify(chain).doFilter(request.req,response);}
  for(String query:new String[]{"classroomId="+C,"course="+C+"&course="+C,"course="+C+"&userId=7","course=%2e%2e","course=00000000-0000-0000-0000-000000000000"}){var request=new Request(false,"/training.xhtml");when(request.req.getMethod()).thenReturn("GET");when(request.req.getQueryString()).thenReturn(query);var response=mock(HttpServletResponse.class);var chain=mock(FilterChain.class);filter.doFilter(request.req,response,chain);verify(response).setStatus(403);verifyNoInteractions(chain);verify(access,never()).check(request.req);}
 }
}
