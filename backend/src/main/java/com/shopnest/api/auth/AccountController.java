package com.shopnest.api.auth;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.shopnest.api.auth.AccountService.AddressRequest;
import com.shopnest.api.auth.AccountService.AddressView;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api/account/addresses")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping
    public List<AddressView> addresses(@AuthenticationPrincipal Long userId) {
        return accountService.listAddresses(userId);
    }

    @PostMapping
    public AddressView addAddress(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody AddressBody body) {
        return accountService.addAddress(userId, new AddressRequest(
                body.label(), body.recipientName(), body.phone(), body.line1(), body.line2(),
                body.city(), body.state(), body.postalCode(), body.country(), body.defaultAddress()));
    }

    @PutMapping("/{addressId}")
    public AddressView updateAddress(
            @AuthenticationPrincipal Long userId,
            @PathVariable @Positive long addressId,
            @Valid @RequestBody AddressBody body) {
        return accountService.updateAddress(userId, addressId, new AddressRequest(
                body.label(), body.recipientName(), body.phone(), body.line1(), body.line2(),
                body.city(), body.state(), body.postalCode(), body.country(), body.defaultAddress()));
    }

    @DeleteMapping("/{addressId}")
    public List<AddressView> deleteAddress(
            @AuthenticationPrincipal Long userId,
            @PathVariable @Positive long addressId) {
        return accountService.deleteAddress(userId, addressId);
    }

    public record AddressBody(
            @NotBlank @Size(max = 40) String label,
            @NotBlank @Size(max = 160) String recipientName,
            @NotBlank @Size(max = 30) String phone,
            @NotBlank @Size(max = 255) String line1,
            @Size(max = 255) String line2,
            @NotBlank @Size(max = 100) String city,
            @NotBlank @Size(max = 100) String state,
            @NotBlank @Size(max = 20) String postalCode,
            @NotBlank @Size(max = 80) String country,
            boolean defaultAddress) {}
}
