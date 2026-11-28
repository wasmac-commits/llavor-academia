package academy.llavor.academia.training;
import academy.llavor.academia.sso.browser.HumanSession;
import academy.llavor.training.contract.TrainingJson;
import jakarta.inject.Inject;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
@WebServlet("/training/image")
public class TrainingImageServlet extends HttpServlet {
    @Inject TrainingOfferService offers;
    @Override protected void doGet(HttpServletRequest request,HttpServletResponse response)throws IOException{
        response.setHeader("Cache-Control","no-store");response.setHeader("X-Content-Type-Options","nosniff");
        try{var session=request.getSession(false);if(session==null||!(session.getAttribute(HumanSession.ATTRIBUTE) instanceof HumanSession human))throw new SecurityException();
            var image=offers.image(human.authorization(),TrainingJson.uuid(request.getParameter("id")));byte[] bytes=image.data();response.setContentType(image.contentType());response.setContentLength(bytes.length);response.getOutputStream().write(bytes);
        }catch(RuntimeException denied){response.setStatus(403);}
    }
}
