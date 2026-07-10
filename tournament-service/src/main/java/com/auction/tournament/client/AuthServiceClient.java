package com.auction.tournament.client;

import com.auction.tournament.dto.response.UserResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "auth-service", path = "/api/auth")
public interface AuthServiceClient {
    @GetMapping("/internal/user")
    UserResponse getUserByEmail(@RequestParam("email") String email);
}

