package com.olusegunlight.reconciliation.about.controller;

import com.olusegunlight.reconciliation.about.dto.AboutResponse;
import org.springframework.boot.info.BuildProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/about")
public class AboutController {

    private final BuildProperties build;

    public AboutController(BuildProperties build) {
        this.build = build;
    }

    @GetMapping
    public AboutResponse about() {
        return new AboutResponse(build.getName(), build.getVersion(), build.getTime(),
                System.getProperty("java.version"));
    }
}
