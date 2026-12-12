package az.healthtrail.gateway;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Opening the gateway in a browser shows the API docs of all services. */
@Controller
public class DocsRedirectController {

    @GetMapping("/")
    public String docs() {
        return "redirect:/swagger-ui.html";
    }
}
