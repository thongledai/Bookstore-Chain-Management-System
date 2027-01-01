package com.bookloop.controller.membership;

import com.bookloop.dto.common.ApiResponse;
import com.bookloop.dto.membership.GiftStatusRequest;
import com.bookloop.dto.membership.MembershipAdminResponse;
import com.bookloop.dto.membership.SaveMilestoneRequest;
import com.bookloop.dto.membership.SavePlanRequest;
import com.bookloop.dto.store.BookImageUploadResponse;
import com.bookloop.security.store.StoreAccess;
import com.bookloop.service.media.ImageUploadService;
import com.bookloop.service.membership.MemberGiftService;
import com.bookloop.service.membership.MembershipAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/management/membership")
@RequiredArgsConstructor
public class MembershipManagementController {

    private final MembershipAdminService adminService;
    private final MemberGiftService giftService;
    private final ImageUploadService imageUploadService;
    private final StoreAccess storeAccess;

    @GetMapping
    public ApiResponse<MembershipAdminResponse> overview() {
        storeAccess.requireModerator();
        return ApiResponse.success(adminService.overview());
    }

    @PutMapping("/plans/{maGoi}")
    public ApiResponse<MembershipAdminResponse> savePlan(
            @PathVariable("maGoi") Integer maGoi, @Valid @RequestBody SavePlanRequest request) {
        storeAccess.requireModerator();
        adminService.savePlan(maGoi, request);
        return overview();
    }

    @PostMapping("/milestones")
    public ApiResponse<MembershipAdminResponse> createMilestone(@Valid @RequestBody SaveMilestoneRequest request) {
        return saveMilestone(null, request);
    }

    @PutMapping("/milestones/{maMoc}")
    public ApiResponse<MembershipAdminResponse> updateMilestone(
            @PathVariable("maMoc") Integer maMoc, @Valid @RequestBody SaveMilestoneRequest request) {
        return saveMilestone(maMoc, request);
    }

    @PostMapping(value = "/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<BookImageUploadResponse> uploadImage(@RequestPart("file") MultipartFile file) {
        storeAccess.requireModerator();
        return ApiResponse.success(new BookImageUploadResponse(imageUploadService.upload(file, "bookloop/membership")));
    }

    @PutMapping("/gifts/{maQua}/status")
    public ApiResponse<MembershipAdminResponse> updateGift(
            @PathVariable("maQua") Integer maQua, @Valid @RequestBody GiftStatusRequest request) {
        storeAccess.requireModerator();
        giftService.updateStatus(maQua, request.trangThai(), request.maVanDon());
        return overview();
    }

    private ApiResponse<MembershipAdminResponse> saveMilestone(Integer maMoc, SaveMilestoneRequest request) {
        storeAccess.requireModerator();
        Integer id = adminService.saveMilestone(maMoc, request);
        giftService.ownersWaitingForGift(id).forEach(giftService::sync);
        return overview();
    }
}
