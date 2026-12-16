package com.greenboard.investman.controller.spa;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves the Angular app for browser paths of up to three segments outside {@code /api}, none with a file
 * extension, so deep links and reloads work without listing each route. A missing file such as
 * {@code /assets/x.js} stays a 404 instead of getting the app page, and {@code /v3} and {@code /actuator} are left to the API docs and health checks.
 */
@Controller
public class SpaController {

    @GetMapping({"/", "/{a:[^.]*}", "/{a:^(?!api$|v3$|actuator$)[^.]*}/{b:[^.]*}", "/{a:^(?!api$|v3$|actuator$)[^.]*}/{b:[^.]*}/{c:[^.]*}"})
    public String forwardToSpa() {
        return "forward:/index.html";
    }
}
