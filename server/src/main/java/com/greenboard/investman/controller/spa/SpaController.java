package com.greenboard.investman.controller.spa;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves the Angular app for every browser path outside {@code /api} that has no file extension,
 * so deep links and reloads work without listing each route.
 */
@Controller
public class SpaController {

    @GetMapping({"/", "/{path:[^.]*}", "/{path:^(?!api$)[^.]*}/**"})
    public String forwardToSpa() {
        return "forward:/index.html";
    }
}
