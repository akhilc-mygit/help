package com.local.ai.help.controller;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ChatController {

    private final ChatModel chatModel;

    public ChatController(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    @GetMapping("/letsChat")
    public String generate(@RequestParam(value = "message") String message) {
        return chatModel.call(message);
    }
    
    @GetMapping("/hi")
    public String hiMessage() {
        return "Hi there!!";
    }
}
