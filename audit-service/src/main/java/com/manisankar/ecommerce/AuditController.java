package com.manisankar.ecommerce;

import com.manisankar.ecommerce.events.AuditCreatedEvent;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/audit")
public class AuditController {

    private final AuditService service;

    AuditController(AuditService service) {
        this.service = service;
    }

    @PostMapping("/create")
    public void audit(AuditCreatedEvent event){
        service.audit(event);
    }

}
