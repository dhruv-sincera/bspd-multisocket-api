package com.bspd.multisocket.sincera.app.controller;

import com.bspd.multisocket.sincera.app.service.JsonMessageSenderService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/tcp/client")
public class MultiSocketController {

    private static final Logger log = LoggerFactory.getLogger(MultiSocketController.class);

    private final JsonMessageSenderService service;

    public MultiSocketController(JsonMessageSenderService service, ObjectMapper mapper) {
        this.service = service;
    }

    @PostMapping(value = "/process", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Object> postMessagesToSocket(@RequestBody String payload) throws Exception {
        //log.info("Received payload: {}", payload);
        service.sendMessageAsync(payload);
        return ResponseEntity.ok("success");
    }
}
