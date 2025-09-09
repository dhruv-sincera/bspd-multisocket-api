package com.bspd.multisocket.sincera.app.controller;

import com.bspd.multisocket.sincera.app.service.JsonMessageSenderService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class MultiSocketControllerTest {

    @Test
    void testPostMessagesToSocket_ReturnsSuccess() throws Exception {
        JsonMessageSenderService mockService = Mockito.mock(JsonMessageSenderService.class);
        MultiSocketController controller = new MultiSocketController(mockService, new ObjectMapper());

        String payload = "{\"1data-source-system\":\"test\"}";

        ResponseEntity<Object> response = controller.postMessagesToSocket(payload);

        assertEquals("success", response.getBody());
        verify(mockService, times(1)).sendMessageAsync(payload);
    }
}

