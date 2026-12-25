package com.ResolveX.ResolveX.controller;

import com.ResolveX.ResolveX.config.PriorityCatalog;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/priorities")
public class PriorityController {

    @GetMapping
    public List<Map<String, Object>> getPriorities() {
        return PriorityCatalog.PRIORITIES;
    }
}
