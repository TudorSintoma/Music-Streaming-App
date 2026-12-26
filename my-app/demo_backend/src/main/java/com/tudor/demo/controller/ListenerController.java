package com.tudor.demo.controller;

import com.tudor.demo.model.Listener;
import com.tudor.demo.model.User;
import com.tudor.demo.service.ListenerService;
import com.tudor.demo.utils.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/listeners")
public class ListenerController {

    private final ListenerService listenerService;
    private final CurrentUser currentUser;

    @GetMapping("/user/{userId}")
    public Listener getListenerByUser(@PathVariable Integer userId) {
        currentUser.requireSelf(userId);
        User user = currentUser.get();
        return listenerService.getListenerByUser(user);
    }
}
