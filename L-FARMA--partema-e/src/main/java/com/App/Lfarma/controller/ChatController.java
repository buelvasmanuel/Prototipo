package com.App.Lfarma.controller;

import com.App.Lfarma.DTO.ChatRequestDTO;
import com.App.Lfarma.DTO.ChatResponseDTO;
import com.App.Lfarma.service.ChatbotService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Controller
@RequestMapping("/chat")
public class ChatController {

    @Autowired
    private ChatbotService chatbotService;

    @GetMapping
    public String mostrarChat(Model model, Authentication auth) {
        model.addAttribute("titulo", "Asistente Inteligente - FARMASIS");
        model.addAttribute("username", auth != null ? auth.getName() : "Usuario");
        return "chat/chat";
    }

    @PostMapping("/ask")
    @ResponseBody
    public ResponseEntity<ChatResponseDTO> preguntar(@RequestBody ChatRequestDTO request, Authentication auth) {
        String username = auth != null ? auth.getName() : "Anónimo";
        String respuesta = chatbotService.responder(request.getMessage(), username);

        ChatResponseDTO responseDto = new ChatResponseDTO();
        responseDto.setResponse(respuesta);
        responseDto.setTimestamp(LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));

        return ResponseEntity.ok(responseDto);
    }
}