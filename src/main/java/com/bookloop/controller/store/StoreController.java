package com.bookloop.controller.store;

import com.bookloop.dto.common.ApiResponse;
import com.bookloop.dto.payment.BankAccountRequest;
import com.bookloop.dto.store.CreateStoreRequest;
import com.bookloop.dto.store.StoreResponse;
import com.bookloop.dto.store.StoreRegistrationResponse;
import com.bookloop.dto.store.UpdateStoreRequest;
import com.bookloop.service.store.StoreService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/store")
@RequiredArgsConstructor
public class StoreController {
    private final StoreService storeService;

    @GetMapping("/me")
    public ApiResponse<StoreResponse> getMyStore() {
        return ApiResponse.success(storeService.getMyStore());
    }

    @PostMapping
    public ApiResponse<StoreResponse> create(@Valid @RequestBody CreateStoreRequest request) {
        return ApiResponse.success(storeService.create(request));
    }

    @PostMapping("/register")
    public ApiResponse<StoreRegistrationResponse> register(@Valid @RequestBody CreateStoreRequest request) {
        return ApiResponse.success(storeService.registerAsCustomer(request));
    }

    @PutMapping("/me")
    public ApiResponse<StoreResponse> update(@Valid @RequestBody UpdateStoreRequest request) {
        return ApiResponse.success(storeService.updateMyStore(request));
    }

    /** Tài khoản nhận tiền sàn chi; đổi được mà không phải chờ duyệt lại cửa hàng. */
    @PutMapping("/me/bank-account")
    public ApiResponse<StoreResponse> updateBankAccount(@Valid @RequestBody BankAccountRequest request) {
        return ApiResponse.success(storeService.updateBankAccount(request));
    }
}
